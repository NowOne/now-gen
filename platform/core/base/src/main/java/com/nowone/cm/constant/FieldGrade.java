package com.nowone.cm.constant;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** 공통 필드 등급. 인가 여부는 업무 권한 판정기가 결정하고, 이 정책은 전달 가능한 원문을 제한한다. */
public enum FieldGrade {
    PUBLIC(Search.NORMAL),
    INTERNAL(Search.NORMAL),
    PERSONAL(Search.EXACT_HASH),
    SENSITIVE(Search.FORBIDDEN),
    SECRET(Search.FORBIDDEN);

    public enum Reader {
        ANONYMOUS,
        MEMBER,
        AUTHORIZED
    }

    public enum Search {
        NORMAL,
        EXACT_HASH,
        FORBIDDEN
    }

    public enum Channel {
        LOG,
        ERROR,
        HISTORY,
        EXTERNAL,
        AI
    }

    private final Search search;

    FieldGrade(Search search) {
        this.search = search;
    }

    /** 공개용으로 명시된 필드만 외부에 보낸다. 미등록 필드는 내부용이다. */
    public static FieldGrade of(String field) {
        String key = field.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
        if (key.endsWith("password")
                || key.endsWith("passwd")
                || key.endsWith("secret")
                || key.endsWith("token")
                || key.endsWith("passbytes")
                || key.endsWith("apikey")
                || key.endsWith("privatekey")) return SECRET;
        return switch (key) {
            case "publictitle" -> PUBLIC;
            case "useremail", "personalemail", "handphone", "homephone", "email", "phone" -> PERSONAL;
            case "payload", "responsebody", "errormessage", "configvalue" -> SENSITIVE;
            case "tokenhash",
                    "loginencvalue",
                    "useremailenc",
                    "handphoneenc",
                    "personalemailenc",
                    "homephoneenc",
                    "useremailhash",
                    "handphonehash",
                    "personalemailhash",
                    "homephonehash",
                    "authorization",
                    "credential",
                    "credentials",
                    "passwordhash",
                    "passhash",
                    "passwordsalt",
                    "passsalt" -> SECRET;
            default -> INTERNAL;
        };
    }

    public boolean protectedStorage() {
        return search != Search.NORMAL;
    }

    /** 저장 어댑터가 주입한 보호기를 사용하고 원문 그대로의 결과를 거부한다. */
    public String protect(String value, UnaryOperator<String> protector) {
        if (value == null || !protectedStorage()) return value;
        String protectedValue = protector.apply(value);
        if (protectedValue == null || protectedValue.equals(value)) {
            throw new IllegalStateException("보호된 저장값이 필요합니다");
        }
        return protectedValue;
    }

    public Search search() {
        return search;
    }

    /** 권한 없는 일반 구성원에게는 개인값의 존재 여부만 표시한다. */
    public String display(String value, Reader reader) {
        Objects.requireNonNull(reader);
        if (value == null || this == SECRET) return null;
        if (this == PUBLIC || reader == Reader.AUTHORIZED) return value;
        if (reader == Reader.ANONYMOUS) return null;
        return switch (this) {
            case INTERNAL -> value;
            case PERSONAL -> "***";
            default -> null;
        };
    }

    public boolean allows(Channel channel) {
        return this == PUBLIC || (this == INTERNAL && channel == Channel.HISTORY);
    }

    /** 로그, 오류 응답, 이력 및 외부 전달 전에 호출한다. null이면 해당 필드를 생략한다. */
    public String transfer(String value, Channel channel) {
        return allows(Objects.requireNonNull(channel)) ? value : null;
    }

    /** AI와 외부 수신자에게 공개 필드 사본만 넘긴다. 내부 이력 채널을 외부 전달에 재사용할 수 없다. */
    public static void send(Map<String, String> fields, Channel channel, Consumer<Map<String, String>> receiver) {
        if (channel != Channel.AI && channel != Channel.EXTERNAL) throw new IllegalArgumentException("외부 전달 대상 오류");
        Map<String, String> permitted = new LinkedHashMap<>();
        fields.forEach((field, value) -> {
            String safe = of(field).transfer(value, channel);
            if (safe != null) permitted.put(field, safe);
        });
        receiver.accept(Map.copyOf(permitted));
    }
}
