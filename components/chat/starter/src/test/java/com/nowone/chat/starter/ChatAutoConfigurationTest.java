package com.nowone.chat.starter;

import static com.nowone.chat.cmm.Chat.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ChatAutoConfigurationTest {
    private final ChatRepository repository = mock(ChatRepository.class);
    private final ChatIdentity identity = mock(ChatIdentity.class);
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ChatAutoConfiguration.class))
            .withBean(ChatRepository.class, () -> repository)
            .withBean(ChatIdentity.class, () -> identity)
            .withBean(
                    PlatformTransactionManager.class,
                    () -> new DataSourceTransactionManager(new DriverManagerDataSource("jdbc:h2:mem:chat")));

    /** 기본 조립에서 같은 타입의 빈은 하나이고 호스트가 제공한 서비스와 알림, 카드 구현을 덮어쓰지 않는다. */
    @Test
    void replaceDefaults() {
        ChatService service = mock(ChatService.class);
        ChatNotifier notifier = mock(ChatNotifier.class);
        ChatCardHandler handler = mock(ChatCardHandler.class);
        runner.withBean(ChatService.class, () -> service)
                .withBean(ChatNotifier.class, () -> notifier)
                .withBean("yesNoCardHandler", ChatCardHandler.class, () -> handler)
                .run(context -> {
                    assertThat(context.getBean(ChatService.class)).isSameAs(service);
                    assertThat(context.getBean(ChatNotifier.class)).isSameAs(notifier);
                    assertThat(context.getBean(ChatCardHandler.class)).isSameAs(handler);
                });
    }

    /** 실제 트랜잭션에서 질문을 저장하고 답을 롤백하면 커밋한 질문의 변경 신호만 한 번 전달한다. */
    @Test
    void notifyOnlyCommittedChanges() {
        List<Changed> signals = new ArrayList<>();
        runner.withBean(ChatNotifier.class, () -> signals::add).run(context -> {
            ChatService service = context.getBean(ChatService.class);
            Actor sender = new Actor("corp", "a");
            Actor receiver = new Actor("corp", "b");
            Room room = new Room("r", 99, 104);
            Send send = new Send("r", "request", new Content("YES_NO", 1, "참석합니까?"));
            Message card = new Message("card", "r", "a", "request", 100, 105, send.content());
            when(identity.current()).thenReturn(sender);
            when(repository.memberRoom(sender, "r", true)).thenReturn(Optional.of(room));
            when(repository.append(sender, room, send)).thenReturn(card);
            TransactionTemplate tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
            tx.executeWithoutResult(status -> {
                assertThat(service.send(send)).isEqualTo(card);
                assertThat(signals).isEmpty();
            });
            assertThat(signals).containsExactly(new Changed("corp", "r", 105));
            Room updated = new Room("r", 100, 105);
            Respond respond = new Respond("r", "card", "YES");
            Answer answer = new Answer("r", "card", "b", "YES", 106);
            when(identity.current()).thenReturn(receiver);
            when(repository.memberRoom(receiver, "r", true)).thenReturn(Optional.of(updated));
            when(repository.entry(receiver, "r", "card")).thenReturn(Optional.of(new Entry(card, null)));
            when(repository.saveAnswer(receiver, updated, respond)).thenReturn(answer);
            tx.executeWithoutResult(status -> {
                assertThat(service.respond(respond)).isEqualTo(answer);
                status.setRollbackOnly();
            });
            assertThat(signals).containsExactly(new Changed("corp", "r", 105));
            assertThat(service.respond(respond)).isEqualTo(answer);
            assertThat(signals).containsExactly(new Changed("corp", "r", 105), new Changed("corp", "r", 106));
        });
    }

    /** 다른 카드가 등록돼도 기본 질문 처리기와 알림은 유지되고 기본 서비스는 하나만 생성된다. */
    @Test
    void additionalHandlerKeepsYesNo() {
        runner.withBean("otherCard", ChatCardHandler.class, () -> mock(ChatCardHandler.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(ChatService.class).hasSingleBean(ChatNotifier.class);
                    assertThat(context.getBeansOfType(ChatCardHandler.class)).hasSize(2);
                    assertThat(context.getBean("yesNoCardHandler", ChatCardHandler.class)
                                    .supports("YES_NO", 1))
                            .isTrue();
                });
    }
}
