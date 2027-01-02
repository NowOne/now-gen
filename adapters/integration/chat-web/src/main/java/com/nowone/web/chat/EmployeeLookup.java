package com.nowone.web.chat;

import java.util.List;

/** 호스트의 조직 공개 범위에 속하는 현직 직원만 돌려준다. */
public interface EmployeeLookup {
    record Person(String id, String number, String name, String department) {}

    record Result(List<Person> people, List<String> departments, boolean more) {}

    /** 회사와 조회자를 기준으로 검색한다. exactId가 있으면 개설 시점의 자격을 다시 확인한다. */
    List<Person> find(String company, String viewer, String query, String exactId);
}
