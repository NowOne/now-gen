package com.nowone.cm.gen.project;

import com.nowone.cm.gen.OutputPlan;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** 빈 출력 폴더에만 적용할 업무 코드와 모듈 등록 조각을 같은 계획으로 검증한다. */
public final class ProjectGenerateService {
    public void render(Path template, String domain, OutputPlan output) throws IOException {
        String component = ComponentLayout.name(domain);
        Path target = Path.of("components", component);
        for (String name : List.of(
                "api/build.gradle",
                "application/build.gradle",
                "persistence-jpa/build.gradle",
                "graphql/build.gradle",
                "starter/build.gradle",
                "README.md",
                ".gitattributes",
                ".gitignore",
                "modules.json")) {
            Path file = template.resolve(name);
            if (Files.isSymbolicLink(file) || Files.isSymbolicLink(file.getParent()))
                throw new IOException("템플릿 링크 " + file);
            String text =
                    Files.readString(file).replace("[projectName]", domain).replace("[component]", component);
            output.add(name.equals("modules.json") ? Path.of("gradle", name) : target.resolve(name), text);
        }
    }
}
