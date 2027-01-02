package com.nowone.web.chat;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatException;
import com.nowone.chat.service.ChatService;
import com.nowone.web.mvc.upload.FileScanner;
import jakarta.servlet.http.HttpServletRequest;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/attachment")
public class ChatFiles {
    private static final int MAX = 1024 * 1024;
    private final ChatService chatService;
    private final ChatSession chatSession;
    private final Optional<FileScanner> fileScanner;

    ChatFiles(ChatService chatService, ChatSession chatSession, Optional<FileScanner> fileScanner) {
        this.chatService = chatService;
        this.chatSession = chatSession;
        this.fileScanner = fileScanner;
    }

    @PostMapping(consumes = "application/octet-stream")
    ResponseEntity<?> upload(
            @RequestParam String roomId,
            @RequestParam String requestId,
            @RequestParam String name,
            HttpServletRequest request)
            throws IOException {
        if (name.length() > 200 || !name.matches("[^\\\\/:*?\"<>|\\p{Cc}\\p{Cf}]+\\.[A-Za-z]+"))
            return ResponseEntity.badRequest().body("TYPE");
        String type = switch (name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT)) {
            case "txt" -> "text/plain";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            default -> null;
        };
        if (type == null) return ResponseEntity.badRequest().body("TYPE");
        byte[] data = request.getInputStream().readNBytes(MAX + 1);
        if (data.length == 0 || data.length > MAX)
            return ResponseEntity.status(413).body("SIZE");
        if (!valid(type, data)) return ResponseEntity.status(422).body("INSPECTION");
        if (fileScanner.isPresent()
                && fileScanner.get().inspect(new ByteArrayInputStream(data)) != FileScanner.Result.CLEAN)
            return ResponseEntity.status(422).body("INSPECTION");
        return ResponseEntity.ok(
                chatSession.inCompany(() -> chatService.attach(roomId, requestId, new Attachment(name, type, data))));
    }

    private boolean valid(String type, byte[] data) {
        try {
            if (type.equals("text/plain"))
                return StandardCharsets.UTF_8
                        .newDecoder()
                        .decode(ByteBuffer.wrap(data))
                        .chars()
                        .noneMatch(c -> c == 0);
            try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
                var readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) return false;
                var reader = readers.next();
                try {
                    if (!type.equalsIgnoreCase("image/" + reader.getFormatName())) return false;
                    reader.setInput(input);
                    return (long) reader.getWidth(0) * reader.getHeight(0) <= 8_000_000 && reader.read(0) != null;
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException invalid) {
            return false;
        }
    }

    @GetMapping
    ResponseEntity<byte[]> download(
            @RequestParam String roomId,
            @RequestParam String messageId,
            @RequestParam(defaultValue = "false") boolean preview) {
        Attachment file = chatSession.inCompany(() -> chatService.download(roomId, messageId));
        if (preview && !file.mediaType().startsWith("image/")) throw new ChatException(ChatException.Code.DENIED);
        var disposition = preview ? ContentDisposition.inline() : ContentDisposition.attachment();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition
                                .filename(file.name(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .contentType(MediaType.parseMediaType(file.mediaType()))
                .body(file.data());
    }

    @ExceptionHandler(ChatException.class)
    ResponseEntity<String> error(ChatException failure) {
        return ResponseEntity.status(
                        switch (failure.code()) {
                            case DENIED -> 403;
                            case REQUEST_CONFLICT -> 409;
                            default -> 400;
                        })
                .body(failure.code().name());
    }
}
