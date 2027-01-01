package com.nowone.web.chat;

import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** 호스트에서 허용한 회사별 직원 목록이다. 계정이 있어도 명단에 없으면 접근할 수 없다. */
@ConfigurationProperties("now.chat")
public record EmployeeDirectory(Map<String, List<String>> companies) {
    List<String> companiesOf(String user) {
        return companies.keySet().stream()
                .filter(company -> companies.get(company).contains(user))
                .sorted()
                .toList();
    }
}
