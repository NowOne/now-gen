import com.sun.source.tree.*;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import javax.tools.*;

/** JDK 구문 트리만 읽는다. 소스 생성, 애노테이션 처리, 외부 의존성 해석을 하지 않는다. */
class JavaIndex extends TreeScanner<Void, Void> {
    private final Map<String, Integer> bodies = new HashMap<>();
    private Trees trees;
    private CompilationUnitTree file;
    private int decisions;

    public static void main(String[] args) throws Exception {
        new JavaIndex().index(Path.of(args[0]));
    }

    private void index(Path list) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var manager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            var inputs = manager.getJavaFileObjectsFromStrings(java.nio.file.Files.readAllLines(list));
            var task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    java.util.List.of("-proc:none"), null, inputs);
            trees = Trees.instance(task);
            for (var unit : task.parse()) {
                file = unit;
                System.out.println(unit.getSourceFile().getName().replace('\\', '/'));
                scan(unit, null);
            }
        }
        for (var diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                throw new IllegalArgumentException(diagnostic.toString());
            }
        }
    }

    @Override
    public Void visitMethod(MethodTree method, Void unused) {
        var positions = trees.getSourcePositions();
        long from = file.getLineMap().getLineNumber(positions.getStartPosition(file, method));
        long to = file.getLineMap().getLineNumber(positions.getEndPosition(file, method) - 1);
        var body = method.getBody();
        int outer = decisions;
        decisions = 0;
        super.visitMethod(method, unused);
        int group = 0;
        if (body != null && body.getStatements().size() >= 2) {
            String text = body.toString();
            if (text.length() >= 100) group = bodies.computeIfAbsent(text, key -> bodies.size() + 1);
        }
        System.out.println("\t" + method.getName() + "\t" + from + "\t" + to + "\t" + decisions + "\t" + group);
        decisions = outer;
        return null;
    }

    @Override
    public Void scan(Tree tree, Void unused) {
        if (tree != null) {
            switch (tree.getKind()) {
                case IF, FOR_LOOP, ENHANCED_FOR_LOOP, DO_WHILE_LOOP, WHILE_LOOP, CASE,
                        CATCH, CONDITIONAL_EXPRESSION, CONDITIONAL_AND, CONDITIONAL_OR -> decisions++;
                default -> {}
            }
        }
        return super.scan(tree, unused);
    }
}
