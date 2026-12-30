/*
 * Copyright 2022 NowOne ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 * http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Objects;

public final class DateUtil {

    public static final String YMD = "yyyy-MM-dd";
    public static final String YMDHMS = "yyyy-MM-dd HH:mm:ss";
    public static final String YMDHMSZ = "yyyy-MM-dd'T'HH:mm:ssZ";

    public static final DateTimeFormatter YMD_FMT = DateTimeFormatter.ofPattern(YMD);
    public static final DateTimeFormatter YMDHMS_FMT = DateTimeFormatter.ofPattern(YMDHMS);
    public static final DateTimeFormatter YMDHMSZ_FMT = DateTimeFormatter.ofPattern(YMDHMSZ);

    private static final int FORMATTER_CACHE_LIMIT = 128;
    private static final LinkedHashMap<String, DateTimeFormatter> FORMATTER_CACHE =
            new LinkedHashMap<>(FORMATTER_CACHE_LIMIT, 0.75f, true);

    private static final ZoneId DEFAULT_ZONE = ZoneId.systemDefault();
    private static final long MILLIS_PER_SECOND = 1_000L;

    private DateUtil() {
        throw new AssertionError("No DateUtil instances");
    }

    /**
     * 밀리초를 초 단위로 변환한다.
     */
    public static long millisToSecond(long millis) {
        return millis / MILLIS_PER_SECOND;
    }

    /**
     * 초를 밀리초 단위로 변환한다.
     */
    public static long secondToMillis(long seconds) {
        return seconds * MILLIS_PER_SECOND;
    }

    /**
     * 현재 시간을 초 단위 epoch time으로 반환한다.
     */
    public static long currentSecond() {
        return millisToSecond(currentTime());
    }

    /**
     * 현재 시간을 밀리초 단위 epoch time으로 반환한다.
     */
    public static long currentTime() {
        return Instant.now().toEpochMilli();
    }

    /**
     * 현재 시간에 millisToAdd 만큼 더한 시간을 반환한다.
     */
    public static long currentTime(long millisToAdd) {
        return currentTime() + millisToAdd;
    }

    /**
     * 현재 시간을 문자열로 반환한다.
     */
    public static String currentTimeString() {
        return String.valueOf(currentTime());
    }

    /**
     * 현재 시간을 지정한 포맷 문자열로 변환한다.
     */
    public static String toStr(String pattern) {
        return toStr(LocalDateTime.now(), pattern);
    }

    /**
     * 현재 시간을 지정한 formatter로 변환한다.
     */
    public static String toStr(DateTimeFormatter formatter) {
        return toStr(LocalDateTime.now(), formatter);
    }

    /**
     * LocalDateTime을 지정한 포맷 문자열로 변환한다.
     */
    public static String toStr(LocalDateTime dateTime, String pattern) {
        return toStr(dateTime, formatterForPattern(pattern));
    }

    /**
     * LocalDateTime을 지정한 formatter로 변환한다.
     */
    public static String toStr(LocalDateTime dateTime, DateTimeFormatter formatter) {
        Objects.requireNonNull(dateTime, "dateTime must not be null");
        Objects.requireNonNull(formatter, "formatter must not be null");
        return dateTime.format(formatter);
    }

    /**
     * epoch millis를 LocalDateTime으로 변환한다.
     */
    public static LocalDateTime toLocalDateTime(long millis) {
        return toLocalDateTime(millis, DEFAULT_ZONE);
    }

    /**
     * epoch millis를 지정한 ZoneId 기준 LocalDateTime으로 변환한다.
     */
    public static LocalDateTime toLocalDateTime(long millis, ZoneId zoneId) {
        Objects.requireNonNull(zoneId, "zoneId must not be null");

        return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDateTime();
    }

    /**
     * 현재 날짜를 yyyy-MM-dd 형식으로 반환한다.
     */
    public static String toYMD() {
        return toStr(LocalDateTime.now(), YMD_FMT);
    }

    /**
     * epoch millis를 yyyy-MM-dd 형식으로 반환한다.
     */
    public static String toYMD(long millis) {
        return toStr(toLocalDateTime(millis), YMD_FMT);
    }

    /**
     * 현재 날짜에 daysToAdd일을 더한 값을 yyyy-MM-dd 형식으로 반환한다.
     */
    public static String toYMDFromToday(int daysToAdd) {
        return toStr(LocalDateTime.now().plusDays(daysToAdd), YMD_FMT);
    }

    /**
     * 현재 시간을 yyyy-MM-dd HH:mm:ss 형식으로 반환한다.
     */
    public static String toYMDHMS() {
        return toStr(LocalDateTime.now(), YMDHMS_FMT);
    }

    /**
     * epoch millis를 yyyy-MM-dd HH:mm:ss 형식으로 반환한다.
     */
    public static String toYMDHMS(long millis) {
        return toStr(toLocalDateTime(millis), YMDHMS_FMT);
    }

    /**
     * 현재 시간을 지정한 포맷 문자열로 반환한다.
     */
    public static String dateToString(String pattern) {
        return toStr(LocalDateTime.now(), pattern);
    }

    /**
     * 현재 시간에 daysToAdd일을 더한 값을 yyyy-MM-dd HH:mm:ss 형식으로 반환한다.
     */
    public static String toYMDHMSFromToday(int daysToAdd) {
        return toStr(LocalDateTime.now().plusDays(daysToAdd), YMDHMS_FMT);
    }

    /**
     * 문자열 날짜를 LocalDateTime으로 변환한다.
     */
    public static LocalDateTime toLocalDateTime(String dateStr, String pattern) {
        return toLocalDateTime(dateStr, formatterForPattern(pattern));
    }

    /**
     * 문자열 날짜를 LocalDateTime으로 변환한다.
     */
    public static LocalDateTime toLocalDateTime(String dateStr, DateTimeFormatter formatter) {
        Objects.requireNonNull(dateStr, "dateStr must not be null");
        Objects.requireNonNull(formatter, "formatter must not be null");

        return LocalDateTime.parse(dateStr, formatter);
    }

    /**
     * yyyy-MM-dd HH:mm:ss 형식의 문자열 날짜를 epoch millis로 변환한다.
     */
    public static long toTimeMillis(String dateStr) {
        return toTimeMillis(dateStr, YMDHMS_FMT);
    }

    /**
     * 문자열 날짜를 지정한 포맷으로 파싱하여 epoch millis로 변환한다.
     */
    public static long toTimeMillis(String dateStr, String pattern) {
        Objects.requireNonNull(pattern, "pattern must not be null");
        return toTimeMillis(dateStr, DateTimeFormatter.ofPattern(pattern));
    }

    /**
     * 문자열 날짜를 지정한 formatter로 파싱하여 epoch millis로 변환한다.
     */
    public static long toTimeMillis(String dateStr, DateTimeFormatter formatter) {
        return toTimeMillis(toLocalDateTime(dateStr, formatter));
    }

    /**
     * LocalDateTime을 epoch millis로 변환한다.
     */
    public static long toTimeMillis(LocalDateTime dateTime) {
        return toTimeMillis(dateTime, DEFAULT_ZONE);
    }

    /**
     * LocalDateTime을 지정한 ZoneId 기준 epoch millis로 변환한다.
     */
    public static long toTimeMillis(LocalDateTime dateTime, ZoneId zoneId) {
        Objects.requireNonNull(dateTime, "dateTime must not be null");
        Objects.requireNonNull(zoneId, "zoneId must not be null");

        return dateTime.atZone(zoneId).toInstant().toEpochMilli();
    }

    /**
     * epoch millis에서 년, 월, 일, 시를 분리한다.
     *
     * @return [year, month, day, hour]
     */
    public static String[] getYMDH(long millis) {
        LocalDateTime dateTime = toLocalDateTime(millis);

        return new String[] {
            String.valueOf(dateTime.getYear()),
            String.valueOf(dateTime.getMonthValue()),
            String.valueOf(dateTime.getDayOfMonth()),
            String.valueOf(dateTime.getHour())
        };
    }

    /** 접근 순서를 갱신하고, 캐시에 없는 포매터만 잠금 밖에서 컴파일한다. */
    private static DateTimeFormatter formatterForPattern(String pattern) {
        Objects.requireNonNull(pattern, "pattern must not be null");
        synchronized (FORMATTER_CACHE) {
            DateTimeFormatter cached = FORMATTER_CACHE.get(pattern);
            if (cached != null) {
                return cached;
            }
        }

        // 최초 사용 시 JVM 기본 FORMAT 로캘로 컴파일한다. 퇴거 후에는 당시의 기본 FORMAT 로캘로
        // 다시 컴파일하므로 같은 JVM에서 기본 로캘을 런타임에 바꾸면 결과가 달라질 수 있다.
        DateTimeFormatter compiled = DateTimeFormatter.ofPattern(pattern);
        synchronized (FORMATTER_CACHE) {
            // 컴파일하는 동안 다른 스레드가 등록했다면 그 포매터를 한 번 더 조회하여 재사용한다.
            DateTimeFormatter cached = FORMATTER_CACHE.get(pattern);
            if (cached != null) {
                return cached;
            }
            if (FORMATTER_CACHE.size() == FORMATTER_CACHE_LIMIT) {
                FORMATTER_CACHE.pollFirstEntry();
            }
            FORMATTER_CACHE.put(pattern, compiled);
            return compiled;
        }
    }
}
