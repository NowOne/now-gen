package com.nowone.web.mvc.upload;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** 명시적으로 요청한 UTF-8 일반 문서 한 건을 RTF로 제공한다. 중간 파일을 쓰지 않는다. */
@Service
@Profile("document-rtf")
public class RtfDocumentConverter implements DocumentConverter {
    private static final int LIMIT = 1024 * 1024;

    @Override
    public Result convert(String name, InputStream source) throws IOException {
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".txt")) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
        byte[] bytes = source.readNBytes(LIMIT + 1);
        if (bytes.length > LIMIT) throw new ResponseStatusException(HttpStatus.valueOf(413));
        String text;
        try {
            text = StandardCharsets.UTF_8
                    .newDecoder()
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
                    .replace("\r\n", "\n")
                    .replace('\r', '\n');
        } catch (CharacterCodingException invalid) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UTF-8 문서만 변환할 수 있습니다.", invalid);
        }
        StringBuilder rtf = new StringBuilder("{\\rtf1\\ansi\\uc1 ");
        for (int i = 0; i < text.length(); i++) {
            char current = text.charAt(i);
            switch (current) {
                case '\n' -> rtf.append("\\par ");
                case '\t' -> rtf.append("\\tab ");
                case '\\', '{', '}' -> rtf.append('\\').append(current);
                default -> {
                    if (current < 32 || current > 126)
                        rtf.append("\\u").append((short) current).append('?');
                    else rtf.append(current);
                }
            }
        }
        return new Result(
                name.substring(0, name.length() - 4) + ".rtf",
                "application/rtf",
                rtf.append('}').toString().getBytes(StandardCharsets.US_ASCII));
    }
}
