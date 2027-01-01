package com.nowone.common.inter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MfaInterServiceTest {
    /** 두 소비자가 같은 사용자의 다른 작업을 요청하면 테스트 제공자의 작업별 결과를 그대로 받는다. */
    @Test
    void independentCallers() {
        MfaInterService mfaInterService = request -> switch (request.action()) {
            case "login" -> MfaResult.SUCCESS;
            case "profile.edit" -> MfaResult.EXPIRED;
            default -> MfaResult.FAILED;
        };
        assertThat(mfaInterService.request(new MfaRequest("c1", "u1", "login"))).isEqualTo(MfaResult.SUCCESS);
        assertThat(mfaInterService.request(new MfaRequest("c1", "u1", "profile.edit")))
                .isEqualTo(MfaResult.EXPIRED);
        assertThat(mfaInterService.request(new MfaRequest("c1", "u1", "other"))).isEqualTo(MfaResult.FAILED);
    }

    /** 프로필 변경은 필수 인증이므로 제공자 미연결과 거절·만료 때 기존 값을 유지하고 성공할 때만 바꾼다. */
    @Test
    void businessActionRequiresSuccess() {
        Profile profile = new Profile();
        profile.edit(MfaInterService.UNAVAILABLE);
        profile.edit(request -> MfaResult.FAILED);
        profile.edit(request -> MfaResult.EXPIRED);
        assertThat(profile.changed).isFalse();
        profile.edit(request -> MfaResult.SUCCESS);
        assertThat(profile.changed).isTrue();
    }

    private static final class Profile {
        private boolean changed;

        void edit(MfaInterService mfaInterService) {
            if (mfaInterService.request(new MfaRequest("c1", "u1", "profile.edit")) == MfaResult.SUCCESS) {
                changed = true;
            }
        }
    }

    /** 등록된 제공자가 없으면 정상 요청도 사용 불가이며 회사나 사용자, 작업을 생략할 수 없다. */
    @Test
    void unavailableWithoutProvider() {
        assertThat(MfaInterService.UNAVAILABLE.request(new MfaRequest("c1", "u1", "login")))
                .isEqualTo(MfaResult.UNAVAILABLE);
        assertThatThrownBy(() -> new MfaRequest(null, "u1", "login")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MfaRequest("c1", " ", "login")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MfaRequest("c1", "u1", "")).isInstanceOf(IllegalArgumentException.class);
    }
}
