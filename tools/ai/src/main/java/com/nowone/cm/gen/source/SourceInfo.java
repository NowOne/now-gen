package com.nowone.cm.gen.source;

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.gen.project.ComponentLayout;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** 렌더러에는 상대 경로와 클래스패스 템플릿만 제공한다. 파일 기록은 출력 계획이 담당한다. */
public record SourceInfo(String domain, EntityInfo entity, String pageRoute) {
    public static final String JS_ROOT = "ui/runtime/src/";

    public SourceInfo(String domain, EntityInfo entity) {
        this(
                domain,
                entity,
                entity.getEntityName().replaceAll("([a-z0-9])([A-Z])", "$1-$2").toLowerCase(Locale.ROOT));
    }

    public EntityInfo getEntityInfo() {
        return entity;
    }

    public String getPrefix() {
        return "now";
    }

    public String getBasePackage() {
        return "com.nowone";
    }

    public String getProjectHead() {
        return domain;
    }

    public String getProjectFolder() {
        return "components/" + ComponentLayout.name(domain);
    }

    public String getProjectName() {
        return getPrefix() + "-" + domain;
    }

    public String modulePath(String role) {
        // 선택 생성한 원격 어댑터는 기본 업무 모듈에 포함하지 않는다.
        String folder = role.contains("-rest") || role.contains("-rsocket")
                ? "adapters/integration/" + ComponentLayout.name(domain)
                : getProjectFolder();
        return folder + "/" + role;
    }

    public String getPackageName() {
        return getBasePackage() + "." + domain;
    }

    public String jsEntityName() {
        String name = entity.getEntityName().toLowerCase(Locale.ROOT);
        return name.startsWith(domain) ? name.substring(domain.length()) : name;
    }

    public String pagePath() {
        return domain + "/" + pageRoute() + ".a2ui.js";
    }

    public String getIndent(int count) {
        return "    ".repeat(Math.max(count, 1));
    }

    public String getIndent2(int count) {
        return "  ".repeat(Math.max(count, 1));
    }

    public String getSavePath() {
        return "";
    }

    public String getPath(String path) {
        return path;
    }

    public String getTemplate(String name) {
        try (InputStream input = SourceInfo.class.getResourceAsStream("/template/" + name)) {
            if (input == null) throw new IllegalArgumentException("템플릿을 찾을 수 없습니다. " + name);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("템플릿 읽기 실패 " + name, e);
        }
    }
}
