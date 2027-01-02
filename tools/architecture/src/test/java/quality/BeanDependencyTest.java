package quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tngtech.archunit.ArchConfiguration;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMember;
import com.tngtech.archunit.core.domain.JavaType;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import java.io.File;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Spring이 조립하는 프로젝트 빈의 교체 경계를 검사한다. */
class BeanDependencyTest {
    private static final List<String> COMPONENTS = List.of(
            "org.springframework.stereotype.Component",
            "org.springframework.stereotype.Service",
            "org.springframework.stereotype.Repository",
            "org.springframework.stereotype.Controller",
            "org.springframework.web.bind.annotation.RestController",
            "org.springframework.context.annotation.Configuration");

    /** 같은 선택 범위에 있는 빈의 구체 타입을 직접 주입하면 호출자와 의존 타입을 함께 알린다. */
    @Test
    void componentInjectionUsesContracts() {
        List<Path> paths = Arrays.stream(System.getProperty("quality.domains").split(","))
                .flatMap(domain -> Arrays.stream(
                        System.getProperty("quality.classes." + domain).split(Pattern.quote(File.pathSeparator))))
                .filter(value -> !value.isBlank())
                .distinct()
                .map(Path::of)
                .toList();
        JavaClasses classes = ArchConfiguration.withThreadLocalScope(configuration -> {
            // 반환 타입의 선언을 읽되, 검사할 호출자는 선택한 도메인으로 한정한다.
            configuration.setResolveMissingDependenciesFromClassPath(true);
            return new ClassFileImporter().importPaths(paths);
        });
        assertTrue(!classes.isEmpty());
        Set<JavaClass> implementations = new java.util.HashSet<>();
        for (JavaClass bean : classes) {
            if (component(bean)) implementations.add(bean);
            bean.getMethods().stream()
                    .filter(m -> m.isAnnotatedWith("org.springframework.context.annotation.Bean"))
                    .map(m -> m.getRawReturnType())
                    .filter(t -> t.getName().startsWith("com.nowone."))
                    .forEach(implementations::add);
        }
        Set<String> violations = new TreeSet<>();
        for (JavaClass bean : classes) {
            if (!implementations.contains(bean)) {
                continue;
            }
            bean.getConstructors().stream()
                    .filter(c -> bean.getConstructors().size() == 1 || injected(c))
                    .forEach(c -> c.getParameterTypes().forEach(t -> check(bean, t, implementations, violations)));
            bean.getMethods().stream()
                    .filter(BeanDependencyTest::injected)
                    .forEach(m -> m.getParameterTypes().forEach(t -> check(bean, t, implementations, violations)));
            bean.getFields().stream()
                    .filter(BeanDependencyTest::injected)
                    .forEach(f -> check(bean, f.getType(), implementations, violations));
        }
        assertTrue(violations.isEmpty(), violations::toString);
    }

    private interface Contract {}

    private static class Implementation implements Contract {}

    private static class Consumer {
        Consumer(List<Contract> contracts, List<Implementation> implementations) {}
    }

    /** 같은 빈을 제네릭으로 주입할 때 인터페이스는 허용하고 구현 클래스를 직접 선택한 인수만 거절한다. */
    @Test
    void distinguishesContractsFromConcreteTypeArguments() {
        JavaClasses classes =
                new ClassFileImporter().importClasses(Consumer.class, Contract.class, Implementation.class);
        JavaClass caller = classes.get(Consumer.class);
        Set<JavaClass> beans = Set.of(classes.get(Contract.class), classes.get(Implementation.class));
        Set<String> violations = new TreeSet<>();
        caller.getConstructors()
                .iterator()
                .next()
                .getParameterTypes()
                .forEach(type -> check(caller, type, beans, violations));
        org.junit.jupiter.api.Assertions.assertEquals(
                Set.of(Consumer.class.getName() + " -> " + Implementation.class.getName()), violations);
    }

    private static boolean injected(JavaMember member) {
        return member.isAnnotatedWith("org.springframework.context.annotation.Bean")
                || member.isAnnotatedWith("org.springframework.beans.factory.annotation.Autowired")
                || member.isAnnotatedWith("jakarta.inject.Inject")
                || member.isAnnotatedWith("jakarta.annotation.Resource");
    }

    private static boolean component(JavaClass type) {
        return COMPONENTS.stream().anyMatch(type::isAnnotatedWith);
    }

    private static void check(
            JavaClass caller, JavaType declared, Set<JavaClass> implementations, Set<String> violations) {
        for (JavaClass type : declared.getAllInvolvedRawTypes()) {
            if (!type.isInterface()
                    && (implementations.contains(type) || type.getPackageName().equals("com.nowone.cm.cache.impl"))) {
                violations.add(caller.getName() + " -> " + type.getName());
            }
        }
    }
}
