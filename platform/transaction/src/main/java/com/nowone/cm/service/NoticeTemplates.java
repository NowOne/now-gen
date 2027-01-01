package com.nowone.cm.service;

import com.nowone.cm.service.NoticeCenter.Level;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 모듈과 솔루션이 등록한 양식을 회사별로 관리한다. 직접 메시지는 NoticeCenter를 사용한다. */
public interface NoticeTemplates {
    record Key(String event, String language, String channel) {
        public Key {
            if (!event.matches("[A-Za-z0-9_.-]{1,40}")
                    || !language.matches("[a-zA-Z0-9-]{1,16}")
                    || !channel.matches("[a-zA-Z0-9_-]{1,16}")) throw new IllegalArgumentException("알림 양식 식별자를 확인하세요.");
        }
    }

    record Text(String title, String body) {
        private static final Pattern VARIABLE = Pattern.compile("[{]([a-zA-Z][a-zA-Z0-9_]{0,39})[}]");

        public Text {
            if (title.isBlank() || title.length() > 250 || body.length() > 2000)
                throw new IllegalArgumentException("양식 길이를 확인하세요.");
        }

        public Set<String> variables() {
            Set<String> names = new HashSet<>();
            for (String field : new String[] {title, body}) {
                String rest = VARIABLE.matcher(field).replaceAll(m -> {
                    names.add(m.group(1));
                    return "";
                });
                if (rest.contains("{") || rest.contains("}")) throw new IllegalArgumentException("잘못된 변수 표기입니다.");
            }
            return names;
        }

        public NoticeCenter.Message render(String company, String id, Level level, Map<String, String> values) {
            Map<String, String> params = Map.copyOf(values);
            if (!variables().equals(params.keySet()) || params.values().stream().anyMatch(v -> v.length() > 2000))
                throw new IllegalArgumentException("양식 변수를 확인하세요.");
            return new NoticeCenter.Message(company, id, level, replace(title, params), replace(body, params), 0);
        }

        private static String replace(String field, Map<String, String> values) {
            return VARIABLE.matcher(field).replaceAll(m -> Matcher.quoteReplacement(values.get(m.group(1))));
        }
    }

    record Defaults(Key key, Text text, boolean solution) {
        public Defaults {
            Objects.requireNonNull(key);
            text.variables();
        }
    }

    enum Action {
        MANAGE,
        TEST,
        SEND
    }

    interface Access {
        /** 로그인한 주체가 해당 회사의 작업을 수행할 수 있는지 서버에서 판정한다. */
        boolean allowed(String company, Action action);
    }

    /** 등록된 변수 집합을 유지하는 회사별 새 버전 번호를 돌려준다. */
    int save(String company, Key key, Text text);
    /** 회사 이력의 지정 버전을 복사한다. 0은 솔루션 또는 모듈 기본 양식이다. */
    int restore(String company, Key key, int version);
    /** 시험 요청마다 별도 이벤트로 수신자 한 명에게만 전달한다. */
    void test(String company, Key key, Map<String, String> values, String recipient);
    /** 발송 시점에 선택한 본문을 기존 알림함의 수신자별 요청으로 적재한다. */
    void send(
            String company, Key key, Map<String, String> values, String id, Level level, Collection<String> recipients);
}
