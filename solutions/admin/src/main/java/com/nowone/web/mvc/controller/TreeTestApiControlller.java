package com.nowone.web.mvc.controller;

import com.google.gson.reflect.TypeToken;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.common.dto.AjaxGqlDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Type;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TreeTestApiControlller {

    private Type listMapStringType = new TypeToken<List<Map<String, String>>>() {}.getType();

    private List<Map<String, Object>> list;

    public TreeTestApiControlller() {
        String testData = "["
                + "        { \"oid\" : \"S1\", \"parentOid\" : \"\", \"name\" : \"SI 사업부\",  \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,  \"icon\" : \"fa fa-file\"}, \n"
                + "        { \"oid\" : \"S2\", \"parentOid\" : \"\", \"name\" : \"솔루션 사업부\",\"useYn\" =\"Y\", \"insertTime\"= 1752277689993, \"icon\" : \"glyphicon glyphicon-home\"  },\n"
                + "        { \"oid\" : \"S3\", \"parentOid\" : \"\", \"name\" : \"AI 사업부\", \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-home\"  },\n"
                + "        { \"oid\" : \"S11\", \"parentOid\" : \"S1\", \"name\" : \"공공SI\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\"},\n"
                + "        { \"oid\" : \"S12\", \"parentOid\" : \"S1\", \"name\" : \"일반SI\", \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\" },\n"
                + "        { \"oid\" : \"S21\", \"parentOid\" : \"S2\", \"name\" : \"그룹웨어\" ,\"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\" },\n"
                + "        { \"oid\" : \"S22\", \"parentOid\" : \"S2\", \"name\" : \"MES\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\"},\n"
                + "        { \"oid\" : \"S23\", \"parentOid\" : \"S2\", \"name\" : \"ERP\", \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\" },\n"
                + "        { \"oid\" : \"S31\", \"parentOid\" : \"S3\", \"name\" : \"이미지처리\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\"},\n"
                + "        { \"oid\" : \"S32\", \"parentOid\" : \"S3\", \"name\" : \"음성처리\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\"},\n"
                + "        { \"oid\" : \"S33\", \"parentOid\" : \"S3\", \"name\" : \"자연어처리\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\" : \"glyphicon glyphicon-picture\"},\n"
                + "        { \"oid\" : \"J01\", \"parentOid\" : \"S11\", \"name\" : \"송불곰\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\" },\n"
                + "        { \"oid\" : \"J02\", \"parentOid\" : \"S31\", \"name\" : \"강사자\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\"},\n"
                + "        { \"oid\" : \"J03\", \"parentOid\" : \"S22\", \"name\" : \"송호랑\", \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\" },\n"
                + "        { \"oid\" : \"J04\", \"parentOid\" : \"S32\", \"name\" : \"이늑대\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\"},\n"
                + "        { \"oid\" : \"J05\", \"parentOid\" : \"S33\", \"name\" : \"감여우\", \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\" },\n"
                + "        { \"oid\" : \"J06\", \"parentOid\" : \"S12\", \"name\" : \"공수달\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\"},\n"
                + "        { \"oid\" : \"J07\", \"parentOid\" : \"S23\", \"name\" : \"황악어\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\"},\n"
                + "        { \"oid\" : \"J08\", \"parentOid\" : \"S22\", \"name\" : \"홍문어\" , \"useYn\" =\"Y\", \"insertTime\"= 1752277689993,\"icon\": \"glyphicon glyphicon-user\"}\n"
                + "    ]";

        list = JsonUtil.stringToType(testData, listMapStringType);
    }

    /**
     * 에러 처리
     * @param e
     * @return
     */
    protected AjaxGqlDTO.ErrorResult processError(Exception e) {

        if (e instanceof CmException) {
            CmException cmException = (CmException) e;

            return new AjaxGqlDTO.ErrorResult(cmException);
        }

        CmException ex = CmException.builder()
                .cause(e)
                .message(e.getMessage())
                .errorCode(CmErrorCode.SERVER_ERROR)
                .build();

        return new AjaxGqlDTO.ErrorResult(ex);
    }

    /**
     * GPKI를 정보를 등록한다.
     * @param request
     * @param response
     * @return
     */
    @PostMapping(value = "${url.tree.test:/api/tree/test}")
    public ResponseEntity<AjaxGqlDTO.Result> register(
            @RequestBody AjaxGqlDTO.Param ajaxParam, HttpServletRequest request, HttpServletResponse response) {
        // AjaxGqlDTO.Param ajaxParam = JsonUtil.stringToObject(body, AjaxGqlDTO.Param.class);

        try {
            String operationName = ajaxParam.getOperationName();

            if (operationName.startsWith("get")) {
                return get(ajaxParam);
            } else if (operationName.startsWith("add")) {
                return add(ajaxParam);
            } else if (operationName.startsWith("edit")) {
                return edit(ajaxParam);
            } else if (operationName.startsWith("changedParent")) {
                return changedParent(ajaxParam);
            } else if (operationName.startsWith("remove")) {
                return remove(ajaxParam);
            } else if (operationName.startsWith("list")) {
                return list(ajaxParam);
            }

            return list(ajaxParam);

        } catch (Exception e) {
            AjaxGqlDTO.ErrorResult errorResult = processError(e);

            return new ResponseEntity<>(errorResult, HttpStatus.OK);
        }
    }

    protected ResponseEntity<AjaxGqlDTO.Result> list(AjaxGqlDTO.Param ajaxParam) {

        SearchParam searchParam = ajaxParam.getSearchParam();

        AjaxGqlDTO.Result result =
                new AjaxGqlDTO.Result(list, list.size(), searchParam.getSize(), searchParam.getPage());

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected ResponseEntity<AjaxGqlDTO.Result> get(AjaxGqlDTO.Param ajaxParam) {

        String oid = ajaxParam.getString("oid");

        Map<String, Object> item = getItem(oid);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(item);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected ResponseEntity<AjaxGqlDTO.Result> add(AjaxGqlDTO.Param ajaxParam) {

        Map<String, Object> inputMap = ajaxParam.getMap("input");

        list.add(inputMap);

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(inputMap);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected ResponseEntity<AjaxGqlDTO.Result> edit(AjaxGqlDTO.Param ajaxParam) {

        Map<String, Object> inputMap = ajaxParam.getMap("input");

        String oid = (String) inputMap.get("oid");

        Map<String, Object> item = getItem(oid);

        item.put("name", inputMap.get("name"));
        item.put("parentOid", inputMap.get("parentOid"));

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(inputMap);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected ResponseEntity<AjaxGqlDTO.Result> changedParent(AjaxGqlDTO.Param ajaxParam) {

        Map<String, Object> inputMap = ajaxParam.getMap("input");

        String oid = (String) inputMap.get("oid");

        Map<String, Object> item = getItem(oid);

        item.put("parentOid", inputMap.get("parentOid"));

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(item);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected ResponseEntity<AjaxGqlDTO.Result> remove(AjaxGqlDTO.Param ajaxParam) {

        String oid = ajaxParam.getString("oid");

        Map<String, Object> item = null;

        Iterator<Map<String, Object>> it = list.iterator();
        while (it.hasNext()) {
            Map<String, Object> value = it.next();
            if (oid.equals(value.get("oid"))) {
                item = value;
                it.remove();
            }
        }

        AjaxGqlDTO.Result result = new AjaxGqlDTO.Result(item);

        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    protected Map<String, Object> getItem(String oid) {

        for (Map<String, Object> item : list) {
            if (oid.equals(item.get("oid"))) {

                return item;
            }
        }

        return null;
    }
}
