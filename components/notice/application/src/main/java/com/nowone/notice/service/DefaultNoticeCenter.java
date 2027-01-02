package com.nowone.notice.service;

import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeRule;
import com.nowone.notice.persistence.NoticeRepository;
import com.nowone.notice.persistence.NoticeRepository.State;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

public class DefaultNoticeCenter implements NoticeCenter {
    private static final System.Logger LOG = System.getLogger(DefaultNoticeCenter.class.getName());
    private static final long RETRY_DELAY = 60_000;
    private final NoticeRepository noticeRepository;
    private final TransactionTemplate required;
    private final TransactionTemplate independent;
    private final List<NoticeRule> noticeRules;
    private final NoticeAudience noticeAudience;
    private final ApplicationEventPublisher applicationEventPublisher;

    public DefaultNoticeCenter(
            NoticeRepository noticeRepository,
            PlatformTransactionManager platformTransactionManager,
            NoticeAudience noticeAudience,
            ApplicationEventPublisher applicationEventPublisher,
            List<NoticeRule> noticeRules) {
        this.noticeRepository = noticeRepository;
        this.noticeRules = List.copyOf(noticeRules);
        required = new TransactionTemplate(platformTransactionManager);
        independent = new TransactionTemplate(platformTransactionManager);
        independent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.noticeAudience = noticeAudience;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    private static void checkOwner(String company, String recipient) {
        if (company == null
                || company.isBlank()
                || company.length() > 50
                || recipient == null
                || recipient.isBlank()
                || recipient.length() > 50) throw new IllegalArgumentException("회사와 수신자를 확인하세요.");
    }

    @Override
    public void enqueue(Message message, Collection<String> recipients) {
        if (recipients.isEmpty()) throw new IllegalArgumentException("수신자가 필요합니다.");
        // 중복 요청이 서로 다른 순서로 들어와도 같은 순서로 키를 확보한다.
        TreeSet<String> targets = new TreeSet<>();
        for (String user : recipients) {
            checkOwner(message.company(), user);
            targets.add(user);
        }
        required.executeWithoutResult(tx -> {
            for (String user : targets) noticeRepository.enqueue(message, user);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    long now = System.currentTimeMillis();
                    if (message.dueAt() <= now)
                        for (String user : targets)
                            deliver(new Delivered(message.company(), user, message.eventId()), now);
                }
            });
        });
    }

    @Override
    public int deliverDue(String company, long now, int limit) {
        checkLimit(limit);
        if (company == null || company.isBlank() || company.length() > 50)
            throw new IllegalArgumentException("회사를 확인하세요.");
        int count = 0;
        for (Delivered target : noticeRepository.due(company, now, limit)) if (deliver(target, now)) count++;
        return count;
    }

    private State outcome(Delivered target, Level level) {
        if (!noticeAudience.eligible(target.company(), target.recipient(), target.eventId())) return State.INELIGIBLE;
        if (!requiredFor(target.company(), target.recipient(), target.eventId())) return State.OBSOLETE;
        if (muted(target.company(), target.recipient(), level)) return State.MUTED;
        return State.DELIVERED;
    }

    private boolean deliver(Delivered target, long now) {
        try {
            boolean delivered = Boolean.TRUE.equals(independent.execute(tx -> noticeRepository
                    .lockDue(target, now)
                    .map(row -> {
                        State state = outcome(target, row.level());
                        noticeRepository.record(target, now, state, now);
                        return state == State.DELIVERED;
                    })
                    .orElse(false)));
            if (!delivered) return false;
        } catch (RuntimeException failure) {
            retry(target, now, failure);
            return false;
        }
        // 전달 트랜잭션이 확정된 뒤의 신호 실패로 발송을 재시도하지 않는다.
        try {
            applicationEventPublisher.publishEvent(target);
        } catch (RuntimeException failure) {
            LOG.log(System.Logger.Level.WARNING, "실시간 알림 신호 실패. 전달한 항목은 알림함에 보존됩니다.", failure);
        }
        return true;
    }

    private void retry(Delivered target, long now, RuntimeException failure) {
        LOG.log(System.Logger.Level.WARNING, "알림 처리 실패. 대기 중인 항목을 재시도합니다.", failure);
        try {
            independent.executeWithoutResult(tx -> noticeRepository
                    .lockDue(target, now)
                    .ifPresent(row -> {
                        State state = row.attempts() >= 4 ? State.FAILED : State.RETRY;
                        noticeRepository.record(
                                target, now, state, Math.min(now, Long.MAX_VALUE - RETRY_DELAY) + RETRY_DELAY);
                    }));
        } catch (RuntimeException unavailable) {
            LOG.log(System.Logger.Level.ERROR, "재시도 기록 실패. 미처리 항목을 유지합니다.", unavailable);
        }
    }

    private static void checkLimit(int limit) {
        if (limit < 1 || limit > 500) throw new IllegalArgumentException("조회 건수는 1~500입니다.");
    }

    @Override
    public List<Message> inbox(String company, String recipient, int limit) {
        checkOwner(company, recipient);
        checkLimit(limit);
        return noticeRepository.inbox(company, recipient, limit).stream()
                .filter(row -> noticeAudience.eligible(company, recipient, row.eventId()))
                .filter(row -> requiredFor(company, recipient, row.eventId()))
                .toList();
    }

    private boolean requiredFor(String company, String recipient, String eventId) {
        return noticeRules.stream().allMatch(rule -> rule.stillRequired(company, recipient, eventId));
    }

    private boolean muted(String company, String recipient, Level level) {
        return (level == Level.NORMAL || level == Level.OPTIONAL) && noticeRepository.muted(company, recipient, level);
    }

    @Override
    public Map<Level, Boolean> preferences(String company, String recipient) {
        checkOwner(company, recipient);
        EnumMap<Level, Boolean> values = new EnumMap<>(Level.class);
        for (Level level : Level.values()) values.put(level, !muted(company, recipient, level));
        return Map.copyOf(values);
    }

    @Override
    public void preference(String company, String recipient, Level level, boolean enabled) {
        checkOwner(company, recipient);
        Objects.requireNonNull(level);
        if (!enabled && (level == Level.CRITICAL || level == Level.REQUIRED))
            throw new IllegalArgumentException("필수 알림은 해제할 수 없습니다.");
        required.executeWithoutResult(tx -> noticeRepository.setMuted(company, recipient, level, !enabled));
    }
}
