package com.nowone.cm.dto;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Singular;
import lombok.ToString;

public class Notice {

    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO {
        private String sender;

        private String title;
        private String message;

        private String templateName;

        @Singular("data")
        private Map<String, Object> modelMap;

        @Singular("receiver")
        private List<String> receiverList;
    }
}
