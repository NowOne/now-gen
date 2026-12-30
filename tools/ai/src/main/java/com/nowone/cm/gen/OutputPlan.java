package com.nowone.cm.gen;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 모든 경로와 내용을 먼저 검증한다. 미리보기와 쓰기가 같은 계획을 사용한다. */
public final class OutputPlan {
    private final Path root;
    private final Map<Path, String> files = new LinkedHashMap<>();
    private final Set<String> names = new HashSet<>();

    public OutputPlan(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    public void add(Path relative, String content) {
        Path path = root.resolve(relative).normalize();
        if (relative.isAbsolute()
                || !path.startsWith(root)
                || path.equals(root)
                || !relative.equals(relative.normalize())) throw new IllegalArgumentException("출력 경로 이탈 " + relative);
        if (content == null || content.isBlank()) throw new IllegalArgumentException("빈 생성 결과 " + relative);
        if (!names.add(path.toString().toLowerCase(Locale.ROOT)))
            throw new IllegalArgumentException("중복 출력 " + relative);
        files.put(path, content);
    }

    /** 미리보기와 생성 명세가 같은 상대 경로 목록을 사용한다. */
    public List<String> paths() {
        return files.keySet().stream()
                .map(file -> root.relativize(file).toString().replace('\\', '/'))
                .toList();
    }

    private void checkParent(Path file) throws IOException {
        for (Path dir = file.getParent(); dir != null; dir = dir.getParent()) {
            if (Files.isSymbolicLink(dir)
                    || Files.exists(dir, LinkOption.NOFOLLOW_LINKS)
                            && !Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS))
                throw new IOException("사용할 수 없는 출력 경로 " + dir);
            if (files.containsKey(dir)) throw new IOException("파일과 디렉터리 충돌 " + dir);
        }
    }

    public int execute(boolean preview) throws IOException {
        if (files.isEmpty()) throw new IllegalArgumentException("생성 대상이 없습니다.");
        int conflicts = 0;
        System.out.println("OUTPUT " + root);
        for (Path file : files.keySet()) {
            checkParent(file);
            boolean exists = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
            if (exists) conflicts++;
            System.out.println((exists ? "EXISTS " : "CREATE ") + root.relativize(file));
        }
        System.out.println("FILES " + files.size() + " CONFLICTS " + conflicts);
        if (preview) return files.size();
        if (conflicts != 0) throw new IOException("기존 파일과 충돌합니다. 기록하지 않았습니다.");
        for (Map.Entry<Path, String> item : files.entrySet()) {
            Path file = item.getKey();
            Files.createDirectories(file.getParent());
            checkParent(file);
            Files.writeString(file, item.getValue(), StandardOpenOption.CREATE_NEW);
        }
        return files.size();
    }
}
