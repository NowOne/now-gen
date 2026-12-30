/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.data.info;

import com.nowone.cm.util.CamelSnakeUtil;

public class FieldInfo {

    private final String fieldName;

    private final String columnName;

    private final String fieldType;

    private final boolean key;

    private final Integer minLength;

    private final Integer maxLength;

    private final boolean clob;

    private final boolean nullable;

    public FieldInfo(String fieldName, String fieldType) {
        this(fieldName, CamelSnakeUtil.toSnake(fieldName), fieldType);
    }

    public FieldInfo(String fieldName, String fieldType, boolean key) {
        this(fieldName, CamelSnakeUtil.toSnake(fieldName), fieldType, key);
    }

    public FieldInfo(String fieldName, String columnName, String fieldType) {
        this(fieldName, columnName, fieldType, false);
    }

    public FieldInfo(String fieldName, String columnName, String fieldType, boolean key) {
        this(fieldName, columnName, fieldType, key, null, null, true, false);
    }

    public FieldInfo(
            String fieldName,
            String columnName,
            String fieldType,
            boolean key,
            Integer minLength,
            Integer maxLength,
            boolean nullable,
            boolean clob) {
        this.fieldName = fieldName;
        this.columnName = columnName;
        this.key = key;
        this.nullable = key ? false : nullable;
        this.clob = key ? false : clob;

        if (minLength != null) {
            this.minLength = minLength;
        } else {
            this.minLength = 0;
        }

        if (maxLength != null) {
            this.maxLength = maxLength;
        } else {
            this.maxLength = 250;
        }

        if ("int".equalsIgnoreCase(fieldType) || "integer".equalsIgnoreCase(fieldType)) {
            this.fieldType = "Integer";
        } else if ("long".equalsIgnoreCase(fieldType)) {
            this.fieldType = "Long";
        } else if ("float".equalsIgnoreCase(fieldType)) {
            this.fieldType = "Float";
        } else if ("double".equalsIgnoreCase(fieldType)) {
            this.fieldType = "Double";
        } else if ("boolean".equalsIgnoreCase(fieldType)) {
            this.fieldType = "Boolean";
        } else {
            this.fieldType = fieldType;
        }
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getColumnName() {
        return columnName;
    }

    public String getFieldType() {
        return fieldType;
    }

    public boolean isKey() {
        return key;
    }

    public Integer getMinLength() {
        return minLength;
    }

    public Integer getMaxLength() {
        return maxLength;
    }

    public boolean isNullable() {
        return nullable;
    }

    public boolean isClob() {
        return clob;
    }
}
