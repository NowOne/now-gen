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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EntityInfo {

    public static final String NORMAL_TYPE = "normal";
    public static final String TREE_TYPE = "tree";

    private final String type; // "narmal", "tree" 에 따라 상속 받는 추상 클래스가 달라 진다.
    private final String tableName;
    private final String entityName;

    private final List<FieldInfo> fieldList;
    private final Map<String, FieldInfo> fieldMap;
    private final Map<String, FieldInfo> columnMap;

    private boolean compositeKey = false;

    public EntityInfo(String entityName, String tableName, List<FieldInfo> fieldList) {
        this(entityName, tableName, fieldList, NORMAL_TYPE);
    }

    public EntityInfo(String entityName, String tableName, List<FieldInfo> fieldList, String type) {

        this.type = type != null ? type : NORMAL_TYPE;

        this.tableName = tableName;
        this.entityName = entityName;
        this.fieldList = fieldList != null ? List.copyOf(fieldList) : null;

        this.fieldMap = new HashMap<>();
        this.columnMap = new HashMap<>();

        if (this.fieldList != null && !this.fieldList.isEmpty()) {

            int keyCount = 0;

            for (FieldInfo fieldInfo : this.fieldList) {
                if (fieldInfo.isKey()) {
                    keyCount++;
                }

                if (fieldInfo.getFieldName() != null) {
                    this.fieldMap.put(fieldInfo.getFieldName(), fieldInfo);
                }

                if (fieldInfo.getColumnName() != null) {
                    this.columnMap.put(fieldInfo.getColumnName().toLowerCase(), fieldInfo);
                }
            }

            if (keyCount > 1) {
                this.compositeKey = true;
            }
        }
    }

    public String getType() {
        return type;
    }

    public boolean isNormal() {
        return NORMAL_TYPE.equals(type);
    }

    public boolean isTree() {
        return TREE_TYPE.equals(type);
    }

    public String getTableName() {
        return tableName;
    }

    public String getEntityName() {
        return entityName;
    }

    /**
     * 생성 시점의 필드 순서를 유지하는 읽기 전용 목록을 반환한다.
     *
     * <p>입력 목록의 이후 구조 변경은 반영하지 않으며, FieldInfo 객체 자체는 복제하지 않는다.
     *
     * @return 구조 변경이 불가능한 필드 목록. 생성자에 null을 전달한 경우 null
     */
    public List<FieldInfo> getFieldList() {
        return fieldList;
    }

    public FieldInfo getFieldInfo(String name) {
        if (name == null) {
            return null;
        }

        FieldInfo field = fieldMap.get(name);
        return field != null ? field : columnMap.get(name.toLowerCase());
    }

    public String getFieldType(String name) {
        FieldInfo info = getFieldInfo(name);
        return info != null ? info.getFieldType() : null;
    }

    public boolean isCompositeKey() {
        return compositeKey;
    }
}
