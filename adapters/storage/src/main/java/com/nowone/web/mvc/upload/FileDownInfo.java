package com.nowone.web.mvc.upload;

public record FileDownInfo(
        String fileId,
        String fileName,
        String fileExt,
        String storageType,
        String storageBucket,
        String storageKey,
        String textContent,
        String thumbnailPath,
        String mimeType,
        long fileSize) {}
