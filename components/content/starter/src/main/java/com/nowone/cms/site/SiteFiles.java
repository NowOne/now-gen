package com.nowone.cms.site;

import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.service.CmsContentMediaRefService;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

/** 공개 판정이 끝난 글의 현재 리비전에서 공개를 허용한 첨부만 제공한다. */
@Service
public class SiteFiles {
    record Asset(String role, String id, String name, String url) {}

    private final Optional<AttachmentMedia> media;
    private final CmsContentMediaRefService references;

    public SiteFiles(Optional<AttachmentMedia> media, CmsContentMediaRefService references) {
        this.media = media;
        this.references = references;
    }

    private List<CmsContentMediaRef.DTO> allowed(CmsContent.DTO article) {
        if (media.isEmpty() || article.getLiveRevOid() == null) return List.of();
        return references.listByRevision(article.getOid(), article.getLiveRevOid()).stream()
                .filter(ref -> ref.getFieldKey().startsWith("editor_public_"))
                .toList();
    }

    Map<String, List<CmsContentMediaRef.DTO>> allowed(List<CmsRoute.ResolveResult> rows) {
        if (media.isEmpty() || rows.isEmpty()) return Map.of();
        Map<String, String> revisions = new HashMap<>();
        for (CmsRoute.ResolveResult row : rows) {
            CmsContent.DTO article = row.getContent();
            if (article.getLiveRevOid() != null) revisions.put(article.getOid(), article.getLiveRevOid());
        }
        Map<String, List<CmsContentMediaRef.DTO>> grouped = new HashMap<>();
        for (CmsContentMediaRef.DTO ref : references.listByRevisions(revisions)) {
            if (ref.getFieldKey().startsWith("editor_public_"))
                grouped.computeIfAbsent(ref.getRevOid(), key -> new ArrayList<>())
                        .add(ref);
        }
        return grouped;
    }

    List<Asset> assets(CmsContent.DTO article, String url) {
        return assets(article, url, allowed(article));
    }

    List<Asset> assets(CmsContent.DTO article, String url, List<CmsContentMediaRef.DTO> refs) {
        List<Asset> result = new ArrayList<>();
        for (CmsContentMediaRef.DTO ref : refs) {
            try {
                AttachmentMedia.File file = media.orElseThrow().published(ref.getMediaOid());
                String role = ref.getFieldKey().substring("editor_public_".length());
                if (file.image() || role.equals("file"))
                    result.add(new Asset(
                            role,
                            file.id(),
                            file.name(),
                            url + "?revision=" + article.getLiveRevOid() + "&media=" + file.id()));
            } catch (RuntimeException unavailable) {
                // 파일 회수 후에도 나머지 본문은 표시한다.
            }
        }
        return result;
    }

    ResponseEntity<?> open(CmsContent.DTO article, String revision, String id, String variant) {
        if (revision != null
                && revision.equals(article.getLiveRevOid())
                && allowed(article).stream().anyMatch(ref -> id.equals(ref.getMediaOid()))) {
            try {
                return response(media.orElseThrow().published(id), variant);
            } catch (RuntimeException denied) {
                return missing();
            }
        }
        return missing();
    }

    static ResponseEntity<?> missing() {
        return ResponseEntity.status(404).cacheControl(CacheControl.noStore()).build();
    }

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
