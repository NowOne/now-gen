package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.dbml.DbmlColumn;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.util.CamelSnakeUtil;
import java.util.List;
import java.util.Map;

public abstract class AbstractSqlGenerator extends AbstractSourceGenerator {

    public static final String ID = "Sql";

    public AbstractSqlGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    protected String getSqlType(FieldInfo f) {
        return DbmlColumn.sqlType(f) + (f.isNullable() ? "" : " NOT NULL");
    }

    @Override
    public String generate() {

        List<FieldInfo> fieldList = getFieldList();

        StringBuilder createColumnSb = new StringBuilder();

        StringBuilder selectColumnSb = new StringBuilder();

        StringBuilder insertColumnSb = new StringBuilder();
        StringBuilder varInsertColumnSb = new StringBuilder();

        StringBuilder updateColumnSb = new StringBuilder();

        StringBuilder keyColumnsSb = new StringBuilder();
        StringBuilder keyWhereColumnSb = new StringBuilder();

        StringBuilder queryDslSelectColumnSb = new StringBuilder();

        String entityName = getEntityName();
        String varEntityName = CamelSnakeUtil.toLower(entityName);

        String qClassDeclare =
                "Q" + entityName + " " + varEntityName + " = Q" + entityName + "." + varEntityName + ";\n";
        for (FieldInfo f : fieldList) {

            createColumnSb.append(idt() + f.getColumnName() + " " + getSqlType(f) + ", \n");

            selectColumnSb.append(idt() + f.getColumnName() + ", \n");

            insertColumnSb.append(" " + f.getColumnName() + ", ");

            varInsertColumnSb.append(" :" + f.getFieldName() + ", ");

            if (f.isKey()) {

                keyColumnsSb.append(f.getColumnName() + ",");

                if (keyWhereColumnSb.length() > 0) {
                    keyWhereColumnSb.append(" AND ");
                }

                keyWhereColumnSb.append(f.getColumnName() + " = :" + f.getFieldName());
            } else {

                updateColumnSb.append(idt() + f.getColumnName() + " = :" + f.getFieldName() + ", \n");
            }

            queryDslSelectColumnSb.append(idt() + varEntityName + "." + f.getFieldName() + ", \n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("createColumn", createColumnSb.toString().trim());
        templateMap.put(
                "insertColumn", this.trimLastChar(insertColumnSb.toString().trim()));
        templateMap.put(
                "varInsertColumn",
                this.trimLastChar(varInsertColumnSb.toString().trim()));
        templateMap.put(
                "selectColumn", this.trimLastChar(selectColumnSb.toString().trim()));
        templateMap.put(
                "keyWhereColumn", this.trimLastChar(keyWhereColumnSb.toString().trim()));
        templateMap.put(
                "updateColumn", this.trimLastChar(updateColumnSb.toString().trim()));
        templateMap.put("qClassDeclare", qClassDeclare);
        templateMap.put(
                "queryDslSelectColumn",
                this.trimLastChar(queryDslSelectColumnSb.toString().trim()));
        templateMap.put("keyColumns", this.trimLastChar(keyColumnsSb.toString().trim()));

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectRootPath("persistence-jpa") + "/doc/sql";
    }

    public String getFileName() {
        return getTableName().toLowerCase() + "_sql.txt";
    }
}
