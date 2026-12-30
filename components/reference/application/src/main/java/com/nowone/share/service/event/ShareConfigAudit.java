package com.nowone.share.service.event;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.share.cmm.dto.ShareConfig;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 설정값을 담지 않는 변경 통지에만 감사 정책을 적용한다. 기존 상세 이력 이벤트와 중복하지 않는다. */
@Component
public class ShareConfigAudit {
    private enum Delivery {
        OFF,
        MANDATORY,
        IMPORTANT,
        NORMAL,
        OPTIONAL
    }

    private static final Logger log = LoggerFactory.getLogger(ShareConfigAudit.class);
    private final EventHistoryService eventHistoryService;
    private final Environment environment;
    private final TransactionTemplate transaction;

    public ShareConfigAudit(
            EventHistoryService eventHistoryService,
            Environment environment,
            PlatformTransactionManager platformTransactionManager) {
        this.eventHistoryService = eventHistoryService;
        this.environment = environment;
        this.transaction = new TransactionTemplate(platformTransactionManager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** 필수 기록은 원본 쓰기와 같은 트랜잭션에서 실패하도록 하고, 나머지는 커밋된 변경만 처리한다. */
    @EventListener
    public void onChange(ShareConfig.Event event) {
        if (!ShareModelEvents.isCacheOnly(event)) return;
        Delivery delivery = environment.getProperty("now.audit.share-config.delivery", Delivery.class, Delivery.OFF);
        if (delivery == Delivery.OFF) return;
        if (!TransactionSynchronizationManager.isActualTransactionActive()
                || "NONE".equalsIgnoreCase(environment.getProperty("now.history.ShareConfig.level"))) {
            throw new IllegalStateException("설정 감사에는 쓰기 트랜잭션과 이력 저장이 필요합니다.");
        }
        if (delivery == Delivery.MANDATORY) {
            eventHistoryService.add(event);
            return;
        }
        Path directory = delivery == Delivery.IMPORTANT
                ? Path.of(environment.getRequiredProperty("now.audit.share-config.fallback-directory"))
                : null;
        if (directory != null && (!Files.isDirectory(directory) || !Files.isWritable(directory))) {
            throw new IllegalStateException("설정 감사 대체 디렉터리를 확인하세요.");
        }
        CmRequestContext context = CmScopedHelper.ctxOrSystem();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ScopedValue.where(CmScopedHelper.CTX, context).run(() -> deliver(event, delivery, directory, context));
            }
        });
    }

    private void deliver(ShareConfig.Event event, Delivery delivery, Path directory, CmRequestContext context) {
        int attempts = delivery == Delivery.NORMAL ? 3 : 1;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                transaction.executeWithoutResult(status -> eventHistoryService.add(event));
                return;
            } catch (RuntimeException error) {
                if (attempt < attempts) continue;
                log.warn(
                        "설정 감사 실패 delivery={} attempts={} exception={}",
                        delivery,
                        attempts,
                        error.getClass().getName());
            }
        }
        if (directory == null) return;
        // 예외 메시지와 DTO는 비밀 설정을 포함할 수 있다. 사건 식별자만 별도 보관한다.
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("requestId", context.getRequestId());
        record.put("compOid", context.getCompOid());
        record.put("targetOid", event.getTargetOid());
        record.put("action", event.getEventType());
        record.put("time", System.currentTimeMillis());
        try {
            ByteBuffer buffer = StandardCharsets.UTF_8.encode(JsonUtil.objectToString(record));
            Path pending = Files.createTempFile(directory, "share-config-", ".pending");
            try (FileChannel file = FileChannel.open(pending, StandardOpenOption.WRITE)) {
                while (buffer.hasRemaining()) file.write(buffer);
                file.force(true);
            }
            Files.move(pending, pending.resolveSibling(pending.getFileName() + ".json"));
        } catch (IOException | RuntimeException error) {
            log.error("설정 감사 대체 기록 실패 exception={}", error.getClass().getName());
        }
    }
}
