package com.nowone.web.mvc.upload;

/**
 * 파일 정보를 저장한다.
 */
public interface FileUploadService {

    /**
     * 파일을 업로드 한다.
     * @param multipartFile
     * @param fileOid
     * @return
     */
    FileInfo uploadFile(FileUploadInfo fileUploadInfo);

    /**
     * 승인된 삭제 식별자로 원본의 물리 삭제와 메타데이터 삭제를 완료한다.
     *
     * <p>먼저 기존 삭제 ID의 권한과 저장 대상을 확인한다. 접근을 차단하는 메타데이터 상태를 확정하고
     * 물리 삭제가 끝날 때까지 재시도에 필요한 저장 경로를 보존한다. 확인된 물리 대상이 이미 없는 경우에는
     * 재시도를 완료할 수 있으나 권한·경로·I/O 오류는 성공으로 바꾸지 않는다.
     * 호출자는 물리 파일을 다시 삭제하지 않는다.</p>
     *
     * @param itemOid 기존 삭제 대상 식별자
     * @return 삭제를 완료한 동일 식별자의 파일 정보, {@code null}이 아님
     * @throws java.io.UncheckedIOException 확인·삭제 과정의 I/O 실패, 원인을 보존함
     */
    FileInfo removeFile(String itemOid);

    /** 응답 유실·전송 중단에 대비해 아직 저장되지 않았을 수도 있는 임시 첨부 ID를 취소한다. */
    default FileInfo cancelAttach(String fileOid, String itemOid) {
        throw new UnsupportedOperationException("임시 첨부 취소 예약을 지원하지 않습니다.");
    }

    /**
     * 파일 ID로 다운로드 가능한 파일 정보를 조회한다.
     *
     * @param fileOid 파일 식별 ID
     * @return 파일 리소스 정보
     */
    FileDownInfo getFileDownInfo(String fileOid);

    /** 버전 번호와 시점 중 하나를 지정한다. 미지원 저장소는 최신본으로 대체하지 않는다. */
    default FileDownInfo revision(String fileOid, Integer version, Long at) {
        return null;
    }

    /**
     * 파일 ID로 다운로드 가능한 파일 정보를 조회한다.
     *
     * @param itemOid 파일 식별 ID
     * @return 파일 리소스 정보
     */
    FileDownInfo getAttachDownInfo(String itemOid);

    /**
     * 첨부 파일을 업로드 한다.
     * @param multipartFile
     * @param fileOid
     * @return
     */
    FileInfo uploadAttach(FileUploadInfo fileUploadInfo);
}
