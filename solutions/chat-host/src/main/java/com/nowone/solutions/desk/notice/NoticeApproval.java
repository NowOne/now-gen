package com.nowone.solutions.desk.notice;

import com.nowone.approval.inter.ApprovalService;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.ChatException;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.web.chat.*;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/approval")
@ConditionalOnProperty(
        prefix = "now.chat.approval",
        name = {"company", "reviewer"})
@EntityScan(basePackages = {"com.nowone.approval.persistence.jpa", "com.nowone.solutions.desk.notice"})
@ComponentScan(
        basePackages = "com.nowone.approval",
        useDefaultFilters = false,
        includeFilters = @ComponentScan.Filter({Service.class, Repository.class}))
@Import(NoticeAction.class)
public class NoticeApproval {
    @Bean
    static IdGenerator idGenerator() {
        return () -> UUID.randomUUID().toString();
    }

    @Bean
    static CmAccessChecker cmAccessChecker() {
        return (id, path) -> false;
    }

    @Bean
    static LoggedInfoService securityLoggedInfoService(ChatSession session) {
        return () -> {
            Actor actor = session.current();
            return CmUserInfo.builder()
                    .oid(actor.user())
                    .compOid(actor.company())
                    .build();
        };
    }

    @Bean
    static ChatCardProvider noticeView() {
        return () -> new ChatCardView(
                "APPROVAL",
                1,
                "공지 게시 결재",
                List.of(new ChatCardView.Choice("승인", "APPROVED"), new ChatCardView.Choice("반려", "REJECTED")));
    }

    private final NoticeAction action;
    private final ChatSession session;
    private final ChatRepository repository;
    private final ApprovalService approvals;
    private final TransactionTemplate tx;

    public NoticeApproval(
            NoticeAction action,
            ChatSession session,
            ChatRepository repository,
            ApprovalService approvals,
            PlatformTransactionManager manager) {
        this.action = action;
        this.session = session;
        this.repository = repository;
        this.approvals = approvals;
        this.tx = new TransactionTemplate(manager);
    }

    private ChatException denied() {
        return new ChatException(ChatException.Code.DENIED);
    }

    private Actor member(String room, boolean lock) {
        Actor actor = session.current();
        action.checkScope(actor.company(), actor.company());
        repository.memberRoom(actor, room, lock).orElseThrow(this::denied);
        return actor;
    }

    @PostMapping
    Message request(@RequestBody Send input) {
        return session.inCompany(() -> tx.execute(s -> {
            member(input.roomId(), true);
            Content c = input.content();
            if (c == null || !action.supports(c.type(), c.version()) || c.body().length() > 1000)
                throw new ChatException(ChatException.Code.INVALID);
            String oid = approvals.request(action, input.requestId(), input).oid();
            return action.post(input, oid);
        }));
    }

    private String reference(String room, String message, boolean lock) {
        Actor actor = member(room, lock);
        Content content = repository
                .entry(actor, room, message)
                .orElseThrow(this::denied)
                .message()
                .content();
        if (!action.supports(content.type(), content.version())) throw denied();
        return content.body();
    }

    record View(String summary, Status status, long version, List<Command> commands) {}

    @GetMapping
    View detail(@RequestParam String roomId, @RequestParam String messageId) {
        return session.inCompany(() -> tx.execute(s -> {
            Detail detail = approvals.detail(action, reference(roomId, messageId, false));
            var item = detail.item();
            return new View(
                    item.preview().summary(),
                    item.receipt().status(),
                    item.receipt().version(),
                    detail.commands());
        }));
    }

    record Vote(String roomId, String messageId, Status status, long version, String key) {}

    @PostMapping("/decision")
    ApprovalService.Receipt decide(@RequestBody Vote vote) {
        return session.inCompany(() -> tx.execute(s -> {
            String oid = reference(vote.roomId(), vote.messageId(), true);
            if (vote.status() == Status.WITHDRAWN) {
                return approvals.withdraw(action, oid, vote.version(), "채팅에서 신청 회수");
            }
            return approvals.decide(action, oid, new Decision(vote.version(), vote.status(), "공지 게시 결재", vote.key()));
        }));
    }

    @ExceptionHandler({CmException.class, ChatException.class})
    ResponseEntity<String> error(RuntimeException error) {
        return ResponseEntity.status(
                        error instanceof ChatException e && e.code() == ChatException.Code.INVALID ? 400 : 403)
                .body("DENIED");
    }
}
