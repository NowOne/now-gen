package com.nowone.share.cmm.dto;

import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** 모듈의 공개 설정 정의와 적용 출처. 비밀 설정은 등록하지 않는다. */
public record ShareSetting(
        String key,
        String owner,
        String type,
        String defaultValue,
        String policy,
        String group,
        Integer min,
        Integer max,
        String source,
        String value) {
    private static final Pattern KEY = Pattern.compile("ssx(?:\\.[a-z][a-z0-9-]*){3}");
    private static final Pattern NUMBER = Pattern.compile("-?(0|[1-9][0-9]*)");

    public ShareSetting {
        if (key == null || key.length() > 50 || !KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("설정 키 형식 오류");
        }
        if (owner == null
                || owner.isBlank()
                || group == null
                || group.isBlank()
                || !Set.of("INTEGER", "STRING", "BOOLEAN").contains(type)
                || !Set.of("OVERRIDE", "FIXED", "MINIMUM", "MAXIMUM").contains(policy)
                || (("MINIMUM".equals(policy) || "MAXIMUM".equals(policy) || min != null || max != null)
                        && !"INTEGER".equals(type))
                || ("STARTUP".equals(owner) && !"FIXED".equals(policy))) {
            throw new IllegalArgumentException("설정 정의 오류 " + key);
        }
        validate(type, defaultValue, min, max);
        validate(type, value, min, max);
    }

    private static void validate(String type, String candidate, Integer min, Integer max) {
        if (candidate == null
                || candidate.length() > 4000
                || ("BOOLEAN".equals(type) && !"true".equals(candidate) && !"false".equals(candidate))) {
            throw new IllegalArgumentException("설정값 형식 오류");
        }
        if ("INTEGER".equals(type)) {
            if (!NUMBER.matcher(candidate).matches()) throw new IllegalArgumentException("설정값 정수 형식 오류");
            int number = Integer.parseInt(candidate);
            if ((min != null && number < min) || (max != null && number > max)) {
                throw new IllegalArgumentException("설정값 범위 오류");
            }
        }
    }

    /** 상위 정책을 완화하는 입력과 소유자 외의 저장을 거부한다. */
    public void validateCompanyValue(String candidate) {
        if (!"ShareConfig".equals(owner)) throw new IllegalArgumentException("설정 소유자 불일치 " + key);
        if (candidate == null || candidate.isBlank() || !allows(candidate)) {
            throw new IllegalArgumentException("설정 재정의 불가 " + key);
        }
    }

    private boolean allows(String next) {
        validate(type, next, min, max);
        return switch (policy) {
            case "MINIMUM" -> Integer.parseInt(next) >= Integer.parseInt(value);
            case "MAXIMUM" -> Integer.parseInt(next) <= Integer.parseInt(value);
            case "FIXED" -> false;
            default -> true;
        };
    }

    /** 각 계층에서 강화된 제한을 다음 계층에도 적용한다. */
    public ShareSetting resolve(Map<String, String> company, Map<String, String> client, Map<String, String> audience) {
        return override(company, "COMPANY").override(client, "CLIENT").override(audience, "AUDIENCE");
    }

    private ShareSetting override(Map<String, String> values, String scope) {
        String next = values.get(key);
        if (next == null || "FIXED".equals(policy) || !allows(next)) return this;
        return new ShareSetting(key, owner, type, defaultValue, policy, group, min, max, scope, next);
    }
}
