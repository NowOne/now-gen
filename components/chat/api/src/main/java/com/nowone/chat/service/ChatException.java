package com.nowone.chat.service;

/** 요청 내용이나 다른 회사의 식별자를 오류에 노출하지 않는다. */
public final class ChatException extends RuntimeException {
    public enum Code {
        DENIED,
        INVALID,
        REQUEST_CONFLICT,
        ANSWER_CONFLICT,
        UNSUPPORTED_CARD
    }

    private final Code code;

    public ChatException(Code code) {
        super(code.name());
        this.code = code;
    }

    public Code code() {
        return code;
    }
}
