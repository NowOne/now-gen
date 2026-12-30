package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import java.util.List;
import java.util.Map;

public abstract class AbstractDtoGenerator extends AbstractSourceGenerator {

    public static final String ID = "DTO";

    protected List<String> parentList = List.of(
            "oid",
            "compOid",
            "itemStatus",
            "insertUser",
            "insertTime",
            "updateUser",
            "updateTime",
            "deleteUser",
            "deleteTime",
            "loginOid");

    public AbstractDtoGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);

        if (entityInfo.isTree()) {
            parentList = List.of(
                    "oid",
                    "compOid",
                    "parentOid",
                    "fullPath",
                    "sortOrder",
                    "nodeDepth",
                    "deleteUser",
                    "itemStatus",
                    "insertUser",
                    "insertTime",
                    "updateUser",
                    "updateTime",
                    "deleteUser",
                    "deleteTime",
                    "loginOid");
        }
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

    public String getUseYnMethod() {
        StringBuilder getsb = new StringBuilder();
        getsb.append(idt(2) + "protected boolean isYn(String value) {\n");
        getsb.append(idt(3) + "if( value == null ) return false;\n\n");
        getsb.append(idt(3) + "return \"Y\".equalsIgnoreCase(value);\n");
        getsb.append(idt(2) + "}\n\n");

        getsb.append(idt(2) + "public boolean isUse() {\n");
        getsb.append(idt(3) + "return CmConst.ItemStatus.ENABLED.equals(itemStatus) ;\n");
        getsb.append(idt(2) + "}\n\n");

        return getsb.toString();
    }

    public String getIdMethod(String keyCallParams) {
        StringBuilder getsb = new StringBuilder();
        getsb.append("public Id getId() {\n");
        getsb.append(idt(3) + "return new Id(" + keyCallParams + ");\n");
        getsb.append(idt(2) + "}\n");

        return getsb.toString();
    }

    protected boolean isParent(String name) {

        return parentList.contains(name);
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        // builder용 속성
        StringBuilder bsb = new StringBuilder();

        // builder용 속성
        StringBuilder idAttr = new StringBuilder();

        // input to dto
        StringBuilder inputToDtoSb = new StringBuilder();

        boolean checkUseYn = false;

        for (FieldInfo f : fieldList) {

            // builder용 속성
            if (!isParent(f.getFieldName())) {
                // 부모에 없는 것만
                if ("long".equalsIgnoreCase(f.getFieldType())) {
                    bsb.append(idt(2) + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");
                } else {
                    bsb.append(idt(2) + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");
                }

                // input to dto
                inputToDtoSb.append(idt(4) + "." + f.getFieldName() + "(" + f.getFieldName() + ")\n");
            }

            if (f.isKey()) {

                idAttr.append(idt(2) + "private " + f.getFieldType() + " " + f.getFieldName() + ";\n\n");
            }

            // useYn 필드가 있는지 여부
            if ("useYn".equals(f.getFieldName())) {
                checkUseYn = true;
            }
        }

        for (String name : parentList) {
            inputToDtoSb.append(idt(4) + "." + name + "(" + name + ")\n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();
        templateMap.put("attrList", bsb.toString().trim());
        templateMap.put("inputToDtoSets", inputToDtoSb.toString().trim());
        templateMap.put("idAttrList", idAttr.toString().trim());

        String getId = "";
        if (entityInfo.isCompositeKey()) {
            getId = getIdMethod(templateMap.get("keyCallParams"));
        }

        templateMap.put("getId", getId);

        if (checkUseYn) {
            templateMap.put("useYnMethod", getUseYnMethod().trim());
        } else {
            templateMap.put("useYnMethod", "");
        }

        String result = processTemplate(templateMap);

        return result;
    }

    public String getFileName() {
        return getEntityName() + ".java";
    }
}
