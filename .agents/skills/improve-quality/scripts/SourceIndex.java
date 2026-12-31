import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/** 대상 프로젝트를 빌드하거나 애너테이션 프로세서를 실행하지 않고 소스의 구문만 읽는다. */
class SourceIndex extends TreeScanner<Void, Void> {
    private final CompilationUnitTree unit;
    private final SourcePositions positions;
    private final Set<String> imports = new TreeSet<>();
    private final Set<String> names = new TreeSet<>();
    private final Set<String> calls = new TreeSet<>();
    private final Set<String> annotations = new TreeSet<>();
    private final Set<String> methods = new TreeSet<>();

    SourceIndex(CompilationUnitTree unit, SourcePositions positions) {
        this.unit = unit;
        this.positions = positions;
    }

    @Override
    public Void visitImport(ImportTree node, Void unused) {
        imports.add(node.getQualifiedIdentifier().toString());
        return null;
    }

    @Override
    public Void visitIdentifier(IdentifierTree node, Void unused) {
        names.add(node.getName().toString());
        return null;
    }

    @Override
    public Void visitMemberSelect(MemberSelectTree node, Void unused) {
        if (node.getExpression().getKind() == Tree.Kind.MEMBER_SELECT) {
            String value = node.toString();
            if (value.matches("[\\p{L}$_][\\p{L}\\p{N}$_.]*")) {
                names.add(value);
            }
        }
        return super.visitMemberSelect(node, unused);
    }

    @Override
    public Void visitAnnotation(AnnotationTree node, Void unused) {
        String type = node.getAnnotationType().toString();
        annotations.add(type.substring(type.lastIndexOf('.') + 1));
        if (node.getArguments().toString().contains("source-generation")) {
            annotations.add("source-generation");
        }
        return super.visitAnnotation(node, unused);
    }

    @Override
    public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
        Tree select = node.getMethodSelect();
        if (select instanceof MemberSelectTree member) {
            calls.add(member.getIdentifier().toString());
        } else if (select instanceof IdentifierTree id) {
            calls.add(id.getName().toString());
        }
        return super.visitMethodInvocation(node, unused);
    }

    @Override
    public Void visitMemberReference(MemberReferenceTree node, Void unused) {
        calls.add(node.getName().toString());
        return super.visitMemberReference(node, unused);
    }

    @Override
    public Void visitMethod(MethodTree method, Void unused) {
        if (method.getBody() != null && !method.getModifiers().getFlags().contains(Modifier.PRIVATE)) {
            long start = positions.getStartPosition(unit, method);
            long line = unit.getLineMap().getLineNumber(start);
            Branches branches = new Branches();
            branches.scan(method.getBody(), null);
            methods.add(method.getName() + ":" + line + ":" + branches.count);
        }
        return super.visitMethod(method, unused);
    }

    /** 검토 순서를 정하는 단서로만 센다. JaCoCo의 바이트코드 분기 수와 다르다. */
    private static class Branches extends TreeScanner<Void, Void> {
        int count;

        @Override
        public Void scan(Tree node, Void unused) {
            if (node == null) {
                return null;
            }
            switch (node.getKind()) {
                case IF, CASE, CONDITIONAL_EXPRESSION, CONDITIONAL_AND, CONDITIONAL_OR,
                        FOR_LOOP, ENHANCED_FOR_LOOP, DO_WHILE_LOOP, WHILE_LOOP, CATCH, THROW -> count++;
                default -> {}
            }
            return super.scan(node, unused);
        }
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of("").toAbsolutePath().normalize();
        BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        List<Path> files = input.lines().map(Path::of).toList();
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8);
                PrintWriter out = new PrintWriter(System.out, false, StandardCharsets.UTF_8)) {
            JavacTask task = (JavacTask) compiler.getTask(null, manager, diagnostics, List.of("-proc:none"), null,
                    manager.getJavaFileObjectsFromPaths(files));
            SourcePositions positions = Trees.instance(task).getSourcePositions();
            for (CompilationUnitTree unit : task.parse()) {
                SourceIndex index = new SourceIndex(unit, positions);
                index.scan(unit, null);
                String path = root.relativize(Path.of(unit.getSourceFile().toUri())).toString().replace('\\', '/');
                out.println(String.join("\t", path, unit.getPackageName() == null ? "" : unit.getPackageName().toString(),
                        String.join(",", index.imports), String.join(",", index.names), String.join(",", index.calls),
                        String.join(",", index.annotations), String.join(",", index.methods)));
            }
        }
        for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                throw new IllegalArgumentException(diagnostic.getSource().getName() + ":" + diagnostic.getLineNumber()
                        + " " + diagnostic.getCode());
            }
        }
    }
}
