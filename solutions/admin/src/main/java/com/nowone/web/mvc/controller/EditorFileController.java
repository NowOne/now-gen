package com.nowone.web.mvc.controller;

import com.nowone.cm.service.AttachmentMedia;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("http-upload")
public class EditorFileController {
    private final EditorMedia editorMedia;

    public EditorFileController(EditorMedia editorMedia) {
        this.editorMedia = editorMedia;
    }

    @GetMapping("/adm/api/cms/media")
    public ResponseEntity<List<EditorMedia.Info>> images(@RequestParam(defaultValue = "") String name) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(editorMedia.images(name));
    }

    @GetMapping("/adm/api/cms/media/{id}")
    public ResponseEntity<EditorMedia.Info> info(@PathVariable String id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(editorMedia.info(id));
    }

    @GetMapping("/adm/api/cms/media/{id}/thumb")
    public ResponseEntity<?> thumbnail(@PathVariable String id) {
        AttachmentMedia.File file = editorMedia.thumbnail(id);
        if (!file.image()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Type", file.thumbnail() == null ? file.type() : "image/jpeg")
                .body(new FileSystemResource(file.thumbnail() == null ? file.original() : file.thumbnail()));
    }
}
