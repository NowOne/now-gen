package com.nowone.cm.gen.dbml;

import com.nowone.cm.data.info.FieldInfo;

/** Java 타입만으로 복원할 수 없는 원본 컬럼 타입을 파생 SQL과 DBML에 전달한다. */
public final class DbmlColumn extends FieldInfo {
    private final String sqlType;

    DbmlColumn(
            String name,
            String column,
            String javaType,
            boolean key,
            boolean required,
            Integer length,
            boolean lob,
            String type) {
        super(
                name,
                column,
                javaType,
                key,
                (required || key) && javaType.equals("String") ? 1 : 0,
                length,
                !required,
                lob);
        sqlType = length == null ? type : type + "(" + length + ")";
    }

    /** DBML의 고정 길이 BINARY와 가변 길이 VARBINARY는 Java 타입이 같아 원본 타입으로 구별한다. */
    public boolean isFixedBinary() {
        return sqlType.equals("BINARY") || sqlType.startsWith("BINARY(");
    }

    public static String sqlType(FieldInfo field) {
        if (field instanceof DbmlColumn column) return column.sqlType;
        throw new IllegalArgumentException("DBML 컬럼 타입이 없습니다. " + field.getColumnName());
    }
}
