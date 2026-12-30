package com.nowone.web.mvc.spring.exception;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** REST 오류에 대해 공통 실패 봉투와 HTTP 상태를 반환한다. */
public abstract class AbstractGlobalRestExceptionHandler extends AbstractExceptionHandler {

    public AbstractGlobalRestExceptionHandler(CmMessages messageService) {
        super(messageService);
    }

    /** 내부 예외 상세 대신 승인된 공개 문구를 포함한 실패 봉투를 만든다. */
    protected CmmDTO.Response<String> getErrorDTO(HttpServletRequest request, Exception e) {
        CmErrorCode code = CmErrorCode.SERVER_ERROR;
        return new CmmDTO.Response<>(false, code.getErrorId(), publicErrorMessage(code, request));
    }

    @ExceptionHandler({Exception.class})
    public ResponseEntity<?> processException(HttpServletRequest request, Exception e) {
        log(e);

        HttpStatusCode status = resolveErrorStatus(e);
        CmmDTO.Response<String> dto = getErrorDTO(request, e);
        dto.setStatusCode(status.value());

        return ResponseEntity.status(status).body(dto);
    }

    /** 응답 상태와 본문의 상태 코드는 같은 오류 상태를 사용한다. */
    private HttpStatusCode resolveErrorStatus(Exception exception) {
        int status = switch (exception) {
            case ErrorResponse errorResponse -> errorResponse.getStatusCode().value();
            case CmException cmException -> cmException.getStatusCode();
            default -> HttpStatus.INTERNAL_SERVER_ERROR.value();
        };
        return status >= 400 && status <= 599 ? HttpStatusCode.valueOf(status) : HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
