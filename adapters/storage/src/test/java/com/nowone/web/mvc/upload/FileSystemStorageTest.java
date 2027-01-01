package com.nowone.web.mvc.upload;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileSystemStorageTest {
    /** 서로 다른 마운트 경로를 모사해 같은 상대 키로 원본을 읽고 삭제 재시도까지 완료한다. */
    @Test
    void relativeKeyWorksAcrossMountPoints(@TempDir Path directory) throws IOException, InterruptedException {
        Path first = Files.createDirectory(directory.resolve("first"));
        Path second = linkDirectory(directory.resolve("second"), first);
        try {
            Path file = Files.createDirectories(first.resolve("2026/12")).resolve("item");
            byte[] content = {0, 42, -1};
            Files.write(file, content);
            String key = new FileSystemStorage(first).storedKey(file, content.length);
            assertEquals(Path.of("2026", "12", "item").toString(), key);
            FileSystemStorage reader = new FileSystemStorage(second);
            assertArrayEquals(content, Files.readAllBytes(reader.requireFile(key)));
            reader.delete(key);
            reader.delete(key);
            assertFalse(Files.exists(file));
        } finally {
            Files.delete(second);
        }
    }

    /** 다른 저장소의 원본과 링크는 등록·조회·삭제가 모두 거절되고 원본 바이트가 보존된다. */
    @Test
    void rejectsForeignFilesAndLinkedDirectories(@TempDir Path directory) throws IOException, InterruptedException {
        Path root = Files.createDirectory(directory.resolve("uploads"));
        FileSystemStorage storage = new FileSystemStorage(root);
        Path original = Files.writeString(directory.resolve("source"), "original");
        Path link = linkDirectory(root.resolve("link"), directory);
        try {
            assertThrows(IOException.class, () -> storage.storedKey(original));
            for (String key : new String[] {"../source", "link/source", original.toString()}) {
                assertThrows(IOException.class, () -> storage.requireFile(key));
                assertThrows(IOException.class, () -> storage.delete(key));
            }
            assertEquals("original", Files.readString(original));
        } finally {
            Files.delete(link);
        }
    }

    /** Windows에서 심볼릭 링크 생성 권한이 없을 때도 실제 디렉터리 연결을 통해 같은 계약을 검사한다. */
    private static Path linkDirectory(Path link, Path target) throws IOException, InterruptedException {
        try {
            return Files.createSymbolicLink(link, target);
        } catch (FileSystemException failure) {
            if (File.separatorChar != '\\') {
                throw failure;
            }
            // 임시 경로는 작업 폴더로만 전달하고 명령에는 테스트의 고정 상대 이름만 사용한다.
            Path parent = link.getParent();
            Process junction = new ProcessBuilder(
                            "cmd.exe",
                            "/d",
                            "/c",
                            "mklink",
                            "/J",
                            link.getFileName().toString(),
                            parent.relativize(target).toString())
                    .directory(parent.toFile())
                    .start();
            if (junction.waitFor() != 0) {
                throw failure;
            }
            assertTrue(Files.isSameFile(link, target));
            return link;
        }
    }
}
