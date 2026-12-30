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
 * 네트워크 상의 응답
 */
public class CmmResponse {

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

        private boolean success; // 성공 여부

        private String errorId; // 에러 있을 경우 errorCode 문자열

        private String errorMsg; // 에러 메세지

        private String msgId; // 다국어 메세지 코드

        private String[] msgArgs; // 에러 메세지 추가 정보

        @Singular
        private Map<String, String> params; // 추가 적인 정보

        public DTO(boolean valid, T dto) {
            this.success = valid;
            this.dto = dto;
        }

        public DTO(boolean valid, String errorId, String errorMsg) {
            this.success = valid;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
        }

        public DTO(boolean valid, String errorId, String errorMsg, String msgId, String[] msgArgs) {
            this.success = valid;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
            this.msgId = msgId;
            this.msgArgs = msgArgs;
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

        private boolean success; // 성공 여부

        private T dto;

        private String errorId;

        private String errorMsg;

        private String msgId; // 다국어 메세지 코드

        private String[] msgArgs; // 에러 메세지 추가 정보

        @Singular
        private Map<String, String> params;

        public Input(boolean valid, T dto) {
            this.success = valid;
            this.dto = dto;
        }

        public Input(boolean valid, String errorId, String errorMsg) {
            this.success = valid;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
        }

        public Input(boolean valid, String errorId, String errorMsg, String msgId, String[] msgArgs) {
            this.success = valid;
            this.errorId = errorId;
            this.errorMsg = errorMsg;
            this.msgId = msgId;
            this.msgArgs = msgArgs;
        }

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO<T> toDTO() {
            Map<String, String> safeParams = params == null ? Map.of() : params;
            return DTO.<T>builder()
                    .dto(dto)
                    .success(success)
                    .errorId(errorId)
                    .errorMsg(errorMsg)
                    .msgId(msgId)
                    .msgArgs(msgArgs)
                    .params(safeParams)
                    .build();
        }
    }
}
