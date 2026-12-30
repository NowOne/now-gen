package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import java.util.List;
import java.util.Map;

public abstract class AbstractHtmlJsMessageGenerator extends AbstractSourceGenerator {

    public static final String ID = "HtmlMessage";

    public AbstractHtmlJsMessageGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String generate() {
        List<FieldInfo> fieldList = getFieldList();

        StringBuilder localeBuilder = new StringBuilder();

        for (FieldInfo f : fieldList) {

            String name = f.getFieldName();

            localeBuilder.append(idt(3) + "\"" + name + "\": " + "\"" + name + "\",\n");
        }

        Map<String, String> templateMap = getBaseTemplateMap();

        templateMap.put("localeList", trimLastChar(localeBuilder.toString().trim()));
        return processTemplate(templateMap);
    }

    @Override
    public String getSavePath() {
        return SourceInfo.JS_ROOT + "locales";
    }

    @Override
    public String getFileName() {
        return sourceInfo.getProjectHead() + "_" + sourceInfo.jsEntityName() + "_en.js";
    }
}
