package com.nowone.cm.util;

import com.nowone.cm.exception.CmException;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

public final class StringFileUtil {

    private static final Charset DEFAULT_CHARSET = StandardCharsets.UTF_8;

    private static final int READ_BUFFER_SIZE = 1024;
    private static final int DEFAULT_MAX_CHAR_LENGTH = 1024 * 1024;

    private static final char[] EMPTY_CHARS = new char[0];

    private StringFileUtil() {
        throw new AssertionError("No StringFileUtil instances");
    }

    public static void save(String value, String path) {
        save(value, toPath(path));
    }

    public static void save(String value, File file) {
        save(value, toPath(file));
    }

    public static void save(String value, Path path) {
        write(value, path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public static void append(String value, String path) {
        append(value, toPath(path));
    }

    public static void append(String value, File file) {
        append(value, toPath(file));
    }

    public static void append(String value, Path path) {
        write(value, path, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    public static void clear(String path) {
        clear(toPath(path));
    }

    public static void clear(File file) {
        clear(toPath(file));
    }

    public static void clear(Path path) {
        save("", path);
    }

    public static String read(String path) {
        return read(toPath(path));
    }

    public static String read(File file) {
        return read(toPath(file));
    }

    public static String read(Path path) {
        if (path == null || !Files.exists(path)) {
            return "";
        }

        try {
            return Files.readString(path, DEFAULT_CHARSET);
        } catch (IOException e) {
            throw new CmException(e);
        }
    }

    public static char[] readChar(File file) {
        return readChar(toPath(file));
    }

    public static char[] readChar(Path path) {
        return readChar(path, DEFAULT_MAX_CHAR_LENGTH);
    }

    /**
     * 파일 내용을 char[]로 읽는다.
     *
     * 보안 목적:
     * - String, StringBuilder 중간 객체 생성을 피한다.
     * - 최대 문자 수를 제한한다.
     * - 내부 임시 buffer는 finally에서 초기화한다.
     *
     * 반환된 char[]는 사용 후 호출자가 ClrUtil.clear(char[])로 지워야 한다.
     */
    public static char[] readChar(Path path, int maxCharLength) {
        if (path == null || !Files.exists(path)) {
            return EMPTY_CHARS;
        }

        if (maxCharLength < 1) {
            return EMPTY_CHARS;
        }

        char[] result = new char[Math.min(READ_BUFFER_SIZE, maxCharLength)];
        char[] buffer = new char[READ_BUFFER_SIZE];

        int totalLength = 0;

        try (Reader reader = Files.newBufferedReader(path, DEFAULT_CHARSET)) {
            int readLength;

            while ((readLength = reader.read(buffer)) != -1) {
                if (totalLength + readLength > maxCharLength) {
                    throw new CmException(
                            new IllegalArgumentException("File content exceeds max char length: " + maxCharLength));
                }

                result = ensureCapacity(result, totalLength + readLength);
                System.arraycopy(buffer, 0, result, totalLength, readLength);
                totalLength += readLength;
            }

            return trimToLength(result, totalLength);

        } catch (IOException e) {
            ClrUtil.clear(result);
            throw new CmException(e);
        } catch (RuntimeException e) {
            ClrUtil.clear(result);
            throw e;
        } finally {
            ClrUtil.clear(buffer);
        }
    }

    public static void remove(String path) {
        remove(toPath(path));
    }

    public static void remove(File file) {
        remove(toPath(file));
    }

    public static void remove(Path path) {
        if (path == null) {
            return;
        }

        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new CmException(e);
        }
    }

    private static char[] ensureCapacity(char[] source, int minCapacity) {
        if (source.length >= minCapacity) {
            return source;
        }

        int newCapacity = source.length;

        while (newCapacity < minCapacity) {
            newCapacity = newCapacity * 2;
        }

        char[] expanded = Arrays.copyOf(source, newCapacity);
        ClrUtil.clear(source);

        return expanded;
    }

    private static char[] trimToLength(char[] source, int length) {
        if (source.length == length) {
            return source;
        }

        char[] result = Arrays.copyOf(source, length);
        ClrUtil.clear(source);

        return result;
    }

    private static void write(String value, Path path, StandardOpenOption... options) {
        if (path == null) {
            throw new CmException(new NullPointerException("path must not be null"));
        }

        try {
            ensureParentDirectory(path);

            Files.write(path, nullToEmpty(value).getBytes(DEFAULT_CHARSET), options);

        } catch (IOException e) {
            throw new CmException(e);
        }
    }

    private static void ensureParentDirectory(Path path) throws IOException {
        Path parent = path.getParent();

        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }

    private static Path toPath(String path) {
        return path == null ? null : Path.of(path);
    }

    private static Path toPath(File file) {
        return file == null ? null : file.toPath();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
