package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.ChatException;
import com.nowone.chat.service.ChatWorkProvider;
import java.util.List;

record LocalWorkProvider(ChatRepository chatRepository, String type, String label)
        implements ChatWorkProvider, ChatCardProvider {
    @Override
    public boolean supports(String kind, int version) {
        return type.equals(kind) && version == 1;
    }

    @Override
    public void validate(Content content) {
        throw new ChatException(ChatException.Code.DENIED);
    }

    @Override
    public void validateAnswer(Actor actor, Message message, String value) {
        throw new ChatException(ChatException.Code.DENIED);
    }

    @Override
    public ChatCardView view() {
        return new ChatCardView(type, 1, label, List.of(new ChatCardView.Choice("완료", "DONE")));
    }

    @Override
    public String create(Actor actor, Work command) {
        return chatRepository.createWork(actor, command);
    }

    @Override
    public WorkDetail detail(Actor actor, String reference, boolean finish) {
        return chatRepository.work(actor, reference, finish);
    }
}
