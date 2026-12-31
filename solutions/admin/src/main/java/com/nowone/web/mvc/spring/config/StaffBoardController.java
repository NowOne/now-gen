package com.nowone.web.mvc.spring.config;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffComments;
import com.nowone.cms.service.CmsStaffPosts;
import com.nowone.web.cm.http.action.HtmlAction;
import com.nowone.web.mvc.cm.http.action.impl.DefaultHttpParam;
import com.nowone.web.mvc.spring.security.PageRequestCache;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.WebUtils;

@Controller
@ConditionalOnClass(name = "com.nowone.cms.service.CmsStaffPosts")
@RequestMapping("/staff/boards")
public class StaffBoardController {
    private final CmsStaffPosts cmsStaffPosts;
    private final CmsStaffComments cmsStaffComments;
    private final CmsStaffAccess cmsStaffAccess;
    private final LoggedInfoService loggedInfoService;
    private final HtmlAction htmlAction;

    public StaffBoardController(
            CmsStaffPosts cmsStaffPosts,
            CmsStaffComments cmsStaffComments,
            CmsStaffAccess cmsStaffAccess,
            LoggedInfoService loggedInfoService,
            @Qualifier("defaultAdminLoginHttpAction") HtmlAction htmlAction) {
        this.cmsStaffPosts = cmsStaffPosts;
        this.cmsStaffComments = cmsStaffComments;
        this.cmsStaffAccess = cmsStaffAccess;
        this.loggedInfoService = loggedInfoService;
        this.htmlAction = htmlAction;
    }

    @GetMapping
    public Object home(HttpServletRequest request, HttpServletResponse response, Model model) {
        response.setHeader("Cache-Control", "no-store");
        if (!loggedInfoService.isLogin()) {
            new PageRequestCache().saveRequest(request, response);
            model.addAttribute("staffLogin", true);
            return htmlAction.perform(new DefaultHttpParam(request, response, model));
        }
        return asset("boards.html", "text/html");
    }

    private ResponseEntity<Resource> asset(String file, String type) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Content-Type", type + ";charset=UTF-8")
                .body(new ClassPathResource("staff/" + file));
    }

    @GetMapping("/app.js")
    public ResponseEntity<Resource> script() {
        return asset("boards.js", "text/javascript");
    }

    @GetMapping("/app.css")
    public ResponseEntity<Resource> styles() {
        return asset("boards.css", "text/css");
    }

    @GetMapping("/csrf")
    @ResponseBody
    public Map<String, String> csrf(CsrfToken csrfToken) {
        if (!loggedInfoService.isLogin()) throw new CmException(CmErrorCode.NOT_LOGIN);
        return Map.of("token", csrfToken.getToken(), "headerName", csrfToken.getHeaderName());
    }

    @GetMapping("/menu")
    @ResponseBody
    public List<CmsStaffPosts.Board> menu() {
        if (!loggedInfoService.isLogin()) throw new CmException(CmErrorCode.NOT_LOGIN);
        return cmsStaffPosts.boards();
    }

    @GetMapping("/list")
    @ResponseBody
    public CmsStaffPosts.Page list(
            @RequestParam String board,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "0") int page) {
        return cmsStaffPosts.list(board, q, page);
    }

    @GetMapping("/post")
    @ResponseBody
    public CmsStaffPosts.Post post(@RequestParam String board, @RequestParam String oid) {
        return cmsStaffPosts.get(board, oid);
    }

    public record Edit(
            String board, String oid, String revision, String title, String body, String fileOid, String requestId) {
        /** 추가 게시판 지정 등 직원 글 명령에 없는 필드는 저장 전에 거부한다. */
        @com.fasterxml.jackson.annotation.JsonAnySetter
        public void rejectUnknown(String name, Object value) {
            throw new IllegalArgumentException("지원하지 않는 글 입력 항목입니다.");
        }
    }

    @ExceptionHandler(org.springframework.http.converter.HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> invalidInput() {
        return message(400, "한 게시판에만 등록할 수 있습니다. 입력 항목을 확인하세요.");
    }

    public record Delete(String board, String oid, String revision) {}

    @PostMapping("/save")
    @ResponseBody
    public CmsStaffPosts.Post save(@RequestBody Edit input, HttpSession session) {
        if (input.oid() != null) {
            return cmsStaffPosts.save(
                    input.board(), input.oid(), input.revision(), input.title(), input.body(), input.fileOid());
        }
        String user = cmsStaffAccess.requireCreate(input.board(), CmsStaffAccess.Item.POST);
        return once(
                session,
                "post",
                user,
                input.board(),
                input.requestId(),
                () -> cmsStaffPosts.save(
                        input.board(), null, input.revision(), input.title(), input.body(), input.fileOid()),
                CmsStaffPosts.Post::oid,
                oid -> cmsStaffPosts.get(input.board(), oid));
    }

    @PostMapping("/remove")
    public ResponseEntity<Void> remove(@RequestBody Delete input) {
        cmsStaffPosts.remove(input.board(), input.oid(), input.revision());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/comments")
    @ResponseBody
    public List<CmsStaffComments.Comment> comments(@RequestParam String board, @RequestParam String oid) {
        return cmsStaffComments.list(board, oid);
    }

    public record CommentEdit(String board, String oid, String id, String parentId, String body, String requestId) {}

    public record CommentDelete(String board, String oid, String id) {}

    public record CommentSaved(String id) {}

    @PostMapping("/comment")
    @ResponseBody
    public CommentSaved comment(@RequestBody CommentEdit input, HttpSession session) {
        if (input.id() != null) {
            return new CommentSaved(
                    cmsStaffComments.save(input.board(), input.oid(), input.id(), input.parentId(), input.body()));
        }
        String user = cmsStaffAccess.requireCreate(
                input.board(), input.parentId() == null ? CmsStaffAccess.Item.COMMENT : CmsStaffAccess.Item.REPLY);
        return once(
                session,
                "comment:" + input.oid() + ":" + input.parentId(),
                user,
                input.board(),
                input.requestId(),
                () -> new CommentSaved(
                        cmsStaffComments.save(input.board(), input.oid(), null, input.parentId(), input.body())),
                CommentSaved::id,
                id -> {
                    // 같은 요청도 원글과 댓글을 여전히 읽을 수 있을 때만 성공으로 응답한다.
                    if (cmsStaffComments.list(input.board(), input.oid()).stream()
                            .noneMatch(row -> id.equals(row.id()) && row.mine() && !row.deleted()))
                        throw new CmException(CmErrorCode.DATA_NOT_FOUND);
                    return new CommentSaved(id);
                });
    }

    @PostMapping("/remove-comment")
    public ResponseEntity<Void> removeComment(@RequestBody CommentDelete input) {
        cmsStaffComments.remove(input.board(), input.oid(), input.id());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(CmException.class)
    public ResponseEntity<Map<String, String>> failure(CmException error, HttpServletRequest request) {
        if (request.getRequestURI().endsWith("comment")
                && CmErrorCode.DATA_VALIDATE_ERROR.getErrorId().equals(error.getErrorId()))
            return message(400, "답글 대상과 댓글 내용을 확인하세요. 공백을 제외한 내용이 필요하며 최대 2,000자입니다.");
        if ("draftRevisionConflict".equals(error.getMsgNameId()))
            return message(409, "다른 사람이 먼저 수정했습니다. 입력한 내용을 복사하고 최신 글을 다시 열어 주세요.");
        if (CmErrorCode.ACCESS_DENIED.getErrorId().equals(error.getErrorId())
                || CmErrorCode.NOT_LOGIN.getErrorId().equals(error.getErrorId()))
            return message(403, "접근 권한이 없습니다. 로그인과 현재 소속을 확인하세요.");
        if (CmErrorCode.DATA_NOT_FOUND.getErrorId().equals(error.getErrorId()))
            return message(404, "글이나 댓글을 찾을 수 없습니다. 목록에서 다시 확인하세요.");
        return message(400, "제목과 본문, 첨부 파일을 확인한 뒤 다시 시도하세요.");
    }

    private ResponseEntity<Map<String, String>> message(int status, String text) {
        return ResponseEntity.status(status)
                .cacheControl(CacheControl.noStore())
                .body(Map.of("message", text));
    }

    private record Submitted(String kind, String user, String board, String key) implements Serializable {}

    /** 같은 로그인 세션의 중복 등록만 합친다. 내용은 보관하지 않고 재요청 시 열람 권한을 다시 확인한다. */
    @SuppressWarnings("unchecked")
    static <T> T once(
            HttpSession session,
            String kind,
            String user,
            String board,
            String requestId,
            java.util.function.Supplier<T> create,
            java.util.function.Function<T, String> id,
            java.util.function.Function<String, T> reload) {
        if (requestId == null || !requestId.matches("[A-Za-z0-9_-]{1,80}"))
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        Submitted key = new Submitted(kind, user, board, requestId);
        synchronized (WebUtils.getSessionMutex(session)) {
            String name = StaffBoardController.class.getName();
            LinkedHashMap<Submitted, String> recent = (LinkedHashMap<Submitted, String>) session.getAttribute(name);
            if (recent == null) recent = new LinkedHashMap<>();
            if (recent.containsKey(key)) return reload.apply(recent.get(key));
            T result = create.get();
            recent.put(key, id.apply(result));
            if (recent.size() > 64) recent.pollFirstEntry();
            session.setAttribute(name, recent);
            return result;
        }
    }
}
