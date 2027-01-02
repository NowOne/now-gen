package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatService;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assist")
public class ChatAssistant {
    private final ChatSession chatSession;
    private final ChatService chatService;
    private final ChatAssistantModel.Policy policy;

    ChatAssistant(ChatSession chatSession, ChatService chatService, ChatAssistantModel.Policy policy) {
        this.chatSession = chatSession;
        this.chatService = chatService;
        this.policy = policy;
    }

    record Query(String roomId, long first, long last, List<Long> versions) {}

    record Suggestion(String model, List<Long> highlights, List<Long> actions, String reply, List<Long> versions) {}

    private List<Message> sources(Query q) {
        if (q.first() < 1 || q.last() < q.first() || q.last() - q.first() >= 30 || q.last() == Long.MAX_VALUE)
            throw new IllegalArgumentException();
        int size = (int) (q.last() - q.first() + 1);
        var rows = chatService.history(q.roomId(), q.last() + 1, size).entries();
        if (rows.size() != size || rows.getFirst().message().messageSeq() != q.first())
            throw new IllegalArgumentException();
        var texts = rows.stream()
                .map(Entry::message)
                .filter(m -> "TEXT".equals(m.content().type()))
                .toList();
        if (texts.isEmpty()
                || texts.stream().mapToLong(m -> m.content().body().length()).sum() > 16000)
            throw new IllegalArgumentException();
        return texts;
    }

    private List<Long> positions(List<Message> source, List<Integer> indices) {
        return indices.stream().distinct().map(i -> source.get(i).messageSeq()).toList();
    }

    @PostMapping
    ResponseEntity<Suggestion> suggest(@RequestBody Query query) {
        try {
            return chatSession.inCompany(() -> {
                Actor actor = chatSession.current();
                var provider = policy.selectFor(actor).orElseThrow();
                var source = sources(query);
                List<Long> versions = source.stream().map(Message::changeSeq).toList();
                if (query.versions() != null && !query.versions().equals(versions))
                    return ResponseEntity.status(409).build();
                // 모델에는 일반 본문만 보낸다. 출력은 선택 구간의 위치와 사전에 정의한 답변 유형으로 제한한다.
                var selection = provider.select(
                        source.stream().map(m -> m.content().body()).toList());
                if (!actor.equals(chatSession.current()) || !source.equals(sources(query)))
                    return ResponseEntity.status(409).build();
                String reply = switch (selection.reply()) {
                    case CHECK_TIME -> "제안된 일정이 여러 개입니다. 최종 일정을 확인해 주시겠어요?";
                    case CHECK_TASK -> "요청하신 내용을 확인했습니다. 담당자와 기한을 확인해 주세요.";
                    case ACK -> "공유해 주신 내용 확인했습니다. 감사합니다.";
                };
                return ResponseEntity.ok()
                        .cacheControl(org.springframework.http.CacheControl.noStore())
                        .body(new Suggestion(
                                provider.name(),
                                positions(source, selection.highlights()),
                                positions(source, selection.actions()),
                                reply,
                                versions));
            });
        } catch (RuntimeException failure) {
            return ResponseEntity.status(403).build();
        }
    }
}
