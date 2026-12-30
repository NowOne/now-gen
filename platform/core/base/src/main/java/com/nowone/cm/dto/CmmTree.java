package com.nowone.cm.dto;

import com.nowone.cm.util.StringCheck;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

public class CmmTree {

    public static String delim() {
        return "/";
    }

    public static boolean isRoot(String oid) {
        return StringCheck.isEmpty(oid);
    }

    @Getter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DTO extends CmmDTO.DTO {
        private static final long serialVersionUID = 1L;

        protected String parentOid;

        protected Long sortOrder;

        protected String fullPath;

        protected Integer nodeDepth;

        protected String useYn;

        public boolean isRoot() {
            return parentOid == null;
        }
    }

    @Getter
    @Setter
    @ToString
    @SuperBuilder(toBuilder = true)
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Input extends CmmDTO.Input {
        private static final long serialVersionUID = 1L;

        protected String parentOid;

        protected Long sortOrder;

        protected String fullPath;

        protected Integer nodeDepth;

        protected String useYn;

        public boolean isRoot() {
            return parentOid == null;
        }
    }
}
