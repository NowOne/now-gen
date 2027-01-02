package com.nowone.share.service.impl;

import com.nowone.share.service.impl.CodeSheet.Format;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipInputStream;
import org.apache.commons.csv.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.*;

final class TabularFile {
    private TabularFile() {}

    record Line(int sheet, int row, List<String> values) {}

    static byte[] write(Format format, List<List<List<String>>> sheets) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (format == Format.XLSX) {
                try (XSSFWorkbook book = new XSSFWorkbook()) {
                    for (List<List<String>> table : sheets) {
                        Sheet sheet = book.createSheet();
                        for (List<String> values : table) {
                            Row row = sheet.createRow(sheet.getPhysicalNumberOfRows());
                            for (int i = 0; i < values.size(); i++)
                                row.createCell(i).setCellValue(values.get(i));
                        }
                    }
                    book.write(out);
                }
            } else {
                if (sheets.size() != 1) throw new IllegalArgumentException("단일 표가 필요합니다");
                try (CSVPrinter printer = csv(format).print(new OutputStreamWriter(out, StandardCharsets.UTF_8))) {
                    for (List<String> values : sheets.getFirst())
                        printer.printRecord(
                                values.stream().map(TabularFile::escape).toList());
                }
            }
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("양식 출력 실패", e);
        }
    }

    private static CSVFormat csv(Format format) {
        return CSVFormat.RFC4180
                .builder()
                .setDelimiter(format == Format.CSV ? ',' : '\t')
                .get();
    }

    // 스프레드시트 수식 및 이스케이프 문자 자체를 구분한다.
    private static String escape(String value) {
        String trimmed = value.stripLeading();
        return value.startsWith("'") || !trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0
                ? "'" + value
                : value;
    }

    static List<Line> read(Format format, byte[] bytes) {
        if (bytes.length > 2097152) throw new IllegalArgumentException("파일 크기 초과");
        List<Line> lines = new ArrayList<>();
        try {
            if (format == Format.XLSX) {
                checkArchive(bytes);
                try (XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
                    if (book.getNumberOfSheets() > 10) throw new IllegalArgumentException("시트 수 초과");
                    for (int i = 0; i < book.getNumberOfSheets(); i++) {
                        for (Row row : book.getSheetAt(i)) {
                            if (row.getLastCellNum() > 32 || lines.size() >= 110)
                                throw new IllegalArgumentException("양식 범위 초과");
                            List<String> values = new ArrayList<>();
                            for (int c = 0; c < row.getLastCellNum(); c++) {
                                XSSFCell cell = (XSSFCell) row.getCell(c);
                                values.add(
                                        cell == null
                                                ? ""
                                                : switch (cell.getCellType()) {
                                                    case STRING -> cell.getStringCellValue();
                                                    case NUMERIC -> cell.getRawValue();
                                                    case BLANK -> "";
                                                    default ->
                                                        throw new IllegalArgumentException("셀 형식 오류 " + (i + 1) + "/"
                                                                + (row.getRowNum() + 1) + "/" + (c + 1));
                                                });
                            }
                            if (!values.isEmpty()) lines.add(new Line(i + 1, row.getRowNum() + 1, values));
                        }
                    }
                }
            } else {
                try (CSVParser parser = csv(format)
                        .parse(new InputStreamReader(
                                new ByteArrayInputStream(bytes), StandardCharsets.UTF_8.newDecoder()))) {
                    for (CSVRecord record : parser) {
                        if (record.size() > 32 || lines.size() >= 101) throw new IllegalArgumentException("양식 범위 초과");
                        lines.add(new Line(
                                1,
                                (int) record.getRecordNumber(),
                                record.stream()
                                        .map(v -> v.startsWith("'")
                                                        && escape(v.substring(1))
                                                                .equals(v)
                                                ? v.substring(1)
                                                : v)
                                        .toList()));
                    }
                }
            }
            return lines;
        } catch (IOException e) {
            throw new UncheckedIOException("파일 읽기 실패", e);
        }
    }

    private static void checkArchive(byte[] bytes) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            int budget = 8388608;
            int entries = 0;
            byte[] buffer = new byte[8192];
            while (zip.getNextEntry() != null) {
                if (++entries > 128) throw new IOException("구성 파일 수 초과");
                int count;
                while ((count = zip.read(buffer)) != -1)
                    if ((budget -= count) < 0) throw new IOException("압축 해제 한도 초과");
            }
        }
    }
}
