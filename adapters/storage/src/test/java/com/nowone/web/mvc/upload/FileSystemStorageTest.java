package com.nowone.web.mvc.upload;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileSystemStorageTest {
    /** 서로 다른 마운트 경로를 모사해 같은 상대 키로 원본을 읽고 삭제 재시도까지 완료한다. */
    @Test
    void relativeKeyWorksAcrossMountPoints(@TempDir Path directory) throws IOException {
        Path first = Files.createDirectory(directory.resolve("first"));
        Path second = Files.createSymbolicLink(directory.resolve("second"), first);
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
    }

    /** 다른 저장소의 원본과 링크는 등록·조회·삭제가 모두 거절되고 원본 바이트가 보존된다. */
    @Test
    void rejectsForeignFilesAndLinkedDirectories(@TempDir Path directory) throws IOException {
        Path root = Files.createDirectory(directory.resolve("uploads"));
        FileSystemStorage storage = new FileSystemStorage(root);
        Path original = Files.writeString(directory.resolve("source"), "original");
        Files.createSymbolicLink(root.resolve("link"), directory);
        assertThrows(IOException.class, () -> storage.storedKey(original));
        for (String key : new String[] {"../source", "link/source", original.toString()}) {
            assertThrows(IOException.class, () -> storage.requireFile(key));
            assertThrows(IOException.class, () -> storage.delete(key));
        }
        assertEquals("original", Files.readString(original));
    }
}
