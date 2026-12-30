package com.nowone.am.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class AmArchitectureTest {
    private static final String AM = "com.nowone.am.";

    /** 서비스는 저장소 계약만 참조해야 하므로 같은 이름의 어댑터와 JPA 직접 접근을 거절한다. */
    @Test
    void serviceBoundary() {
        String service = AM + "service.impl.Example";
        assertThat(forbidden(service, AM + "persistence.ExampleRepository")).isFalse();
        assertThat(forbidden(service, AM + "persistence.jpa.Adapter")).isTrue();
        assertThat(forbidden(service, "org.springframework.data.jpa.repository.JpaRepository"))
                .isTrue();
        assertThat(forbidden(AM + "inter.PublicApi", service)).isTrue();
        assertThat(forbidden(service, "com.nowone.hr.inter.HrGroupInterService"))
                .isFalse();
        assertThat(forbidden(service, "com.nowone.hr.inter.impl.Internal")).isTrue();
        assertThat(forbidden(service, "com.nowone.hr.persistence.jpa.HrUserEntity"))
                .isTrue();
        assertThatThrownBy(() -> requireClasses(0)).isInstanceOf(IllegalStateException.class);
    }

    private static boolean forbidden(String from, String to) {
        if (to.startsWith("com.nowone.") && !to.startsWith(AM) && !to.startsWith("com.nowone.cm.")) {
            return !to.matches("com\\.nowone\\.\\w+\\.inter\\.[^.]+")
                    && !((from.equals(AM + "service.event.AmEntityHashEventListener"))
                            && (to.equals("com.nowone.share.cmm.dto.ShareHistory")
                                    || to.startsWith("com.nowone.share.cmm.dto.ShareHistory$")));
        }
        if (from.startsWith(AM + "service.") || from.startsWith(AM + "inter.")) {
            if (to.startsWith(AM + "persistence.jpa.")
                    || to.startsWith("org.springframework.data.jpa.")
                    || to.startsWith("jakarta.persistence.")) {
                return true;
            }
        }
        return from.matches("com\\.nowone\\.am\\.(inter|service|persistence)\\.[^.]+")
                && (to.startsWith(AM + "service.impl.")
                        || to.startsWith(AM + "inter.impl.")
                        || to.startsWith(AM + "persistence.jpa."));
    }

    private static void requireClasses(int count) {
        if (count == 0) {
            throw new IllegalStateException("AM 검사 클래스 없음");
        }
    }

    /** Gradle이 컴파일한 AM 본문만 읽고 위반 시 호출 위치와 대체 계약을 제시한다. */
    @Test
    void inspectCompiledModules() {
        List<Path> roots = Arrays.stream(System.getProperty("am.classes").split(File.pathSeparator))
                .map(Path::of)
                .filter(Files::isDirectory)
                .toList();
        JavaClasses classes = new ClassFileImporter().importPaths(roots);
        requireClasses(classes.size());
        Set<String> violations = new TreeSet<>();
        for (JavaClass source : classes) {
            for (Dependency edge : source.getDirectDependenciesFromSelf()) {
                if (forbidden(source.getName(), edge.getTargetClass().getName())) {
                    violations.add(edge.getDescription() + " → 저장소 계약 또는 도메인 inter 사용");
                }
            }
        }
        System.out.println("AM 검사 클래스 " + classes.size());
        assertThat(violations).as("신규 참조 위반").isEmpty();
    }

    /** 다른 업무의 JPA 구현은 서버에서 조립하고 AM은 해당 업무의 공개 계약만 사용한다. */
    @Test
    void inspectProjectEdges() {
        String[] edges = System.getProperty("am.projects").split(",");
        Set<String> violations = new TreeSet<>();
        for (String edge : edges) {
            if (invalidProjectEdge(edge)) {
                violations.add(edge + " → 공개 inter 의존으로 전환");
            }
        }
        assertThat(invalidProjectEdge("now-am-persistence-jpa -> :now-hr-persistence-jpa"))
                .isTrue();
        assertThat(invalidProjectEdge("now-am-application -> :now-hr-api")).isFalse();
        assertThat(violations).as("신규 프로젝트 위반").isEmpty();
    }

    private static boolean invalidProjectEdge(String edge) {
        String path = edge.split(" -> ")[1];
        return !path.startsWith(":now-am-") && !path.startsWith(":now-cm-") && !path.endsWith("-api");
    }
}
