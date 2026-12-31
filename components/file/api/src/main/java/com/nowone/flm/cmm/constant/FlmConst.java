package com.nowone.flm.cmm.constant;

import java.util.List;

public class FlmConst {

    /** 직원 게시판 전용 임시 업무 식별자와 확정 업무 유형. */
    public static final String STAFF_UPLOAD = "STAFF_UPLOAD";

    public static final String STAFF_POST = "CMS_STAFF";

    protected FlmConst() {}

    // flm_file
    public static class FileType {
        public static final String FILE = "FILE";
        public static final String LINK = "LINK";
        public static final String SHORTCUT = "SHORTCUT";
    }

    public List<String> allFileType() {
        return List.of(FileType.FILE, FileType.LINK, FileType.SHORTCUT);
    }

    // flm_file
    public static class FileStatus {
        public static final String ACTIVE = "ACTIVE";
        public static final String UPLOADING = "UPLOADING";
        public static final String PROCESSING = "PROCESSING";
        public static final String ERROR = "ERROR";
        public static final String BLOCKED = "BLOCKED";
    }

    public List<String> allFileStatus() {
        return List.of(
                FileStatus.ACTIVE, FileStatus.UPLOADING, FileStatus.PROCESSING, FileStatus.ERROR, FileStatus.BLOCKED);
    }

    // flm_file_item
    public static class SourceType {
        public static final String UPLOAD = "UPLOAD";
        public static final String STORAGE = "STORAGE";
        public static final String EMAIL = "EMAIL";
    }

    public List<String> allSourceType() {
        return List.of(SourceType.UPLOAD, SourceType.STORAGE, SourceType.EMAIL);
    }

    // flm_file_item
    public static class StorageType {
        public static final String LOCAL = "LOCAL";
        public static final String S3 = "S3";
        public static final String AZURE = "AZURE";
        public static final String GCS = "GCS";
    }

    public List<String> allStorageType() {
        return List.of(StorageType.LOCAL, StorageType.S3, StorageType.AZURE, StorageType.GCS);
    }

    // flm_file_item
    public static class UploadStatus {
        public static final String PENDING = "PENDING";
        public static final String UPLOADING = "UPLOADING";
        public static final String READY = "READY";
        public static final String FAILED = "FAILED";
    }

    public List<String> allUploadStatus() {
        return List.of(UploadStatus.PENDING, UploadStatus.UPLOADING, UploadStatus.READY, UploadStatus.FAILED);
    }

    // flm_file_item
    public static class ScanStatus {
        /** 미설치 상태를 정상으로 승격하지 않고 대기·실패·위험 판정은 확정을 차단한다. */
        public static String forUpload(String status) {
            if (status == null || SKIPPED.equals(status)) return SKIPPED;
            if (CLEAN.equals(status)) return CLEAN;
            throw new IllegalArgumentException("파일 보안 검사 결과를 확인해야 합니다.");
        }

        public static final String PENDING = "PENDING";
        public static final String CLEAN = "CLEAN";
        public static final String INFECTED = "INFECTED";
        public static final String FAILED = "FAILED";
        public static final String SKIPPED = "SKIPPED";
    }

    public List<String> allScanStatus() {
        return List.of(
                ScanStatus.PENDING, ScanStatus.CLEAN, ScanStatus.INFECTED, ScanStatus.FAILED, ScanStatus.SKIPPED);
    }

    // flm_file_item
    public static class ParseStatus {
        public static final String READY = "READY";
        public static final String PROCESSING = "PROCESSING";
        public static final String COMPLETED = "COMPLETED";
        public static final String FAILED = "FAILED";
        public static final String SKIPPED = "SKIPPED";
    }

    public List<String> allParseStatus() {
        return List.of(
                ParseStatus.READY,
                ParseStatus.PROCESSING,
                ParseStatus.COMPLETED,
                ParseStatus.FAILED,
                ParseStatus.SKIPPED);
    }

    // flm_file_asset
    public static class AssetType {
        public static final String TEXT = "TEXT";
        public static final String HTML = "HTML";
        public static final String MARKDOWN = "MARKDOWN";
        public static final String PDF = "PDF";
        public static final String OCR_TEXT = "OCR_TEXT";
        public static final String THUMBNAIL = "THUMBNAIL";
        public static final String AI_SUMMARY = "AI_SUMMARY";
    }

    public List<String> allAssetType() {
        return List.of(
                AssetType.TEXT,
                AssetType.HTML,
                AssetType.MARKDOWN,
                AssetType.PDF,
                AssetType.OCR_TEXT,
                AssetType.THUMBNAIL,
                AssetType.AI_SUMMARY);
    }

    // flm_file_asset
    public static class AssetStatus {
        public static final String PENDING = "PENDING";
        public static final String PROCESSING = "PROCESSING";
        public static final String COMPLETED = "COMPLETED";
        public static final String ERROR = "ERROR";
    }

    public List<String> allAssetStatus() {
        return List.of(AssetStatus.PENDING, AssetStatus.PROCESSING, AssetStatus.COMPLETED, AssetStatus.ERROR);
    }
}
