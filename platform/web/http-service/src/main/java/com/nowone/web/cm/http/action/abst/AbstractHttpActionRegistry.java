package com.nowone.web.cm.http.action.abst;

import com.nowone.web.cm.http.action.HttpActionRegistry;
import java.util.Collections;
import java.util.Map;
import org.springframework.validation.Validator;

/**
 * HttpActionRegistry의 기본 골격 구현.
 * <p>URL ↔ Action 이름 매핑과 Action ↔ Validator 매핑을 보관하며,
 * Thread-safe한 불변 Map을 내부에 보관한다.</p>
 *
 * <p>서브클래스는 도메인별 추가 조회 메서드(예: 액션 인스턴스 직접 조회)를
 * 구현할 수 있다.</p>
 */
public abstract class AbstractHttpActionRegistry implements HttpActionRegistry {

    protected final Map<String, String> urlMapping; // url을 bean 이름으로 변경

    protected final Map<String, Validator> validatorMap;

    public AbstractHttpActionRegistry(Map<String, String> urlMapping, Map<String, Validator> validatorMap) {
        this.urlMapping = (urlMapping != null) ? Map.copyOf(urlMapping) : Collections.emptyMap();
        this.validatorMap = (validatorMap != null) ? Map.copyOf(validatorMap) : Collections.emptyMap();
    }

    @Override
    public String getActionName(String name) {
        return urlMapping.getOrDefault(name, name);
    }

    @Override
    public Validator getValidator(String name, Validator defaultValidator) {
        return validatorMap.getOrDefault(name, defaultValidator);
    }
}
