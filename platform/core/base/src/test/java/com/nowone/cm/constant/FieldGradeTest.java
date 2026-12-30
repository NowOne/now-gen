package com.nowone.cm.constant;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.FieldGrade.Channel;
import com.nowone.cm.constant.FieldGrade.Reader;
import com.nowone.cm.constant.FieldGrade.Search;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FieldGradeTest {
    /** 다섯 등급을 같은 입력으로 비교한다. 외부·AI·로그·오류는 공개값만 허용한다. */
    @Test
    void checksGradeMatrix() {
        Map<String, FieldGrade> labels = Map.of(
                "publicTitle",
                FieldGrade.PUBLIC,
                "status",
                FieldGrade.INTERNAL,
                "userEmail",
                FieldGrade.PERSONAL,
                "payload",
                FieldGrade.SENSITIVE,
                "password",
                FieldGrade.SECRET);
        for (var item : labels.entrySet()) {
            FieldGrade grade = FieldGrade.of(item.getKey());
            assertEquals(item.getValue(), grade);
            boolean visible = grade == FieldGrade.PUBLIC;
            assertEquals(visible ? "value" : null, grade.display("value", Reader.ANONYMOUS));
            assertEquals(
                    switch (grade) {
                        case PUBLIC, INTERNAL -> "value";
                        case PERSONAL -> "***";
                        default -> null;
                    },
                    grade.display("value", Reader.MEMBER));
            assertEquals(grade == FieldGrade.SECRET ? null : "value", grade.display("value", Reader.AUTHORIZED));
            assertEquals(grade != FieldGrade.PUBLIC && grade != FieldGrade.INTERNAL, grade.protectedStorage());
            assertEquals(
                    switch (grade) {
                        case PUBLIC, INTERNAL -> Search.NORMAL;
                        case PERSONAL -> Search.EXACT_HASH;
                        default -> Search.FORBIDDEN;
                    },
                    grade.search());
            for (Channel channel : Channel.values()) {
                String expected =
                        visible || (channel == Channel.HISTORY && grade == FieldGrade.INTERNAL) ? "value" : null;
                assertEquals(expected, grade.transfer("value", channel));
            }
        }
        assertNull(FieldGrade.of("notDeclared").transfer("value", Channel.AI));
        assertNull(FieldGrade.of("ACCESS_token").transfer("value", Channel.HISTORY));
    }

    /** 모델·외부 전송 경계에서는 수신 함수에 허용 필드 사본만 전달한다. */
    @Test
    void restrictsOutboundCopies() {
        var row = Map.of(
                "publicTitle",
                "public",
                "status",
                "internal",
                "userEmail",
                "personal",
                "payload",
                "sensitive",
                "password",
                "secret",
                "unknown",
                "unclassified");
        for (var channel : java.util.List.of(Channel.AI, Channel.EXTERNAL)) {
            var receiver = new java.util.concurrent.atomic.AtomicReference<Map<String, String>>();
            FieldGrade.send(row, channel, receiver::set);
            assertEquals(Map.of("publicTitle", "public"), receiver.get());
            assertThrows(
                    UnsupportedOperationException.class, () -> receiver.get().put("payload", "secret"));
        }
        assertEquals(6, row.size());
    }
}
