package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import java.util.List;
import java.util.Map;

public abstract class AbstractHtmlGridInfoGenerator extends AbstractSourceGenerator {

    public static final String ID = "HtmlGridInfo";

    public AbstractHtmlGridInfoGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    public String getRule(String name) {
        return getRule(name, true);
    }

    /**
     * 검증 규칙을 생성한다.
     * <p>
     * NOT NULL 컬럼만 필수 입력으로 지정한다. NULL 허용 컬럼까지 required 로 지정하면 화면에서 값이 없어도
     * 저장할 수 없는 문제가 발생한다.
     * </p>
     *
     * @param name 필드명
     * @param required 필수 입력 여부
     * @return 검증 규칙 문자열 (필수 대상이 아니면 빈 문자열)
     */
    public String getRule(String name, boolean required) {
        if (!required) {
            return "";
        }

        return idt(3) + name + ": { required: true },\n";
    }

    public String getMessage(String name) {
        return getMessage(name, true);
    }

    /**
     * 검증 메시지를 생성한다.
     *
     * @param name 필드명
     * @param required 필수 입력 여부
     * @return 검증 메시지 문자열 (필수 대상이 아니면 빈 문자열)
     */
    public String getMessage(String name, boolean required) {
        if (!required) {
            return "";
        }

        StringBuilder getsb = new StringBuilder();
        getsb.append(idt(3) + name + ": {\n");
        getsb.append(idt(4) + "required: innerJS.msg('validate.message.required')\n");
        getsb.append(idt(3) + "},\n");
        return getsb.toString();
    }

    public String getItemInfo(String name, String varEntityName, boolean isKey) {
        StringBuilder getsb = new StringBuilder();

        String key = "";
        if (isKey) {
            key = "key: true,";
        }

        String i18n = "i18n: 'domain." + varEntityName + "." + name + "'";

        getsb.append(
                idt(3) + "{ name: '" + name + "', title: '" + name + "', " + key + " header: true, " + i18n + ",\n");
        getsb.append(idt(3) + "    filter: innerInfo.createFilterInput(),\n");
        getsb.append(idt(3) + "    input: innerInfo.createInputText(),\n");
        getsb.append(idt(3) + "    view: innerInfo.createTextView()\n");
        getsb.append(idt(3) + "},\n");
        return getsb.toString();
    }

    public String getItemInfoOid(String name, String varEntityName, boolean isKey) {
        StringBuilder getsb = new StringBuilder();

        String key = "";
        if (isKey) {
            key = "key: true,";
        }

        String i18n = "i18n: 'domain." + varEntityName + "." + name + "'";

        getsb.append(
                idt(3) + "{ name: '" + name + "', title: '" + name + "', " + key + " header: false, " + i18n + ",\n");
        getsb.append(idt(3) + "    input: innerInfo.createHidden({ add: 'disable' })\n");
        getsb.append(idt(3) + "},\n");
        return getsb.toString();
    }

    public String getItemInfoUseYn(String name, String varEntityName) {
        StringBuilder getsb = new StringBuilder();

        String i18n = "i18n: 'domain." + varEntityName + "." + name + "'";

        getsb.append(idt(3) + "{ name: '" + name + "', title: '" + name
                + "', header: true, sort: false, className: \"text-center\", " + i18n + ",\n");
        getsb.append(idt(3) + "    filter: innerInfo.createYnSelect(true),\n");
        getsb.append(idt(3) + "    input : innerInfo.createSwitch('Y'),\n");
        getsb.append(idt(3) + "    view : innerInfo.createYnView(),\n");
        getsb.append(idt(3) + "    render: innerInfo.createYnDisplayRenderer()\n");
        getsb.append(idt(3) + "},\n");

        return getsb.toString();
    }

    public String getItemInfoItemStatusValues(String name, String varEntityName) {
        StringBuilder getsb = new StringBuilder();

        getsb.append("const itemStatusKeys = ['ENABLED', 'DISABLED', 'TRASHED', 'DELETED'];\n");
        getsb.append(idt() + "const itemStatusMsgPrefix = 'enums.itemStatus';\n\n    ");

        return getsb.toString();
    }

    public String getItemInfoItemStatus(String name, String varEntityName) {
        StringBuilder getsb = new StringBuilder();

        String i18n = "i18n: 'domain." + varEntityName + "." + name + "'";

        getsb.append(idt(3) + "{ name: '" + name + "', title: '" + name
                + "', header: true, sort: false, className: \"text-center\", " + i18n + ",\n");
        getsb.append(idt(3) + "    filter: innerInfo.createSelect(itemStatusKeys, itemStatusMsgPrefix, true),\n");
        getsb.append(idt(3) + "    input : innerInfo.createSelect(itemStatusKeys, itemStatusMsgPrefix, false),\n");
        getsb.append(idt(3) + "    view : innerInfo.createSelectTextView(itemStatusKeys, itemStatusMsgPrefix),\n");
        getsb.append(
                idt(3) + "    render: innerInfo.createSelectDisplayRenderer(itemStatusKeys, itemStatusMsgPrefix)\n");
        getsb.append(idt(3) + "},\n");

        return getsb.toString();
    }

    public String getItemInfoTime(String name, String varEntityName) {
        StringBuilder getsb = new StringBuilder();

        String i18n = "i18n: 'domain." + varEntityName + "." + name + "'";
        getsb.append(idt(3) + "{ name: '" + name + "', title: '" + name + "', header: false, valueType: 'long', " + i18n
                + ",\n");
        getsb.append(idt(3) + "    filter : innerInfo.createDataPicker(),\n");
        getsb.append(idt(3) + "    input : innerInfo.createDataPicker({defaultValue: 0}),\n");
        getsb.append(idt(3) + "    view : innerInfo.createTimeView(),\n");
        getsb.append(idt(3) + "    render : innerInfo.createTimeDisplayRenderer()\n");
        getsb.append(idt(3) + "},\n");

        return getsb.toString();
    }

    public String getAction() {
        StringBuilder getsb = new StringBuilder();
        getsb.append(idt(3) + "{ name: '_id', title: '액션', i18n: 'common.table.action', header: true, sort: false,\n");
        getsb.append(idt(3) + "    render: innerInfo.createActionRenderer()\n");
        getsb.append(idt(3) + "}");

        return getsb.toString();
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();
        String varEntityName = getVarEntityName();
        StringBuilder itemsInfoBuilder = new StringBuilder();
        StringBuilder itemRulesBuilder = new StringBuilder();
        StringBuilder itemRulesMsgBuilder = new StringBuilder();
        String itemStatusValues = "";

        for (FieldInfo f : fieldList) {

            String name = f.getFieldName();
            if (f.isKey() && "oid".equals(name)) {
                itemsInfoBuilder.append(getItemInfoOid(name, varEntityName, true));
                continue;
            }
            if (f.isKey()) {
                itemsInfoBuilder.append(getItemInfo(name, varEntityName, true));
            } else if (entityInfo.isTree() && "parentOid".equals(name)) {
                itemsInfoBuilder.append(
                        idt(3) + "{ name: 'parentOid', header: false, input: innerInfo.createHidden() },\n");
            } else if (name.endsWith("Yn")) {
                itemsInfoBuilder.append(getItemInfoUseYn(name, varEntityName));
            } else if ("itemStatus".equals(name)) {
                itemsInfoBuilder.append(getItemInfoItemStatus(name, varEntityName));
                itemStatusValues = getItemInfoItemStatusValues(name, varEntityName);
            } else if (name.toLowerCase(java.util.Locale.ROOT).endsWith("time")) {
                itemsInfoBuilder.append(getItemInfoTime(name, varEntityName));
            } else {
                itemsInfoBuilder.append(getItemInfo(name, varEntityName, false));
            }

            if (!f.isNullable()) {
                itemRulesBuilder.append(getRule(name));
                itemRulesMsgBuilder.append(getMessage(name));
            }
        }

        itemsInfoBuilder.append(getAction());

        Map<String, String> templateMap = getBaseTemplateMap();
        if (entityInfo.isTree()) {
            String title = fieldList.stream()
                    .map(FieldInfo::getFieldName)
                    .filter(name -> name.endsWith("Name") || name.equals("name") || name.equals("title"))
                    .findFirst()
                    .orElse(templateMap.get("idName"));
            templateMap.put(
                    "treeSettings",
                    "parentName: 'parentOid',\n        rootValue: '',\n        titleName: '" + title + "',\n        ");
        } else {
            templateMap.put("treeSettings", "");
        }

        templateMap.put("itemStatusValues", itemStatusValues);
        templateMap.put("itemsInfoList", itemsInfoBuilder.toString().trim());
        templateMap.put("itemRules", trimLastChar(itemRulesBuilder.toString().trim()));
        templateMap.put(
                "itemRulesMsg", trimLastChar(itemRulesMsgBuilder.toString().trim()));

        return processTemplate(templateMap);
    }

    @Override
    public String getSavePath() {
        return SourceInfo.JS_ROOT + "info/" + sourceInfo.getProjectHead();
    }

    @Override
    public String getFileName() {
        return sourceInfo.getProjectHead() + "." + sourceInfo.jsEntityName() + ".ui.info.js";
    }
}
