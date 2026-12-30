package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.dbml.DbmlColumn;
import com.nowone.cm.gen.source.SourceInfo;
import java.util.List;
import java.util.Map;

public abstract class AbstractDbmlGenerator extends AbstractSourceGenerator {

    public static final String ID = "DBML";

    public AbstractDbmlGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    protected String getSqlType(FieldInfo f) {
        return DbmlColumn.sqlType(f) + (f.isKey() ? " [pk]" : f.isNullable() ? "" : " [not null]");
    }

    @Override
    public String generate() {

        List<FieldInfo> fieldList = getFieldList();

        StringBuilder createColumnSb = new StringBuilder();

        for (FieldInfo f : fieldList) {
            createColumnSb.append(idt() + f.getColumnName() + " " + getSqlType(f) + " \n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("createColumn", createColumnSb.toString().trim());

        String result = processTemplate(templateMap);

        return result;
    }

    public String getSavePath() {
        return getProjectRootPath("persistence-jpa") + "/doc/sql";
    }

    public String getFileName() {
        return getTableName().toLowerCase() + "_dbml.txt";
    }
}
