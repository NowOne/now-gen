/*
 * Copyright 2024 ⓒNowOne S&C Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-07-01 13:37:53
 */

package com.nowone.common.dto;

import com.nowone.share.cmm.dto.ShareCode;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Singular;
import lombok.ToString;

/**
 * Share 관련 객체들을 모두 가지고 있어 Cache 용로로 사용
 */
public class ShareModel {

    /**
     * 변경 불가능한 DTO
     */
    @Getter
    @ToString
    @Builder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO implements Serializable {
        private static final long serialVersionUID = 1L;

        @Singular("codeList")
        private Map<String, List<ShareCode.DTO>> codeListMap;

        public List<ShareCode.DTO> getCodeList(String name) {
            if (codeListMap == null) {
                return new ArrayList<>();
            }

            List<ShareCode.DTO> list = codeListMap.get(name);

            if (list == null) {
                return new ArrayList<>();
            }

            return new ArrayList<>(list);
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
    public static class Input implements Serializable {
        private static final long serialVersionUID = 1L;

        @Singular("code")
        private Map<String, List<ShareCode.DTO>> codeListMap;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder().codeListMap(codeListMap).build();
        }
    }
}
