package com.nowone.cm.service;

import java.util.Collection;
import java.util.Set;

/** 솔루션이 현재 수신자의 소속과 업무 권한을 판정하는 계약. */
@FunctionalInterface
public interface NoticeAudience {
    /** 해당 회사에서 이 이벤트의 수신 자격과 필요성이 여전히 유효한지 확인한다. 일시 장애는 예외로 구분한다. */
    boolean eligible(String company, String recipient, String eventId);

    /** 현재 회사에서 보고받을 상급자가 없거나 불명확하면 빈 값을 반환한다. */
    default java.util.Optional<String> supervisor(String company, String recipient, String eventId) {
        return java.util.Optional.empty();
    }

    /** 지정한 사용자·그룹·회사 범위를 사용자 ID로 변환한다. 발송 직전에는 별도로 자격을 재확인한다. */
    default Set<String> resolve(
            String company, Collection<String> users, Collection<String> groups, boolean includeCompany) {
        if (!groups.isEmpty() || includeCompany) throw new UnsupportedOperationException("그룹·회사 수신자를 지원하지 않습니다.");
        return Set.copyOf(users);
    }
}
