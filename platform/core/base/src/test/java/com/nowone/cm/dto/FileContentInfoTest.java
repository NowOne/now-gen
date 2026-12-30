package com.nowone.cm.dto;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileContentInfoTest {

    @TempDir
    Path tempDirectory;

    @Test
    void storesContentWithoutClosingTheCallerOwnedInputStream() throws Exception {
        byte[] content = new byte[256 * 1024];
        for (int i = 0; i < content.length; i++) {
            content[i] = (byte) i;
        }
        CloseTrackingInputStream input = new CloseTrackingInputStream(content);
        Path target = tempDirectory.resolve("stored.bin");
        Files.writeString(target, "old content");

        FileContentInfo.StoreResult result = FileContentInfo.store(input, target, content.length);

        assertEquals(content.length, result.fileSize());
        assertEquals(
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)),
                result.checksumSha256());
        assertArrayEquals(content, Files.readAllBytes(target));
        assertFalse(input.closed);
        // 이동 성공 후 기존 파일은 교체되고 같은 디렉터리에 임시 파일이 남지 않는다.
        try (Stream<Path> files = Files.list(tempDirectory)) {
            assertEquals(List.of(target), files.toList());
        }
    }

    @Test
    void prefersClientContentTypeAndProbesForMissingOrBlankValues() throws Exception {
        Path target = tempDirectory.resolve("stored.txt");
        byte[] content = {'a'};

        FileContentInfo supplied = FileContentInfo.from(
                new ByteArrayInputStream(content), "source.TXT", " APPLICATION/X-SAMPLE ", null, tempDirectory, target);

        // 클라이언트 값은 정규화만 한다. 미지정 시 저장된 경로에서 OS의 probe 결과를 사용한다.
        assertEquals("application/x-sample", supplied.contentType());
        String probe = Files.probeContentType(target);
        String expected = probe == null || probe.isBlank() ? null : probe.trim().toLowerCase(Locale.ROOT);
        FileContentInfo missing = FileContentInfo.from(
                new ByteArrayInputStream(content), "source.TXT", null, null, tempDirectory, target);
        FileContentInfo blank =
                FileContentInfo.from(new ByteArrayInputStream(content), "source.TXT", " ", null, tempDirectory, target);

        assertEquals(expected, missing.contentType());
        assertEquals(expected, blank.contentType());
    }

    @Test
    void extractsTheLastExtensionInLowercaseAndTreatsMissingSuffixAsNull() {
        // 원본 파일명의 마지막 접미사만 사용하며, 확장자 유효성이나 허용 여부는 검사하지 않는다.
        assertEquals("gz", FileContentInfo.resolveExtension("archive.TAR.GZ"));
        assertNull(FileContentInfo.resolveExtension("README"));
        assertNull(FileContentInfo.resolveExtension("archive."));
    }

    @Test
    void returnsTheOriginalTargetPathEvenThoughStorageNormalizesIt() throws Exception {
        Path suppliedTarget = tempDirectory.resolve("unused/../stored.bin");
        Path normalizedTarget = tempDirectory.resolve("stored.bin");

        FileContentInfo result = FileContentInfo.from(
                new ByteArrayInputStream(new byte[] {'a'}), "source.bin", null, null, tempDirectory, suppliedTarget);

        // 실제 저장 경로의 정규화는 결과에 보존되는 호출자 인자를 바꾸지 않는다.
        assertEquals(suppliedTarget, result.targetPath());
        assertTrue(Files.isRegularFile(normalizedTarget));
        assertFalse(Files.exists(tempDirectory.resolve("unused")));
    }

    @Test
    void removesTemporaryFileWhenSizeValidationFails() throws Exception {
        Path target = tempDirectory.resolve("stored.bin");

        assertThrows(
                IOException.class, () -> FileContentInfo.store(new ByteArrayInputStream(new byte[10]), target, 11L));

        assertFalse(Files.exists(target));
        try (Stream<Path> files = Files.list(tempDirectory)) {
            assertTrue(files.noneMatch(path -> path.getFileName().toString().startsWith(".upload-")));
        }
    }

    @Test
    void rejectsNonPositiveLimitsBeforeCreatingFilesOrDirectories() throws Exception {
        Path target = tempDirectory.resolve("not-created/stored.bin");

        // 팩터리와 직접 저장 모두 잘못된 상한을 경로 생성 전에 거부해야 한다.
        for (long limit : new long[] {0L, -1L}) {
            ByteArrayInputStream factoryInput = new ByteArrayInputStream(new byte[] {'a'});
            assertThrows(
                    IllegalArgumentException.class,
                    () -> FileContentInfo.from(
                            factoryInput, "source.bin", null, -1L, limit, null, tempDirectory, target));
            assertEquals(1, factoryInput.available());

            ByteArrayInputStream storeInput = new ByteArrayInputStream(new byte[] {'a'});
            assertThrows(IllegalArgumentException.class, () -> FileContentInfo.store(storeInput, target, -1L, limit));
            assertEquals(1, storeInput.available());
            try (Stream<Path> files = Files.list(tempDirectory)) {
                assertEquals(List.of(), files.toList());
            }
        }
    }

    @Test
    void stopsReadingAtTheFirstByteOverTheLimitAndRemovesTemporaryFile() throws Exception {
        byte[] content = new byte[32 * 1024];
        ByteArrayInputStream input = new ByteArrayInputStream(content);
        Path target = tempDirectory.resolve("stored.bin");
        long limit = 9000L;

        IOException failure = assertThrows(
                IOException.class,
                () -> FileContentInfo.from(
                        input, "source.bin", "application/octet-stream", -1L, limit, null, tempDirectory, target));

        // 스트림 끝까지 복사한 뒤 검사하는 것이 아니라 상한을 넘는 첫 바이트에서 멈춘다.
        assertEquals("File size limit exceeded. limit=9000, actual=9001", failure.getMessage());
        assertEquals(content.length - limit - 1, input.available());
        assertFalse(Files.exists(target));
        try (Stream<Path> files = Files.list(tempDirectory)) {
            assertEquals(List.of(), files.toList());
        }
    }

    @Test
    void rejectsContentOneByteOverTheLimitWithoutLeavingFiles() throws Exception {
        byte[] content = {'a', 'b', 'c'};
        Path target = tempDirectory.resolve("stored.bin");
        long limit = 2L;

        IOException failure = assertThrows(
                IOException.class,
                () -> FileContentInfo.store(new ByteArrayInputStream(content), target, content.length, limit));

        // 실제 입력이 1바이트 초과하면 상한과 관측 크기를 알리고 최종·임시 파일을 모두 남기지 않는다.
        assertEquals("File size limit exceeded. limit=2, actual=3", failure.getMessage());
        try (Stream<Path> files = Files.list(tempDirectory)) {
            assertEquals(List.of(), files.toList());
        }
    }

    @Test
    void storesContentAtTheInclusiveLimit() throws Exception {
        byte[] content = {'a', 'b', 'c'};
        Path target = tempDirectory.resolve("bounded.bin");

        FileContentInfo result = FileContentInfo.from(
                new ByteArrayInputStream(content),
                "source.bin",
                "application/octet-stream",
                content.length,
                content.length,
                null,
                tempDirectory,
                target);

        // 크기가 상한과 같으면 이동까지 완료하고 원본과 같은 바이트를 보존한다.
        assertEquals(content.length, result.fileSize());
        assertArrayEquals(content, Files.readAllBytes(target));
    }

    @Test
    void definesDefaultLimitOfOneHundredMegabytes() {
        // 기본 상한을 바이트 단위의 공개 계약으로 고정한다.
        assertEquals(104857600L, FileContentInfo.DEFAULT_MAX_FILE_SIZE);
    }

    @Test
    void storesSmallContentTheSameWithImplicitAndExplicitDefaultLimits() throws Exception {
        byte[] content = {'a', 'b', 'c'};
        Path target = tempDirectory.resolve("stored.bin");

        // 100MB 파일을 만들지 않고 상한 미지정 오버로드와 기본값 명시 경로의 저장 결과를 비교한다.
        FileContentInfo explicit = FileContentInfo.from(
                new ByteArrayInputStream(content),
                "source.bin",
                "application/octet-stream",
                content.length,
                FileContentInfo.DEFAULT_MAX_FILE_SIZE,
                null,
                tempDirectory,
                target);

        FileContentInfo withoutSourceSize = FileContentInfo.from(
                new ByteArrayInputStream(content),
                "source.bin",
                "application/octet-stream",
                null,
                tempDirectory,
                target);
        FileContentInfo withSourceSize = FileContentInfo.from(
                new ByteArrayInputStream(content),
                "source.bin",
                "application/octet-stream",
                content.length,
                null,
                tempDirectory,
                target);

        assertEquals(explicit.fileSize(), withoutSourceSize.fileSize());
        assertEquals(explicit.checksumSha256(), withoutSourceSize.checksumSha256());
        assertEquals(explicit.fileSize(), withSourceSize.fileSize());
        assertEquals(explicit.checksumSha256(), withSourceSize.checksumSha256());

        FileContentInfo.StoreResult expected =
                new FileContentInfo.StoreResult(explicit.fileSize(), explicit.checksumSha256());
        assertEquals(expected, FileContentInfo.store(new ByteArrayInputStream(content), target, content.length));
        assertEquals(expected, FileContentInfo.store(new ByteArrayInputStream(content), target));
        assertArrayEquals(content, Files.readAllBytes(target));
    }

    @Test
    void cleanupFailureIsSuppressedOnTheOriginalFailure() throws Exception {
        Path nonEmptyDirectory = Files.createDirectory(tempDirectory.resolve("cannot-delete"));
        Files.writeString(nonEmptyDirectory.resolve("child.txt"), "content");
        IOException original = new IOException("copy failed");

        FileContentInfo.deleteTempFile(nonEmptyDirectory, original);

        assertEquals(1, original.getSuppressed().length);
        assertTrue(Files.exists(nonEmptyDirectory));
    }

    private static final class CloseTrackingInputStream extends ByteArrayInputStream {
        private boolean closed;

        private CloseTrackingInputStream(byte[] content) {
            super(content);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
