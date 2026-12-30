package com.nowone.cm.service.abst;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.service.ErrorMsgService;
import com.nowone.cm.util.StringCheck;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Value;

public abstract class AbstractErrorMsgService implements ErrorMsgService {

    protected final String loginErrorMsgType;

    // simple에서 제외할 에러 코드
    // USER_NOT_FOUND, USER_LOCK, ddbc ....
    protected final String simpleTypeExcludes;

    protected final String throwErrorCodes;

    protected Set<String> excludesList;

    protected Set<String> throwErrorCodeList;

    protected final boolean isSimpleMode;

    public AbstractErrorMsgService(
            @Value("${login.error.msg.type:SIMPLE}") String loginErrorMsgType,
            @Value("${login.error.simple.type.excludes:}") String simpleTypeExcludes,
            @Value("#{environment['login.throw.error.codes'] ?: ''}") String throwErrorCodes) {
        this.loginErrorMsgType = loginErrorMsgType;
        this.simpleTypeExcludes = simpleTypeExcludes;
        this.throwErrorCodes = throwErrorCodes;

        // 생성자 시점에 리스트 변환 및 불변 처리
        this.excludesList = parseToSet(simpleTypeExcludes);
        this.throwErrorCodeList = parseThrowErrorCodes(throwErrorCodes);

        this.isSimpleMode = CmConst.ErrorMsgType.SIMPLE.equalsIgnoreCase(loginErrorMsgType);
    }

    protected Set<String> parseToSet(String csv) {
        if (StringCheck.isEmpty(csv)) {
            return Set.of();
        }
        return Stream.of(csv.trim().replace(" ", "").split(","))
                .filter(StringCheck::isNotEmpty)
                .collect(Collectors.toUnmodifiableSet());
    }

    protected Set<String> parseThrowErrorCodes(String csv) {
        Set<String> set = parseToSet(csv);
        if (set.isEmpty()) {
            return Set.of(
                    "CLIENT_NOT_EXISTED",
                    "CLIENT_INVALID",
                    "USER_ACCOUNT_IS_SLEEPER",
                    "USER_ACCOUNT_IS_LOCKED",
                    "CLIENT_USER_NOT_ALLOWED");
        }
        return set;
    }

    /**
     * simple 에서 제외 시킬 Error 여부
     * @param errorId
     * @return
     */
    protected boolean isSimpleExclude(String errorId) {
        if (errorId == null) {
            return false;
        }

        return excludesList.contains(errorId);
    }

    @Override
    public boolean isSimple() {
        return isSimpleMode;
    }

    @Override
    public boolean isSimple(String errorId) {
        return isSimple(errorId, null);
    }

    @Override
    public boolean isSimple(String errorId, Map<String, Object> dataMap) {
        if (errorId == null) {
            return true;
        }

        errorId = errorId.trim();

        if (CmErrorCode.USER_ACCOUNT_IS_LOCKED.isEqual(errorId)
                || CmErrorCode.USER_ACCOUNT_IS_SLEEPER.isEqual(errorId)
                || isSimpleExclude(errorId)) {

            // user locked 이면
            return false;
        }

        return isSimple();
    }

    @Override
    public boolean isThrow(String errorId) {
        return containsErrorCode(errorId);
    }

    protected boolean containsErrorCode(String errorId) {
        if (StringCheck.isEmpty(errorId)) {
            return false;
        }

        return throwErrorCodeList.contains(errorId);
    }
}
