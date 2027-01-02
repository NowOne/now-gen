package quality;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.syntax.elements.GivenClassesConjunction;
import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** 도메인별 실제 컴파일 산출물에서 공개 계약과 영속성 구현의 경계를 검사한다. */
class DomainArchitectureTest {
    /** 선택된 각 도메인의 컴파일 결과가 존재하고 공개 계약이 JPA 구현에 의존하지 않는지 확인한다. */
    @TestFactory
    Stream<DynamicTest> publicContracts() {
        ArchConfiguration.get().setResolveMissingDependenciesFromClassPath(false);
        List<String> businessDomains =
                List.of(System.getProperty("quality.business").split(","));
        return Arrays.stream(System.getProperty("quality.domains").split(","))
                .map(domain -> DynamicTest.dynamicTest(domain, () -> {
                    List<Path> paths = Arrays.stream(System.getProperty("quality.classes." + domain)
                                    .split(Pattern.quote(File.pathSeparator)))
                            .filter(value -> !value.isBlank())
                            .map(Path::of)
                            .toList();
                    assertFalse(paths.isEmpty(), domain);
                    JavaClasses classes = new ClassFileImporter().importPaths(paths);
                    assertFalse(classes.isEmpty(), domain);
                    GivenClassesConjunction boundary = switch (domain) {
                        case "now-mvc-server" ->
                            noClasses().that().arePublic().and().resideInAnyPackage("..controller..", "..action..");
                        case "solutions" -> noClasses().that().haveSimpleNameEndingWith("Controller");
                        default ->
                            noClasses()
                                    .that()
                                    .areInterfaces()
                                    .and()
                                    .arePublic()
                                    .and()
                                    .resideInAnyPackage("..inter..", "..service..", "..http..", "..controller..");
                    };
                    // 연동 도메인에 속한 채팅 컨트롤러에도 실행 앱과 동일한 영속성 경계를 적용한다.
                    if (domain.equals("now-inter")) boundary = boundary.or().haveSimpleNameEndingWith("Controller");
                    boundary.should()
                            .dependOnClassesThat()
                            .resideInAnyPackage(
                                    "jakarta.persistence..", "org.springframework.data.jpa..", "..persistence.jpa..")
                            .check(classes);
                    if (businessDomains.contains(domain)) {
                        inspectOtherDomains(domain, businessDomains, classes);
                        inspectBusinessLogic(domain, paths);
                    }
                }));
    }

    // 다른 업무에 접근할 때는 그 업무의 DTO 및 연동 계약을 사용한다. 저장소와 내부 서비스는 해당 업무 소유다.
    private static void inspectOtherDomains(String domain, List<String> businessDomains, JavaClasses classes) {
        String[] forbidden = businessDomains.stream()
                .filter(other -> !other.equals(domain))
                .map(other -> "com.nowone." + other.substring("now-".length()) + ".")
                .flatMap(prefix -> Stream.of("service", "persistence", "graphql", "starter", "inter.impl")
                        .map(role -> prefix + role + ".."))
                .toArray(String[]::new);
        noClasses().should().dependOnClassesThat().resideInAnyPackage(forbidden).check(classes);
    }

    // 내장 JPA와 GraphQL 어댑터 없이도 업무 계약과 구현을 다른 솔루션에 조립할 수 있어야 한다.
    private static void inspectBusinessLogic(String domain, List<Path> paths) {
        for (String role : List.of("api", "application")) {
            String module = domain + "-" + role;
            List<Path> outputs = paths.stream()
                    .filter(path ->
                            path.toString().contains(File.separator + role + File.separator + "build" + File.separator))
                    .toList();
            assertFalse(outputs.isEmpty(), module);
            JavaClasses classes = new ClassFileImporter().importPaths(outputs);
            assertFalse(classes.isEmpty(), module);
            noClasses()
                    .should()
                    .dependOnClassesThat()
                    .resideInAnyPackage(
                            "jakarta.persistence..",
                            "org.springframework.data.jpa..",
                            "org.springframework.web..",
                            "..persistence.jpa..",
                            "..graphql..",
                            "..starter..")
                    .check(classes);
            if (domain.equals("now-chat")) {
                noClasses()
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage(
                                "jakarta.servlet..",
                                "jakarta.websocket..",
                                "org.hibernate..",
                                "org.springframework.session..",
                                "com.nowone.web..",
                                "com.nowone.solutions..")
                        .check(classes);
            }
            if (role.equals("api")) {
                noClasses()
                        .should()
                        .dependOnClassesThat()
                        .resideInAnyPackage("..service.impl..", "..inter.impl..")
                        .check(classes);
            }
        }
    }
}
