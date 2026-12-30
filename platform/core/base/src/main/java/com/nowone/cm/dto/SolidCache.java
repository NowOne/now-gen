/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-02-15 07:56:21
 */

package com.nowone.cm.dto;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

public class SolidCache {

    /**
     * Entity ID
     */
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Id implements Serializable {
        private static final long serialVersionUID = 1L;

        private byte[] cacheId;
    }

    /**
     * 변경 불가능한 DTO
     */
    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private static final long serialVersionUID = 1L;

        // protected String oid; // uuid 문자열로 cacheId byte[]로 변경

        protected byte[] cacheId;

        protected Long keyHash;

        protected String cacheKey;

        protected String cacheGroup;

        protected String cacheValue;

        protected Long byteSize;

        protected Long expiresAt;

        // 추가
        protected byte[] valueBytes;

        protected Long ttlMillis;
    }

    /**
     * Graphql이나 Rsocket을 위한 변경 가능한 DTO
     * 내부에 toDTO 메소드를 가지고 있음
     */
    @Getter
    @Setter
    @ToString
    @SuperBuilder(toBuilder = true)
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;

        protected byte[] cacheId;

        protected Long keyHash;

        protected String cacheKey;

        protected String cacheGroup;

        protected String cacheValue;

        protected Long byteSize;

        protected Long expiresAt;

        protected byte[] valueBytes;

        protected Long ttlMillis;

        /**
         *  Input을 DTO로 변경
         * @return
         */
        public DTO toDTO() {
            return DTO.builder()
                    .oid(oid)
                    .cacheId(cacheId)
                    .keyHash(keyHash)
                    .cacheKey(cacheKey)
                    .cacheGroup(cacheGroup)
                    .cacheValue(cacheValue)
                    .byteSize(byteSize)
                    .expiresAt(expiresAt)
                    .valueBytes(valueBytes)
                    .ttlMillis(ttlMillis)
                    .insertUser(insertUser)
                    .insertTime(insertTime)
                    .updateUser(updateUser)
                    .updateTime(updateTime)
                    .deleteUser(deleteUser)
                    .deleteTime(deleteTime)
                    .build();
        }
    }
}
