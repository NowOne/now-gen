package com.nowone.cms.site;

import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsRoute;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;

/** 방문자 사이트의 공개 첨부 조회 계약. */
interface SiteMedia {
    record Asset(String role, String id, String name, String url) {}

    /** 여러 글의 현재 게시본에서 공개를 허용한 첨부 참조를 글별로 반환한다. */
    Map<String, List<CmsContentMediaRef.DTO>> allowed(List<CmsRoute.ResolveResult> rows);

    /** 현재 게시본에서 실제로 제공 가능한 첨부 링크를 만든다. */
    List<Asset> assets(CmsContent.DTO article, String url);

    /** 일괄 조회한 공개 참조로 첨부 링크를 만든다. */
    List<Asset> assets(CmsContent.DTO article, String url, List<CmsContentMediaRef.DTO> refs);

    /** 게시 리비전과 첨부가 일치하면 파일을 제공하고 접근할 수 없으면 404를 반환한다. */
    ResponseEntity<?> open(CmsContent.DTO article, String revision, String id, String variant);

    /** 첨부 존재 여부를 노출하지 않는 캐시 금지 응답을 만든다. */
    static ResponseEntity<?> missing() {
        return ResponseEntity.status(404).cacheControl(CacheControl.noStore()).build();
    }

    /** 접근이 허용된 원본 또는 이미지 축소본에 공통 보안 헤더를 적용한다. */
    static ResponseEntity<?> response(AttachmentMedia.File file, String variant) {
        boolean thumb = "thumb".equals(variant);
        if (variant != null && (!thumb || !file.image())) return missing();
        boolean derived = thumb && file.thumbnail() != null;
        ContentDisposition disposition = (file.image() ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(file.name(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("Content-Disposition", disposition.toString())
                .header(
                        "Content-Type",
                        derived ? "image/jpeg" : file.image() ? file.type() : "application/octet-stream")
                .header("X-Robots-Tag", "noindex, noarchive")
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Security-Policy", "default-src 'none'; sandbox")
                .header("Referrer-Policy", "no-referrer")
                .body(new FileSystemResource(derived ? file.thumbnail() : file.original()));
    }
}
