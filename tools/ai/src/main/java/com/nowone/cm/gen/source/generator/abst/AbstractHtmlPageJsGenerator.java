package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.gen.source.SourceInfo;
import java.util.Map;

public abstract class AbstractHtmlPageJsGenerator extends AbstractSourceGenerator {

    public static final String ID = "HtmlPageJs";

    public AbstractHtmlPageJsGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    protected String getTemplatePath() {
        return entityInfo.isTree() ? "tree_" + templatePath : templatePath;
    }

    @Override
    public String generate() {
        Map<String, String> templateMap = getBaseTemplateMap();
        templateMap.put("route", sourceInfo.pageRoute());
        return processTemplate(templateMap);
    }

    @Override
    public String getSavePath() {
        return SourceInfo.JS_ROOT + "a2ui/pages/" + sourceInfo.getProjectHead();
    }

    @Override
    public String getFileName() {
        return sourceInfo.pageRoute() + ".a2ui.js";
    }
}
