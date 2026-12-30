package com.nowone.web.mvc.upload.controller.abst;

import com.nowone.cm.action.CmActionRegistry;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.LimitedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.List;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * audio, video streaming
 */
public abstract class AbstractFileStreamController extends AbstractFileDownController {

    public AbstractFileStreamController(
            FileUploadService fileUploadService,
            CmActionRegistry<FileDownInfo, InputStream> cmActionRegistry,
            String path,
            String streamingUrl)
            throws IOException {
        super(fileUploadService, cmActionRegistry, path, streamingUrl);
    }

    protected InputStream getInputStream(FileDownInfo fileDownInfo, long start, long end) throws IOException {

        String storageType = fileDownInfo.storageType();

        if ("LOCAL".equalsIgnoreCase(storageType)) {
            InputStream inputStream = Files.newInputStream(resolveLocalPath(fileDownInfo));

            try {
                skipFully(inputStream, start);

                return new LimitedInputStream(inputStream, end - start + 1);

            } catch (IOException | RuntimeException e) {
                try {
                    inputStream.close();
                } catch (IOException ignored) {
                }

                throw e;
            }
        }

        return getStreamAction(storageType).perform(fileDownInfo, start, end);
    }

    /**
     * 이 조합에는 검증된 원본 형식 정보가 없으므로 조회나 스트림 열기 전에 요청을 거부한다.
     *
     * @param fileId 요청한 파일 식별자
     * @param rangeHeader 요청의 바이트 범위
     * @return 검증된 원본 스트림을 제공할 수 없음을 나타내는 응답
     */
    protected ResponseEntity<StreamingResponseBody> streamMedia(String fileId, String rangeHeader) throws IOException {

        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }

    protected RangeInfo resolveRange(String rangeHeader, long fileSize) {

        List<HttpRange> ranges = HttpRange.parseRanges(rangeHeader);

        /*
         * 멀티 Range는 현재 지원하지 않는다.
         *
         * 예:
         * Range: bytes=0-100,200-300
         */
        if (ranges.size() != 1) {
            throw new IllegalArgumentException("단일 Range만 지원합니다.");
        }

        HttpRange range = ranges.get(0);

        long start = range.getRangeStart(fileSize);
        long end = range.getRangeEnd(fileSize);

        if (start < 0 || start >= fileSize || end < start) {

            throw new IllegalArgumentException("유효하지 않은 Range입니다.");
        }

        end = Math.min(end, fileSize - 1);

        return new RangeInfo(start, end);
    }

    protected void skipFully(InputStream inputStream, long byteCount) throws IOException {

        long remaining = byteCount;

        while (remaining > 0) {
            long skipped = inputStream.skip(remaining);

            if (skipped > 0) {
                remaining -= skipped;
                continue;
            }

            if (inputStream.read() == -1) {
                throw new IOException("스트림의 Range 시작 위치를 찾을 수 없습니다.");
            }

            remaining--;
        }
    }

    protected void copyRange(InputStream inputStream, java.io.OutputStream outputStream, long contentLength)
            throws IOException {

        byte[] buffer = new byte[8192];
        long remaining = contentLength;

        while (remaining > 0) {
            int readLength = inputStream.read(buffer, 0, (int) Math.min(buffer.length, remaining));

            if (readLength == -1) {
                break;
            }

            outputStream.write(buffer, 0, readLength);

            remaining -= readLength;
        }

        outputStream.flush();
    }

    // Record
    protected record RangeInfo(long start, long end) {}
}
