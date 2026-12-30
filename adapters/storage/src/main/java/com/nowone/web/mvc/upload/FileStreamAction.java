package com.nowone.web.mvc.upload;

import com.nowone.cm.action.CmAction;
import java.io.IOException;
import java.io.InputStream;

public interface FileStreamAction extends CmAction<FileDownInfo, InputStream> {

    /**
     * 지정된 구간의 스트림.
     *
     * @param start 시작 위치, 포함
     * @param end 종료 위치, 포함
     */
    default InputStream perform(FileDownInfo fileDownInfo, long start, long end) throws IOException {

        InputStream inputStream = perform(fileDownInfo);

        try {
            skipFully(inputStream, start);

            long contentLength = end - start + 1;

            return new LimitedInputStream(inputStream, contentLength);

        } catch (IOException | RuntimeException e) {
            try {
                inputStream.close();
            } catch (IOException ignored) {
            }

            throw e;
        }
    }

    private static void skipFully(InputStream inputStream, long byteCount) throws IOException {

        long remaining = byteCount;

        while (remaining > 0) {
            long skipped = inputStream.skip(remaining);

            if (skipped > 0) {
                remaining -= skipped;
                continue;
            }

            if (inputStream.read() == -1) {
                throw new IOException("스트림의 시작 위치를 찾을 수 없습니다.");
            }

            remaining--;
        }
    }
}
