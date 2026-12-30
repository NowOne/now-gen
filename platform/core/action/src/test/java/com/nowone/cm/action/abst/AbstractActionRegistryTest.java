package com.nowone.cm.action.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.nowone.cm.action.CmAction;
import com.nowone.cm.action.support.CmExceptionAssert;
import com.nowone.cm.exception.CmException;
import org.junit.jupiter.api.Test;

class AbstractActionRegistryTest {

    private final AbstractActionRegistry<String, String> registry = new AbstractActionRegistry<String, String>() {};

    @Test
    void register_then_getAction_returns_same_instance() {
        // 조회 결과는 등록된 액션과 동등한 객체가 아니라 바로 그 인스턴스여야 한다.
        CmAction<String, String> action = (String param) -> param;
        registry.register("greet", action);

        assertSame(action, registry.getAction("greet"));
    }

    @Test
    void getAction_unregistered_throws_not_found() {
        // 미등록 이름 조회는 실패하고, 첫 메시지 인자에 조회한 이름을 남긴다.
        CmException exception = CmExceptionAssert.assertErrorId("NOT_FOUND", () -> registry.getAction("missing"));

        assertEquals("missing", exception.getMsgArgs()[0]);
    }

    @Test
    void getAction_emptyName_throws_null_error() {
        // 빈 문자열은 미등록 이름이 아니라 유효하지 않은 조회 입력이다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.getAction(""));
    }

    @Test
    void getAction_blankName_throws_null_error() {
        // 공백만 있는 이름도 레지스트리에서 입력 오류로 거부한다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.getAction("   "));
    }

    @Test
    void getAction_nullName_throws_null_error() {
        // 실행기를 거치지 않는 직접 조회에서도 null 이름은 입력 오류다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.getAction(null));
    }

    @Test
    void register_nullName_throws_null_error() {
        CmAction<String, String> keptAction = (String param) -> "keep";
        CmAction<String, String> otherAction = (String param) -> "other";
        registry.register("keep", keptAction);

        // null 이름을 거부한 뒤에도 기존 등록의 인스턴스가 유지되어야 한다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.register(null, otherAction));
        assertSame(keptAction, registry.getAction("keep"));
    }

    @Test
    void register_blankName_throws_null_error() {
        CmAction<String, String> keptAction = (String param) -> "keep";
        CmAction<String, String> otherAction = (String param) -> "other";
        registry.register("keep", keptAction);

        // 공백 이름으로 새 액션을 등록하려 해도 기존 등록에 영향이 없어야 한다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.register("   ", otherAction));
        assertSame(keptAction, registry.getAction("keep"));
    }

    @Test
    void register_nullAction_throws_null_error() {
        CmAction<String, String> keptAction = (String param) -> "keep";
        registry.register("keep", keptAction);

        // 이미 등록된 이름이어도 null 액션을 먼저 입력 오류로 거부하고 기존 인스턴스를 보존한다.
        CmExceptionAssert.assertErrorId("NULL_ERROR", () -> registry.register("keep", null));
        assertSame(keptAction, registry.getAction("keep"));
    }

    @Test
    void register_duplicateName_throws_alreadyNameExistAndKeepsFirst() {
        CmAction<String, String> firstAction = (String param) -> "first";
        CmAction<String, String> secondAction = (String param) -> "second";
        registry.register("keep", firstAction);

        // 중복 등록은 이름을 포함한 오류로 거부되고, 최초 등록 인스턴스가 유지되어야 한다.
        CmException exception =
                CmExceptionAssert.assertErrorId("ALREADY_NAME_EXIST", () -> registry.register("keep", secondAction));

        assertEquals("keep", exception.getMsgArgs()[0]);
        assertSame(firstAction, registry.getAction("keep"));
    }
}
