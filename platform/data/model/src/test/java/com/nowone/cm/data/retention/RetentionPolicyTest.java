package com.nowone.cm.data.retention;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.retention.RetentionPolicy.Action;
import com.nowone.cm.data.retention.RetentionPolicy.Hold;
import com.nowone.cm.data.retention.RetentionPolicy.Target;
import com.nowone.cm.exception.CmException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class RetentionPolicyTest {
    private final ScopedValue.Carrier company =
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "session", "A"));

    /** 같은 시각의 자료라도 업무 기간에 따라 만료 경계가 다르며 처리 방식은 해당 정책만 따른다. */
    @ParameterizedTest
    @EnumSource(Action.class)
    void comparesBoundaries(Action action) {
        RetentionPolicy audit = new RetentionPolicy("A", "ShareHistory", Duration.ofDays(30), action, List.of());
        RetentionPolicy file = new RetentionPolicy("A", "FlmFileItem", Duration.ofDays(1), Action.DESTROY, List.of());
        long at = 100L + Duration.ofDays(1).toMillis();
        company.run(() -> {
            assertTrue(file.preview("FlmFileItem", "x", 100L, at - 1).isEmpty());
            assertEquals(Optional.of(new Target("x", Action.DESTROY)), file.preview("FlmFileItem", "x", 100L, at));
            assertTrue(audit.preview("ShareHistory", "x", 100L, at).isEmpty());
            assertEquals(
                    Optional.of(new Target("x", action)),
                    audit.preview(
                            "ShareHistory",
                            "x",
                            100L,
                            100L + Duration.ofDays(30).toMillis()));
        });
    }

    /** 같은 대상에 명령이 겹치면 하나만 해제해도 다른 명령이 계속 보호한다. */
    @Test
    void respectsOverlappingHolds() {
        RetentionPolicy policy = new RetentionPolicy(
                "A",
                "audit",
                Duration.ofMillis(1),
                Action.DESTROY,
                List.of(new Hold("x", 5, 8L), new Hold("x", 7, null)));
        company.run(() -> {
            assertTrue(policy.preview("audit", "x", 1L, 4).isPresent());
            assertTrue(policy.preview("audit", "x", 1L, 5).isEmpty());
            assertTrue(policy.preview("audit", "x", 1L, 8).isEmpty());
            assertTrue(policy.preview("audit", "y", 1L, 8).isPresent());
            assertTrue(policy.preview("audit", "y", 0L, 8).isEmpty());
            assertTrue(policy.preview("audit", "y", null, 8).isEmpty());
        });
    }

    /** 잘못된 명령·기간과 회사 또는 도메인이 다른 호출은 후보를 반환하지 않는다. */
    @Test
    void rejectsInvalidScopeAndTime() {
        assertThrows(IllegalArgumentException.class, () -> new Hold("x", 9, 8L));
        for (Duration period : List.of(
                Duration.ZERO, Duration.ofNanos(1), Duration.ofMillis(-1), Duration.ofSeconds(Long.MAX_VALUE))) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> new RetentionPolicy("A", "audit", period, Action.DESTROY, List.of()));
        }
        RetentionPolicy policy = new RetentionPolicy("B", "audit", Duration.ofDays(1), Action.DESTROY, List.of());
        assertThrows(CmException.class, () -> policy.cutoff("audit", 0));
        company.run(() -> assertThrows(CmException.class, () -> policy.cutoff("audit", 0)));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "s", "B"))
                .run(() -> {
                    assertThrows(CmException.class, () -> policy.cutoff("file", 0));
                    assertThrows(IllegalArgumentException.class, () -> policy.cutoff("audit", -1));
                });
    }
}
