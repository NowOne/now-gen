package com.nowone.web.controller.abst;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmService;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.common.dto.AjaxGqlDTO;
import com.nowone.web.mvc.cm.service.CmMessages;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.Serializable;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * ajax를 이용하여 graphql 데이터를 형식을 주고 받을 수 있게 처리
 * grpahql을 요청과 응답의 형식을 동일하게 전달 한다.
 *
 */
public abstract class AbstractAjaxGqlController<D, ID extends Serializable> {

    private final Logger logger = LoggerFactory.getLogger(AbstractAjaxGqlController.class);

    protected final CmMessages messageService;

    protected final ErrorMsgService errorMsgService;

    protected final Class<D> dtoClass;

    public AbstractAjaxGqlController(CmMessages messageService, ErrorMsgService errorMsgService, Class<D> dtoClass) {
        this.messageService = messageService;
        this.errorMsgService = errorMsgService;

        this.dtoClass = dtoClass;
    }

    /**
     * 서비스
     * @return
     */
    protected abstract CmService<D, ID> getService();

    /**
     * 보내온 DTO정보 (각각 이름이 다르다)
     * @param type (add, edit)
     * @param ajaxParam
     * @return
     */
    protected abstract D getInputDTO(String type, AjaxGqlDTO.Param ajaxParam);

    /**
     * id를 dto로 변경
     * @param oid
     * @return
     */
    protected abstract D idToDTO(ID oid);

    /**
     * ajaxParam을 고유아이디로 변경
     * @param oid
     * @return
     */
    protected abstract ID getId(AjaxGqlDTO.Param ajaxParam);

    protected boolean isErrorMsgSimple() {
        return errorMsgService.isSimple();
    }

    protected boolean isErrorMsgSimple(String errorId) {
        return errorMsgService.isSimple(errorId);
    }

    /**
     * 에러 처리
     * @param e
     * @return
     */
    protected AjaxGqlDTO.ErrorResult processError(Exception e, HttpServletRequest request) {

        logger.error(e.getMessage(), e);

        CmException cmException = null;
        if (e instanceof CmException) {
            cmException = (CmException) e;
        } else {
            cmException = new CmException(e);
        }

        String message = messageService.i18n(cmException, request);

        if (!isErrorMsgSimple(cmException.getErrorId())) {
            message = messageService.i18n(CmErrorCode.SERVER_ERROR.getMsgId(), request);
        }

        /*
        if(message != null) {
        	message = Encode.forHtml(message);
        }
        */
        return new AjaxGqlDTO.ErrorResult(cmException, message);
    }

    protected AjaxGqlDTO.Result list(AjaxGqlDTO.Param ajaxParam) {

        SearchParam searchParam = ajaxParam.getSearchParam();

        List<D> list = getService().list(searchParam);

        AjaxGqlDTO.Result result =
                new AjaxGqlDTO.Result(list, list.size(), searchParam.getSize(), searchParam.getPage());

        return result;
    }

    protected AjaxGqlDTO.Result listWithPage(AjaxGqlDTO.Param ajaxParam) {

        SearchParam searchParam = ajaxParam.getSearchParam();

        PageResult<D> pageResult = getService().listWithPage(searchParam);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(
                pageResult.getList(), pageResult.getTotalCount(), pageResult.getSize(), pageResult.getPage());

        return result;
    }

    protected AjaxGqlDTO.Result get(AjaxGqlDTO.Param ajaxParam) {
        ID oid = getId(ajaxParam);

        D item = getService().get(oid);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(item);

        return result;
    }

    protected AjaxGqlDTO.Result add(AjaxGqlDTO.Param ajaxParam) {

        D dto = getInputDTO("add", ajaxParam);

        D savedDTO = getService().add(dto);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(savedDTO);

        return result;
    }

    protected AjaxGqlDTO.Result edit(AjaxGqlDTO.Param ajaxParam) {

        D dto = getInputDTO("edit", ajaxParam);

        D savedDTO = getService().edit(dto);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(savedDTO);

        return result;
    }

    protected AjaxGqlDTO.Result remove(AjaxGqlDTO.Param ajaxParam) {
        ID oid = getId(ajaxParam);

        D dto = idToDTO(oid);

        D item = getService().remove(dto);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(item);

        return result;
    }

    /**
     * operationName을 추가하고 싶으면 자식에서 Override
     * @param ajaxParam
     * @param request
     * @param response
     * @return
     */
    protected AjaxGqlDTO.Result processOperation(
            AjaxGqlDTO.Param ajaxParam, HttpServletRequest request, HttpServletResponse response) {
        String operationName = ajaxParam.getOperationName();

        if (operationName.startsWith("get")) {
            return get(ajaxParam);
        } else if (operationName.startsWith("add")) {
            return add(ajaxParam);
        } else if (operationName.startsWith("edit")) {
            return edit(ajaxParam);
        } else if (operationName.startsWith("remove")) {
            return remove(ajaxParam);
        } else if (operationName.startsWith("list")) {
            return list(ajaxParam);
        }

        throw new UnsupportedClassVersionError(operationName);
    }

    /**
     * 각 operation 처리
     * @param ajaxParam
     * @param request
     * @param response
     * @return
     */
    protected ResponseEntity<AjaxGqlDTO.Result> process(
            AjaxGqlDTO.Param ajaxParam, HttpServletRequest request, HttpServletResponse response) {

        try {
            AjaxGqlDTO.Result result = processOperation(ajaxParam, request, response);

            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            AjaxGqlDTO.ErrorResult errorResult = processError(e, request);

            return new ResponseEntity<>(errorResult, HttpStatus.OK);
        }
    }
}
