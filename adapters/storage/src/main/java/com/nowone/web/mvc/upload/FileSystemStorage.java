package com.nowone.web.mvc.upload;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Optional;

/** 로컬 디스크와 마운트한 공유 폴더에서 같은 상대 키로 파일을 관리한다. */
public final class FileSystemStorage {
    private final Path root;

    public FileSystemStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    /** 등록 직전에 실제 저장 파일과 크기를 확인해 다른 서버에서도 사용할 상대 키를 반환한다. */
    public String storedKey(Path file, long expectedSize) throws IOException {
        String key = storedKey(file);
        if (Files.size(file) != expectedSize) {
            throw new IOException("저장한 파일의 크기가 다릅니다.");
        }
        return key;
    }

    public String storedKey(Path file) throws IOException {
        Path target = file.toAbsolutePath().normalize();
        if (!target.startsWith(root)) {
            throw new IOException("저장소 밖의 파일은 등록할 수 없습니다.");
        }
        String key = root.relativize(target).toString();
        requireFile(key);
        return key;
    }

    public Path requireFile(String key) throws IOException {
        Path file = find(key).orElseThrow(() -> new NoSuchFileException(key));
        if (!Files.isReadable(file)) {
            throw new IOException("파일을 읽을 수 없습니다.");
        }
        return file;
    }

    /** 삭제 재시도와 대체 이미지 처리를 위해 정상적인 부재만 빈 결과로 반환한다. */
    public Optional<Path> find(String key) throws IOException {
        return find(key, "저장");
    }

    public Optional<Path> findThumbnail(String key) throws IOException {
        return find(key, "썸네일");
    }

    private Optional<Path> find(String key, String kind) throws IOException {
        Path relative = parseStoragePath(key);
        if (relative.getRoot() != null || !relative.equals(relative.normalize())) {
            throw new IOException("저장소 키는 정규화된 상대 경로여야 합니다.");
        }
        Path realRoot = root.toRealPath();
        Path candidate = realRoot.resolve(relative).normalize();
        if (!candidate.startsWith(realRoot) || candidate.equals(realRoot)) {
            throw new IOException("허용되지 않은 파일 경로입니다.");
        }
        if (isMissing(realRoot, candidate, kind)) {
            return Optional.empty();
        }
        if (!candidate.toRealPath().equals(candidate)) {
            throw new IOException("허용되지 않은 저장 파일입니다.");
        }
        return Optional.of(candidate);
    }

    public void delete(String key) throws IOException {
        Optional<Path> target = find(key);
        if (target.isPresent()) {
            Files.deleteIfExists(target.orElseThrow());
        }
    }

    public static Path parseStoragePath(String storageKey) throws IOException {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IOException("유효하지 않은 파일 요청입니다.");
        }
        try {
            return Path.of(storageKey);
        } catch (InvalidPathException failure) {
            throw new IOException("저장 경로 형식이 유효하지 않습니다.", failure);
        }
    }

    /** 확인된 디렉터리 아래의 정상 부재만 대체 이미지 조건으로 구분한다. */
    private static boolean isMissing(Path realRoot, Path candidate, String kind) throws IOException {
        Path current = realRoot;
        for (Path component : realRoot.relativize(candidate)) {
            current = current.resolve(component);
            BasicFileAttributes attributes;
            try {
                attributes = Files.readAttributes(current, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            } catch (NoSuchFileException absent) {
                return true;
            }
            if (current.equals(candidate) ? !attributes.isRegularFile() : !attributes.isDirectory()) {
                throw new IOException("허용되지 않은 " + kind + " 파일 또는 상위 디렉터리입니다.");
            }
            // 하위 항목의 부재를 판단하기 전에 상위 디렉터리 자체의 실제 위치를 확인한다.
            if (!current.equals(candidate) && !current.toRealPath().equals(current)) {
                throw new IOException("허용되지 않은 저장 파일의 상위 디렉터리입니다.");
            }
        }
        return false;
    }
}
