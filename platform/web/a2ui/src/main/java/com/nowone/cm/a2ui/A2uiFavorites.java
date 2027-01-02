package com.nowone.cm.a2ui;

import java.io.IOException;
import java.util.List;
import java.util.function.Predicate;

/** 개인별 화면 참조. 제목, 입력 내용, 외부 URL은 저장하지 않는다. */
public interface A2uiFavorites {
    record Owner(String company, String client, String user) {}

    record Entry(String page, boolean pinned) {}

    record State(List<Entry> favorites, List<String> recent, boolean recording) {}

    enum Action {
        LIST,
        ADD,
        REMOVE,
        UP,
        DOWN,
        PIN,
        UNPIN,
        VISIT,
        FORGET,
        START,
        STOP
    }

    /** 현재 화면 접근 권한을 확인하고 본인에게 허용된 목록만 반환한다. */
    State apply(Owner owner, Action action, String page, Predicate<String> allowed) throws IOException;
}
