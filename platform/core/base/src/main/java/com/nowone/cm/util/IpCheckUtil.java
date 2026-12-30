package com.nowone.cm.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.Map;

public final class IpCheckUtil {

    private static final String ALLOW = "ALLOW";
    private static final String DENY = "DENY";

    private IpCheckUtil() {
        throw new AssertionError("No IpCheckUtil instances");
    }

    /**
     * IP 검사
     *
     * 정책:
     * - ipMap이 비어 있으면 모두 허용
     * - ALLOW가 하나라도 있으면 whitelist 모드
     * - ALLOW가 하나도 없으면 deny에 명시된 IP만 차단하고 나머지는 허용
     *
     * @param ip 검사할 IP
     * @param ipMap key=ip, value=ALLOW or DENY
     * @return 허용 여부
     */
    public static boolean checkIp(String ip, Map<String, String> ipMap) {
        return evaluate(ip, ipMap).isAllowed();
    }

    /**
     * IP 검사 실패 시 Exception 발생
     *
     * @param ip 검사할 IP
     * @param ipMap key=ip, value=ALLOW or DENY
     * @return 허용 시 true
     */
    public static boolean checkIpThrow(String ip, Map<String, String> ipMap) {
        IpCheckResult result = evaluate(ip, ipMap);
        if (result.isAllowed()) {
            return true;
        }
        throw toException(result);
    }

    private static CmException toException(IpCheckResult result) {
        if (result.reason == Reason.NULL_IP) {
            return CmException.builder()
                    .errorCode(CmErrorCode.NULL_ERROR)
                    .msgArgs(new String[] {"remote Ip"})
                    .build();
        }

        if (result.reason == Reason.DENIED_BY_RULE) {
            return CmException.builder().errorCode(CmErrorCode.CLIENT_IP_DENIED).build();
        }

        return CmException.builder()
                .errorCode(CmErrorCode.CLIENT_IP_NOT_ALLOWED)
                .build();
    }

    private static IpCheckResult evaluate(String ip, Map<String, String> ipMap) {
        if (ipMap == null || ipMap.isEmpty()) {
            return IpCheckResult.allow();
        }

        String targetIp = normalize(ip);
        if (targetIp == null) {
            return IpCheckResult.nullIp();
        }

        String rule = findRule(ipMap, targetIp);

        if (isAllow(rule)) {
            return IpCheckResult.allow();
        }
        if (isDeny(rule)) {
            return IpCheckResult.denied();
        }

        /*
         * allow rule 을 가진 다른 ip가 있으면 차단
         */
        if (hasAllowRule(ipMap)) {
            return IpCheckResult.notAllowed();
        }

        return IpCheckResult.allow();
    }

    private static String findRule(Map<String, String> ipMap, String targetIp) {
        String rule = ipMap.get(targetIp);
        if (rule != null) {
            return rule;
        }

        return ipMap.entrySet().stream()
                .filter(entry -> targetIp.equals(normalize(entry.getKey())))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private static boolean hasAllowRule(Map<String, String> ipMap) {
        return ipMap.values().stream().anyMatch(IpCheckUtil::isAllow);
    }

    private static boolean isAllow(String rule) {
        return ALLOW.equalsIgnoreCase(normalize(rule));
    }

    private static boolean isDeny(String rule) {
        return DENY.equalsIgnoreCase(normalize(rule));
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String result = value.trim();
        return result.isEmpty() ? null : result;
    }

    private enum Reason {
        ALLOWED,
        NULL_IP,
        DENIED_BY_RULE,
        NOT_ALLOWED
    }

    private static final class IpCheckResult {
        private final Reason reason;

        private IpCheckResult(Reason reason) {
            this.reason = reason;
        }

        private boolean isAllowed() {
            return reason == Reason.ALLOWED;
        }

        private static IpCheckResult allow() {
            return new IpCheckResult(Reason.ALLOWED);
        }

        private static IpCheckResult denied() {
            return new IpCheckResult(Reason.DENIED_BY_RULE);
        }

        private static IpCheckResult notAllowed() {
            return new IpCheckResult(Reason.NOT_ALLOWED);
        }

        private static IpCheckResult nullIp() {
            return new IpCheckResult(Reason.NULL_IP);
        }
    }
}
