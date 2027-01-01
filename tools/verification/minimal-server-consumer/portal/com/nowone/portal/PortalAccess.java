package com.nowone.portal;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.cms.service.CmsStaffAccess;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.handler.MappedInterceptor;

/** 포털에서만 공식 문서와 파일에 부서 게시판의 현재 열람 범위를 적용한다. */
@Component
@EnableConfigurationProperties({PortalAccess.Settings.class, PortalAccess.Site.class})
public class PortalAccess {
    @ConfigurationProperties("now.portal")
    public record Settings(String readerBoard) {}

    @ConfigurationProperties("now.cms.site")
    public record Site(String company) {}

    @Bean
    MappedInterceptor portalDocumentAccess(
            Settings settings,
            Site site,
            CmsStaffAccess cmsStaffAccess,
            CmsBoardService cmsBoardService) {
        return new MappedInterceptor(new String[] {"/site", "/site/**"}, new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                // 사이트 컨트롤러가 공개 회사로 전환하기 전에 로그인 요청의 회사와 소속을 확인한다.
                CmRequestContext context = CmScopedHelper.ctx();
                String board = settings.readerBoard();
                if (context != null
                        && site.company() != null
                        && site.company().equals(context.getCompOid())
                        && board != null
                        && !board.isBlank()
                        && cmsStaffAccess.rights(board).read()) {
                    // 설정이 자유게시판을 가리키더라도 문서 독자를 전체 직원으로 넓히지 않는다.
                    CmsBoard.DTO reader = cmsBoardService.get(board);
                    if (reader != null && "STAFF_DEPT".equals(reader.getBoardType())) return true;
                }
                response.setHeader("Cache-Control", "no-store");
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return false;
            }
        });
    }
}
