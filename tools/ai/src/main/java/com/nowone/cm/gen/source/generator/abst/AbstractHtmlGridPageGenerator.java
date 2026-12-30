package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.gen.source.SourceInfo;

public abstract class AbstractHtmlGridPageGenerator extends AbstractSourceGenerator {

    public static final String ID = "HtmlGridPage";

    public AbstractHtmlGridPageGenerator(SourceInfo sourceInfo, String templatePath) {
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
        return processTemplate(getBaseTemplateMap());
    }

    @Override
    public String getSavePath() {
        return SourceInfo.JS_ROOT + "a2ui/pages/" + sourceInfo.getProjectHead();
    }

    @Override
    public String getFileName() {
        return sourceInfo.pageRoute() + ".a2ui.expr";
    }
}
