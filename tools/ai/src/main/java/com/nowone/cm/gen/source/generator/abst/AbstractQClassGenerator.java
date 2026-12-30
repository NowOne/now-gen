package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.util.CamelSnakeUtil;
import java.util.List;
import java.util.Map;

public abstract class AbstractQClassGenerator extends AbstractSourceGenerator {

    public static final String ID = "QClass";

    public AbstractQClassGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        String entityName = entityInfo.getEntityName();
        String varEntityName = CamelSnakeUtil.toLower(entityName);

        StringBuilder sb = new StringBuilder();

        StringBuilder metaSb = new StringBuilder();

        for (FieldInfo f : fieldList) {

            if ("String".equalsIgnoreCase(f.getFieldType())) {
                sb.append(idt() + "public final StringPath " + f.getFieldName() + " = createString(\""
                        + f.getFieldName() + "\");\n\n");
            } else {
                sb.append(idt() + "public final NumberPath<" + f.getFieldType() + "> " + f.getFieldName()
                        + " = createNumber(\"" + f.getFieldName() + "\", " + f.getFieldType() + ".class);\n\n");
            }

            metaSb.append(idt(2) + "addMetadata(" + f.getFieldName() + ", ColumnMetadata.named(\"" + f.getColumnName()
                    + "\"));\n");
        }

        Map<String, String> templateMap = this.getBaseTemplateMap();

        templateMap.put("attrList", sb.toString().trim());
        templateMap.put("addMetaDataList", metaSb.toString().trim());

        templateMap.put("alias", varEntityName);

        String result = processTemplate(templateMap);

        return result;
    }

    public String getFileName() {
        return "Q" + getEntityName() + ".java";
    }
}
