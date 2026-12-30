package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsInterService;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.cm.util.RandomUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultSnsInterService")
public class DefaultSnsInterService implements SnsInterService {

    protected final UserInfoInterService userInfoInterService;

    protected final LoginUserInterService loginUserInterService;

    protected final CryptoService cryptoService;

    public DefaultSnsInterService(
            UserInfoInterService userInfoInterService,
            LoginUserInterService loginUserInterService,
            CryptoService cryptoService) {
        this.userInfoInterService = userInfoInterService;
        this.loginUserInterService = loginUserInterService;
        this.cryptoService = cryptoService;
    }

    /**
     * 비밀 정보 hash
     * @param msg
     * @return
     */
    @Override
    public String hashCode(String msg) {
        HashCryptoParam param = null;
        CryptoResult result = null;
        try {
            param = new HashCryptoParam(msg);
            result = cryptoService.digestMsg(param);

            return result.toStr(EncodeType.BASE64URL);
        } finally {
            if (param != null) param.clear();
            if (result != null) result.clear();
        }
    }

    protected LoginAlk.DTO getAlk(SnsUserInfo snsUserInfo) {
        String alkId = validatedAlkId(snsUserInfo);

        return loginUserInterService.getAlk("SNS", snsUserInfo.getAlkSite(), alkId);
    }

    @Override
    public String getUserOid(SnsUserInfo snsUserInfo) {
        LoginAlk.DTO dto = getAlk(snsUserInfo);

        if (dto == null) {
            return null;
        }

        if (isMissing(dto.getUserOid())) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결 정보가 올바르지 않습니다.");
        }
        return dto.getUserOid();
    }

    @Override
    public CmUserInfo getUserInfo(SnsUserInfo snsUserInfo) {
        String userOid = getUserOid(snsUserInfo);

        if (userOid == null) {
            return null;
        }

        return userInfoInterService.get(userOid);
    }

    @Override
    public boolean isExist(SnsUserInfo snsUserInfo) {
        LoginAlk.DTO dto = getAlk(snsUserInfo);
        return dto != null;
    }

    @Override
    @Transactional
    public CmUserInfo newSnsUser(String userOid, SnsUserInfo snsUserInfo) {

        String alkId = validatedAlkId(snsUserInfo);

        if (userOid != null && !userOid.isEmpty() && userOid.isBlank()) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결 사용자 정보가 올바르지 않습니다.");
        }
        LoginAlk.DTO existing = loginUserInterService.getAlk("SNS", snsUserInfo.getAlkSite(), alkId);
        if (existing != null && (StringCheck.isEmpty(userOid) || !userOid.equals(existing.getUserOid()))) {
            // 익명 기존 연결은 로그인 분기가 처리한다. 다른 소유자로의 연결 변경도 HR 쓰기 전에 거부한다.
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결을 등록할 수 없습니다.");
        }

        String email = snsUserInfo.getEmail();

        String name = snsUserInfo.getName();
        if (StringCheck.isEmpty(name)) {
            // email은 HASHCODE로 만들어 입력
            name = "noname";
        }

        String userStatus = UserStatusType.ACTIVE.name();

        String compOid = "corpcompany0001"; // 기본 회사

        String alkType = "SNS";

        CmUserInfo userInfo = null;

        if (StringCheck.isEmpty(userOid)) {
            HrUser.DTO dto = HrUser.DTO
                    .builder()
                    .userId(alkId)
                    .userEmail(email)
                    .userName(name)
                    .userStatus(userStatus)
                    .division(UserDivisionType.EXTERNAL.name())
                    .build();

            userInfo = userInfoInterService.add(dto);
            requireUserInfo(userInfo, null);

            String password = RandomUtil.getBase64Url(32);

            LoginUserInfo.DTO loginUserDTO = LoginUserInfo.DTO
                    .builder()
                    .oid(userInfo.getOid())
                    .compOid(compOid)
                    .userId(userInfo.getUserId())
                    .password(password)
                    .loginStatus(userStatus)
                    .twoFactorYn(CmConst.NO)
                    .lockedYn(CmConst.NO)
                    .build();

            loginUserInterService.registerLoginInfo(loginUserDTO);

        } else {
            userInfo = userInfoInterService.get(userOid);
            requireUserInfo(userInfo, userOid);
        }

        LoginAlk.DTO alkDTO = LoginAlk.DTO
                .builder()
                .compOid(compOid)
                .alkType(alkType)
                .alkSite(snsUserInfo.getAlkSite())
                .alkId(alkId)
                .userOid(userInfo.getOid())
                .build();

        // 사전 조회와 insert 사이의 경쟁은 create-only 계약/unique 제약에 맡기며 기존 upsert로 대체하지 않는다.
        LoginUserInfo.DTO registered = loginUserInterService.registerAlkIfAbsent(alkDTO);
        if (registered == null || !userInfo.getOid().equals(registered.getOid())) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결 등록 결과가 올바르지 않습니다.");
        }

        return userInfo;
    }

    /**
     * 공급자 subject/site를 검증한 뒤 기존 식별키 정책 그대로 hash(subject)를 만든다.
     *
     * @param snsUserInfo 인증 라이브러리가 검증한 외부 프로필
     * @return 회사/이메일을 포함하지 않는 기존 연결 키용 subject hash
     * @throws CmException 프로필 식별값이나 hash 결과가 비어 있는 경우
     */
    private String validatedAlkId(SnsUserInfo snsUserInfo) {
        if (snsUserInfo == null || isMissing(snsUserInfo.getAlkSite()) || isMissing(snsUserInfo.getSubject())) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 사용자 식별 정보가 올바르지 않습니다.");
        }
        String alkId = hashCode(snsUserInfo.getSubject());
        if (isMissing(alkId)) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 사용자 식별 정보를 생성할 수 없습니다.");
        }
        return alkId;
    }

    /**
     * 조회/생성 경계의 결과가 실제 사용자 OID를 갖는지 검사한다. 로그인 후 연결이면 현재 OID와도 대조한다.
     *
     * @param userInfo 조회 또는 생성한 내부 사용자 프로필
     * @param expectedUserOid 로그인 후 연결의 기대 소유자. 신규 가입이면 null
     * @throws CmException 프로필 누락·빈 OID·로그인 소유자 불일치인 경우
     */
    private void requireUserInfo(CmUserInfo userInfo, String expectedUserOid) {
        if (userInfo == null
                || isMissing(userInfo.getOid())
                || (expectedUserOid != null && !expectedUserOid.equals(userInfo.getOid()))) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결 사용자 정보가 올바르지 않습니다.");
        }
    }

    /**
     * 프로필/연결 식별값의 null·빈 문자열·공백을 판별하며 유효값 자체는 정규화하지 않는다.
     *
     * @param value 검사할 식별값
     * @return 식별값이 비어 있으면 true
     */
    private boolean isMissing(String value) {
        return value == null || value.isBlank();
    }
}
