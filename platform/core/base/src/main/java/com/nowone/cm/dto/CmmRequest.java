package com.nowone.cm.dto;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Singular;
import lombok.ToString;

/**
 * 네트워크 상의 요청
 */
public class CmmRequest {

    /**
     * 변경 불가능한 DTO
     */
    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO<T> {
        private T dto; // 내용을 전달하는 DTO

        @Singular
        private Map<String, Object> params; // 추가 적인 정보

        public DTO(T dto) {
            this.dto = dto;
        }
    }

    /**
     * Graphql이나 Rsocket을 위한 변경 가능한 DTO
     * 내부에 toDTO 메소드를 가지고 있음
     */
    @Getter
    @Setter
    @ToString
    @Builder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input<T> {

        private T dto;

        @Singular
        private Map<String, Object> params;

        public Input(T dto) {
            this.dto = dto;
        }

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO<T> toDTO() {
            Map<String, Object> safeParams = params == null ? Map.of() : params;
            return DTO.<T>builder().dto(dto).params(safeParams).build();
        }
    }
}
