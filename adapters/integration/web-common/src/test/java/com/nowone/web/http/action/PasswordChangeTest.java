package com.nowone.web.http.action;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.common.inter.PasswordInterService;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PasswordChangeTest {
    private final PasswordInterService passwordInterService = mock(PasswordInterService.class);
    private final CmUserInfo user = CmUserInfo.builder().oid("user").build();
    private final Map<String, byte[]> fields = Map.of(
            CmParam.USER_PW_ENC,
            "이전".getBytes(StandardCharsets.UTF_8),
            CmParam.USER_NEW_PW_ENC,
            "다음".getBytes(StandardCharsets.UTF_8),
            "extra",
            new byte[] {1, 2});
    private final char[][] received = new char[2][];

    /** 한글 입력은 UTF-8로 넘기고 성공 직후 서비스에 전달한 문자와 추가 필드의 바이트까지 지운다. */
    @Test
    void clearsAfterSuccess() {
        capturePasswords(false);
        PasswordChange.apply(passwordInterService, user, fields);
        assertCleared();
    }

    /** 변경 정책 거절을 호출자에게 전달할 때도 평문 버퍼를 남기지 않는다. */
    @Test
    void clearsAfterFailure() {
        capturePasswords(true);
        assertThrows(IllegalArgumentException.class, () -> PasswordChange.apply(passwordInterService, user, fields));
        assertCleared();
    }

    /** 키가 없으면 복호화를 건너뛰고 키가 있으면 두 암호문만 전달한다. */
    @Test
    void selectsPasswordFieldsOnly() {
        assertThat(PasswordChange.decrypt(name -> null, (values, key) -> {
                    throw new AssertionError("키 없이 복호화하면 안 됩니다.");
                }))
                .isEmpty();
        Map<String, String> params = Map.of(
                CmParam.ENC_SYM_KEY,
                "key",
                CmParam.USER_PW_ENC,
                "before",
                CmParam.USER_NEW_PW_ENC,
                "after",
                "other",
                "ignored");
        assertThat(PasswordChange.decrypt(params::get, (values, key) -> {
                    assertThat(key).isEqualTo("key");
                    assertThat(values)
                            .isEqualTo(Map.of(CmParam.USER_PW_ENC, "before", CmParam.USER_NEW_PW_ENC, "after"));
                    return fields;
                }))
                .isSameAs(fields);
    }

    private void capturePasswords(boolean fail) {
        doAnswer(call -> {
                    received[0] = call.getArgument(1);
                    received[1] = call.getArgument(2);
                    assertThat(received[0]).containsExactly('이', '전');
                    assertThat(received[1]).containsExactly('다', '음');
                    if (fail) throw new IllegalArgumentException("policy");
                    return null;
                })
                .when(passwordInterService)
                .changePassword(eq("user"), any(), any());
    }

    private void assertCleared() {
        assertThat(received[0]).containsExactly('\0', '\0');
        assertThat(received[1]).containsExactly('\0', '\0');
        fields.values().forEach(bytes -> assertThat(bytes).containsOnly((byte) 0));
    }
}
