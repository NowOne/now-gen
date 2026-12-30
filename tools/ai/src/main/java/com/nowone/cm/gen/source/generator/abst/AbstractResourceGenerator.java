package com.nowone.cm.gen.source.generator.abst;

import com.nowone.cm.gen.source.SourceInfo;
import java.util.Map;

/** 리소스 이름과 키를 사용하는 템플릿의 치환값을 구성한다. 파일 경로와 템플릿 선택은 개별 생성기에 둔다. */
abstract class AbstractResourceGenerator extends AbstractSourceGenerator {

    AbstractResourceGenerator(SourceInfo sourceInfo, String templatePath) {
        super(sourceInfo, templatePath);
    }

    @Override
    public String generate() {
        return processTemplate(resourceTemplate());
    }

    Map<String, String> resourceTemplate() {
        String head = getProjectHead();
        String name = getEntityName().substring(head.length());
        Map<String, String> template = getBaseTemplateMap();
        // 기존 템플릿의 치환 키 철자를 유지한다.
        template.put("resouceName", getResourceName(head, name, resourceNameArgument()));
        return template;
    }

    // 저장소는 변수명(hrUser), 서비스 계약은 클래스명(HrUser)으로 기본 빈 이름을 만든다.
    String resourceNameArgument() {
        return getVarEntityName();
    }

    Map<String, String> controllerTemplate() {
        Map<String, String> template = resourceTemplate();
        template.put("dtoGetterKey", getterKey("input", 2).trim());
        String key = template.get("keyCallParams");
        template.put("newId", entityInfo.isCompositeKey() ? "new " + getEntityName() + ".Id(" + key + ")" : key);
        return template;
    }

    public String getResourceName(String beanVar, String pureEntityName, String varEntityName) {
        return "${bean." + beanVar + "." + pureEntityName.toLowerCase() + ".repository:" + varEntityName
                + "JPAdapterRepository}";
    }
}
