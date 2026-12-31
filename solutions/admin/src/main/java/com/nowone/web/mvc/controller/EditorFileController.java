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
    private final EditorFiles files;

    public EditorFileController(EditorFiles files) {
        this.files = files;
    }

    @GetMapping("/adm/api/cms/media")
    public ResponseEntity<List<EditorFiles.Info>> images(@RequestParam(defaultValue = "") String name) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(files.images(name));
    }

    @GetMapping("/adm/api/cms/media/{id}")
    public ResponseEntity<EditorFiles.Info> info(@PathVariable String id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(files.info(id));
    }

    @GetMapping("/adm/api/cms/media/{id}/thumb")
    public ResponseEntity<?> thumbnail(@PathVariable String id) {
        AttachmentMedia.File file = files.thumbnail(id);
        if (!file.image()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .header("Content-Type", file.thumbnail() == null ? file.type() : "image/jpeg")
                .body(new FileSystemResource(file.thumbnail() == null ? file.original() : file.thumbnail()));
    }
}
