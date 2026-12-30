package com.nowone.cm.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Objects;

/**
 * 디렉토리 유틸
 */
public final class DirectoryUtil {

    private DirectoryUtil() {}

    /**
     * 현재 날짜 기준 yyyy/MM/dd 폴더를 생성한다.
     * @param rootPath
     * @return
     * @throws IOException
     */
    public static Path createDateDir(Path rootPath) throws IOException {
        return createDateDir(rootPath, LocalDate.now());
    }

    /**
     * 지정 날짜 기준 yyyy/MM/dd 폴더를 생성한다.
     * @param rootPath
     * @param date
     * @return
     * @throws IOException
     */
    public static Path createDateDir(Path rootPath, LocalDate date) throws IOException {
        return createDateDir(rootPath, date, null);
    }

    /**
     * 지정 날짜 기준 yyyy/MM/dd 폴더를 생성한다.
     * @param rootPath
     * @param date
     * @param type
     * @return
     * @throws IOException
     */
    public static Path createDateDir(Path rootPath, LocalDate date, String type) throws IOException {

        Path directory = resolveDateDir(rootPath, date, type);
        Files.createDirectories(directory);

        return directory;
    }

    /**
     * yyyy/MM/dd 경로를 반환한다.
     * 실제 폴더는 생성하지 않는다.
     */
    public static Path resolveDateDir(Path rootPath, LocalDate date) {
        return resolveDateDir(rootPath, date, null);
    }

    /**
     * yyyy/MM/dd 경로를 반환한다.
     * 실제 폴더는 생성하지 않는다.
     * type: year, month, date
     * @param rootPath
     * @param date
     * @param type
     * @return
     */
    public static Path resolveDateDir(Path rootPath, LocalDate date, String type) {

        Objects.requireNonNull(rootPath, "rootPath");
        Objects.requireNonNull(date, "date");

        if ("year".equalsIgnoreCase(type)) {
            return rootPath.resolve(String.valueOf(date.getYear()));
        } else if ("month".equalsIgnoreCase(type)) {
            return rootPath.resolve(String.valueOf(date.getYear())).resolve("%02d".formatted(date.getMonthValue()));
        } else {
            return rootPath.resolve(String.valueOf(date.getYear()))
                    .resolve("%02d".formatted(date.getMonthValue()))
                    .resolve("%02d".formatted(date.getDayOfMonth()));
        }
    }
}
