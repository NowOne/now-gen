package com.nowone.cm.sns.service.abst;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.OauthSnsAuthService;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public abstract class AbstractSnsAuthService implements OauthSnsAuthService {

    /**
     * SNS 경계 실패를 한 번만 감싼다. stage에는 요청값이 아닌 고정 내부 문자열만 전달한다.
     * 원래 기술 원인은 비공개 필드에만 보존하고 일반 cause·suppressed 체인에는 연결하지 않는다.
     * 따라서 자동 로그·printStackTrace에는 원격 응답이나 인증값이 아닌 단계·원인 타입·스택만 노출된다.
     */
    protected final CmException snsFailure(String stage, Throwable cause) {
        if (cause instanceof CmException cmException
                && cmException.getErrorId() != null
                && cmException.getErrorId().startsWith("SNS_")) {
            return cmException;
        }
        return new CmException(CmErrorCode.SNS_FAILED, new SanitizedSnsCause(stage, cause));
    }

    /**
     * 원본은 실행 중 비공개 참조로만 보존한다. getter·cause 연결·suppressed 복사·직렬화는
     * 제공하지 않으며 원본 메시지·toString을 자동 진단 출력에 사용하지 않는다.
     */
    private static final class SanitizedSnsCause extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient Throwable originalCause;

        private SanitizedSnsCause(String stage, Throwable cause) {
            super(
                    stage + " ["
                            + Objects.requireNonNull(cause, "cause").getClass().getName() + "]",
                    null,
                    false,
                    true);
            this.originalCause = cause;
            setStackTrace(cause.getStackTrace());
        }
    }

    protected Map<String, Object> covertToObjectMap(Map<String, String> strMap) {
        if (strMap == null) {
            return null;
        }

        Map<String, Object> returnMap = new HashMap<>();

        for (Map.Entry<String, String> entry : strMap.entrySet()) {
            returnMap.put(entry.getKey(), entry.getValue());
        }

        return returnMap;
    }

    protected Map<String, String> covertToStringMap(Map<String, Object> objectMap) {
        if (objectMap == null) {
            return null;
        }

        Map<String, String> returnMap = new HashMap<>();

        for (Map.Entry<String, Object> entry : objectMap.entrySet()) {
            returnMap.put(entry.getKey(), entry.getValue().toString());
        }

        return returnMap;
    }

    /**
     * token 가져올때 요청 변수
     * @param code
     * @param state
     * @return
     */
    protected Map<String, String> getTokenParamMap(String code, String state) {
        return Map.of();
    }

    /**
     * token 가져올때 header 변수
     * @param code
     * @param state
     * @return
     */
    protected Map<String, String> getTokenHeaderMap(String code, String state) {
        return Map.of();
    }

    /**
     * 사용자 정보 가져올때 요청 변수
     * @param code
     * @param state
     * @return
     */
    protected Map<String, String> getUserInfoParamMap(Map<String, Object> tokenInfoMap) {
        return Map.of();
    }

    /**
     * 사용자 정보 가져올때 header 변수
     * @param code
     * @param state
     * @return
     */
    protected Map<String, String> getUserInfoHeaderMap(String code, String state) {
        return Map.of();
    }

    /*
    protected CmAlkUserDTO convertToSnsUserDTO(UserInfo userInfo, SnsUserInfo snsUserInfo) {
    	CmAlkUserDTO dto = CmAlkUserDTO.builder()
    			.alkType(CommonConst.USER_AUTH_TYPE_SNS)
    			.alkSite(getSnsSite())
    			.alkId(snsUserInfo.getId())
    			.userOid(userInfo.getOid())
    			.userId(userInfo.getUserId())
    			.build();

    	return dto;
    }
    */

}
