/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.gen.source.generator.mvc;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.abst.AbstractSourceGenerator;
import java.util.List;
import java.util.Map;

public class JPAEntityGenerator extends AbstractSourceGenerator {

    public static final String ID = "JPAEntity";

    public JPAEntityGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    /**
     * entityInfo type 에따라 template path가 달라진다.
     *
     */
    @Override
    protected String getTemplatePath() {

        return entityInfo.isNormal() ? templatePath : entityInfo.getType() + "_" + templatePath;
    }

    protected String getJPASize(FieldInfo f) {

        if (!"String".equals(f.getFieldType())) {
            return null;
        }

        if (f.isClob()) {
            return null;
        }

        if (f.isKey()) {
            return "@Size(min=1, max=" + f.getMaxLength() + ") \n";
        } else {
            return "@Size(min=" + f.getMinLength() + ", max=" + f.getMaxLength() + ")\n";
        }
    }

    protected String getNullable(FieldInfo f) {
        if (f.isKey()) {
            return "false";
        }

        return f.isNullable() ? "true" : "false";
    }

    protected String getJPAColumn(FieldInfo f) {

        if (!"String".equals(f.getFieldType()) && !"byte[]".equals(f.getFieldType())) {
            return idt() + "@Column(name=\"" + f.getColumnName() + "\", nullable=" + getNullable(f) + ")\n";
        }

        if (f.isClob()) {

            if ("byte[]".equals(f.getFieldType())) {
                return idt() + "@Lob\n" + idt() + "@Column(name=\"" + f.getColumnName() + "\", nullable="
                        + getNullable(f) + ")\n";
            } else {
                return idt() + "@Column(name=\"" + f.getColumnName() + "\", nullable=" + getNullable(f) + ") \n" + idt()
                        + "@JdbcTypeCode(SqlTypes.LONG32VARCHAR) \n";
            }
        }

        return idt() + "@Column(name=\"" + f.getColumnName() + "\"" + ", length=" + f.getMaxLength() + ", nullable="
                + getNullable(f) + ") \n";
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        StringBuilder sb = new StringBuilder();

        String idFields = "";
        String lombokIdFields = "";
        String compositeIdClass = ""; // 복합키일 경우 Entity에 설정
        String importJakartaIdClass = "";
        String importIdClass = "";
        if (sourceInfo.getEntityInfo().isCompositeKey()) {
            compositeIdClass = "@IdClass(" + getEntityName() + ".Id.class)";
            importJakartaIdClass = "import jakarta.persistence.IdClass;";
            importIdClass = "import " + getPackageName() + ".dto." + getEntityName() + ";";
        }

        boolean isClob = false;
        boolean isBlob = false;
        for (FieldInfo f : fieldList) {
            // AbstractTreeEntity가 식별자를 선언하므로 다음 일반 필드에 @Id를 붙이지 않는다.
            if (entityInfo.isTree() && "oid".equals(f.getFieldName())) {
                continue;
            }
            if (f.isKey()) {

                sb.append("    @Id\n");

                if (idFields.length() < 1) {
                    idFields = f.getFieldName();
                    lombokIdFields = "\"" + f.getFieldName() + "\"";
                } else {
                    idFields += "+ \",\" +" + f.getFieldName();
                    lombokIdFields += ", \"" + f.getFieldName() + "\"";
                }
            }

            if (f.isClob()) {
                if ("byte[]".equals(f.getFieldType())) {
                    isBlob = true;
                } else {
                    isClob = true;
                }
            }

            if (entityInfo.isTree()) {
                // tree 일 경우
                if ("parentOid".equals(f.getFieldName())
                        || "fullPath".equals(f.getFieldName())
                        || "sortOrder".equals(f.getFieldName())
                        || "nodeDepth".equals(f.getFieldName())
                        || "deleteUser".equals(f.getFieldName())) {
                    continue;
                }
            }

            //  AbstractEntity 상속받아 사
            if ("itemStatus".equals(f.getFieldName())
                    || "insertUser".equals(f.getFieldName())
                    || "insertTime".equals(f.getFieldName())
                    || "updateUser".equals(f.getFieldName())
                    || "updateTime".equals(f.getFieldName())
                    || "deleteUser".equals(f.getFieldName())
                    || "deleteTime".equals(f.getFieldName())) {
                continue;
            }

            // sb.append(idt()+"@Column(name=\""+f.getColumnName()+"\") \n");

            if (!f.isKey() && !f.isNullable()) {
                // key 아니고 not null 이면
                sb.append(idt() + "@NotNull \n");
            }

            String jpaSize = getJPASize(f);
            if (jpaSize != null) {
                sb.append(idt() + jpaSize);
            }
            sb.append(getJPAColumn(f));
            sb.append(idt() + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");
        }

        String importClob = "";
        if (isClob) {
            importClob = "import org.hibernate.annotations.JdbcTypeCode;\n";
            importClob += "import org.hibernate.type.SqlTypes;\n";
        }

        if (isBlob) {
            importClob += "import jakarta.persistence.Lob;\n";
        }
        Map<String, String> templateMap = this.getBaseTemplateMap();

        templateMap.put("importClob", importClob);
        templateMap.put("attrList", sb.toString().trim());
        templateMap.put("lombokIdFields", lombokIdFields);
        templateMap.put("compositeIdClass", compositeIdClass);
        templateMap.put("importJakartaIdClass", importJakartaIdClass);
        templateMap.put("importIdClass", importIdClass);

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectPath("persistence-jpa") + "/" + packageToPath() + "/persistence/jpa/entity";
    }

    public String getFileName() {
        return getEntityName() + "Entity.java";
    }
}
