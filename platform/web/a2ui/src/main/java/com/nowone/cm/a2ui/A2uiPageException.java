package com.nowone.cm.a2ui;

/** HTTP 계층과 독립적인 페이지 처리 오류. */
public final class A2uiPageException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Reason {
        INVALID,
        FORBIDDEN,
        NOT_FOUND,
        SLUG_EXISTS,
        SOURCE_CHANGED,
        REVISION_CONFLICT,
        CONFLICT
    }

    private final Reason reason;

    private final String path;

    public A2uiPageException(Reason reason) {
        this(reason, null);
    }

    public A2uiPageException(Reason reason, Throwable cause) {
        this(reason, cause, null);
    }

    private A2uiPageException(Reason reason, Throwable cause, String path) {
        super(reason.name(), cause);
        this.reason = reason;
        this.path = path;
    }

    /** 스키마에 등록된 키와 배열 위치만 전달하며 원본 값은 포함하지 않는다. */
    public static A2uiPageException invalid(String path) {
        return new A2uiPageException(Reason.INVALID, null, path);
    }

    public String path() {
        return path;
    }

    public Reason reason() {
        return reason;
    }
}
