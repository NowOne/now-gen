package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatException;
import com.nowone.chat.service.ChatService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatAssistantModel.Policy assistantPolicy;
    private final ChatSession chatSession;
    private final String brand;
    private final ChatService chatService;

    private final List<ChatCardView> chatCardViews;

    ChatController(
            ChatAssistantModel.Policy assistantPolicy,
            ChatSession chatSession,
            ChatService chatService,
            @Value("${now.chat.brand:default}") String brand,
            List<ChatCardProvider> chatCardProviders,
            List<com.nowone.chat.service.ChatCardHandler> chatCardHandlers) {
        this.chatCardViews = chatCardProviders.stream()
                .map(ChatCardProvider::view)
                .filter(view -> chatCardHandlers.stream()
                                .filter(h -> h.supports(view.type(), view.version()))
                                .count()
                        == 1)
                .toList();
        this.brand = "teal".equals(brand) ? brand : "default";
        this.assistantPolicy = assistantPolicy;
        this.chatSession = chatSession;
        this.chatService = chatService;
    }

    record Home(
            Actor actor,
            List<String> peers,
            List<Conversation> rooms,
            List<Receipt> receipts,
            String csrf,
            List<ChatCardView> cards,
            String brand,
            List<String> companies,
            Alerts alerts,
            boolean retentionAdmin,
            boolean assist) {}

    record Open(String peer) {}

    @GetMapping("/home")
    Home home(CsrfToken csrfToken) {
        return chatSession.inCompany(() -> {
            Actor actor = chatSession.current();
            return new Home(
                    actor,
                    chatSession.peers(actor),
                    chatService.rooms(),
                    chatService.receipts(),
                    csrfToken.getToken(),
                    chatCardViews,
                    brand,
                    chatSession.companies(actor),
                    chatService.alerts(),
                    chatSession.retentionAdmin(actor),
                    assistantPolicy.selectFor(actor).isPresent());
        });
    }

    @GetMapping("/employees")
    EmployeeLookup.Result employees(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String department,
            @RequestParam(defaultValue = "0") int offset) {
        return chatSession.inCompany(() -> chatSession.employees(q, department, offset));
    }

    record Read(String roomId, long seq) {}

    @PostMapping("/read")
    long read(@RequestBody Read read) {
        return chatSession.inCompany(() -> chatService.read(read.roomId(), read.seq()));
    }

    record Selection(String company) {}

    @PostMapping("/company")
    Actor select(@RequestBody Selection selection) {
        return chatSession.select(selection.company());
    }

    record Group(String roomId, String requestId, List<String> members) {}

    @PostMapping("/groups")
    Room group(@RequestBody Group group) {
        return chatSession.inCompany(() -> chatService.group(group.requestId(), group.members()));
    }

    @PostMapping("/invite")
    Room invite(@RequestBody Group group) {
        return chatSession.inCompany(() -> chatService.invite(group.roomId(), group.members()));
    }

    @PostMapping("/leave")
    Room leave(@RequestBody Group group) {
        return chatSession.inCompany(() -> chatService.leave(group.roomId()));
    }

    @PostMapping("/open")
    Room open(@RequestBody Open open) {
        return chatSession.inCompany(() -> chatService.open(open.peer()));
    }

    record Visible(String roomId, List<String> messageIds) {}

    @PostMapping("/interactions")
    List<Interaction> interactions(@RequestBody Visible visible) {
        return chatSession.inCompany(() -> chatService.interactions(visible.roomId(), visible.messageIds()));
    }

    @PostMapping("/reaction")
    Interaction react(@RequestBody Reaction reaction) {
        return chatSession.inCompany(() -> chatService.react(reaction));
    }

    @PostMapping("/forward")
    Message forward(@RequestBody Forward forward) {
        return chatSession.inCompany(() -> chatService.forward(forward));
    }

    @PostMapping("/send")
    Message send(@RequestBody Send send) {
        return chatSession.inCompany(() -> chatService.send(send));
    }

    @GetMapping("/search")
    List<Message> search(
            @RequestParam String q,
            @RequestParam(required = false) String roomId,
            @RequestParam(required = false) String cursorRoom,
            @RequestParam(required = false) Long before) {
        return chatSession.inCompany(() -> chatService.search(q, roomId, cursorRoom, before));
    }

    @GetMapping("/history")
    History history(
            @RequestParam String roomId,
            @RequestParam(required = false) Long before,
            @RequestParam(required = false) Long after) {
        if (after != null && (before != null || after < 0 || after > Long.MAX_VALUE - 51))
            throw new ChatException(ChatException.Code.INVALID);
        return chatSession.inCompany(() -> {
            if (after == null) return chatService.history(roomId, before, 50);
            History page = chatService.history(roomId, after + 51, 50);
            return new History(
                    page.snapshot(),
                    page.entries().stream()
                            .filter(e -> e.message().messageSeq() > after)
                            .toList());
        });
    }

    @PostMapping("/respond")
    Answer respond(@RequestBody Respond respond) {
        return chatSession.inCompany(() -> chatService.respond(respond));
    }

    @GetMapping("/changes")
    Changes changes(
            @RequestParam String roomId, @RequestParam long after, @RequestParam(required = false) Long through) {
        return chatSession.inCompany(() -> chatService.changes(roomId, after, through, 50));
    }

    @ExceptionHandler(ChatException.class)
    ResponseEntity<String> error(ChatException failure) {
        int status = switch (failure.code()) {
            case DENIED -> 403;
            case ANSWER_CONFLICT, REQUEST_CONFLICT -> 409;
            default -> 400;
        };
        return ResponseEntity.status(status).body(failure.code().name());
    }

    @PostMapping("/revise")
    Message revise(@RequestBody Revise command) {
        return chatSession.inCompany(() -> chatService.revise(command));
    }

    @GetMapping("/revisions")
    List<Revision> revisions(@RequestParam String roomId, @RequestParam String messageId) {
        return chatSession.inCompany(() -> chatService.revisions(roomId, messageId));
    }

    @PostMapping("/alerts")
    Alerts configure(@RequestBody AlertSetting setting) {
        return chatSession.inCompany(() -> chatService.configure(setting));
    }

    @GetMapping("/mentions")
    List<Mention> mentions() {
        return chatSession.inCompany(chatService::mentions);
    }

    @PostMapping("/retention")
    RetentionResult retention(@RequestBody Retention command) {
        return chatSession.inCompany(() -> chatService.retention(command));
    }

    @PostMapping("/work")
    Message createWork(@RequestBody Work cmd) {
        return chatSession.inCompany(() -> chatService.createWork(cmd));
    }

    record WorkRef(String roomId, String messageId) {}

    @GetMapping("/work")
    WorkDetail detail(@RequestParam String roomId, @RequestParam String messageId) {
        return chatSession.inCompany(() -> chatService.work(roomId, messageId, false));
    }

    @PostMapping("/work/finish")
    WorkDetail finish(@RequestBody WorkRef ref) {
        return chatSession.inCompany(() -> chatService.work(ref.roomId(), ref.messageId(), true));
    }
}
