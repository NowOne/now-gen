package com.nowone.web.mvc.cm.http.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * HTTP 파라미터를 세션 및 cache에 저장
 * Resource(name="${bean.param.param.service:defaultParamHttpService}")
 */
public interface HttpParamService {

    /**
     * 비어 있지 않은 요청 파라미터 cm_cg_id를 우선 반환한다. 요청에 ID가 없으면
     * 세션에 저장된 ID를 사용하며, 첫 조회에서는 HP로 시작하는 기본 ID를 생성해 저장한다.
     * @param request 현재 요청
     * @return 요청 또는 세션의 캐시 그룹 ID
     */
    String getGroupId(HttpServletRequest request);

    /**
     * 세션의 캐시 그룹 ID를 교체한다. groupId가 null이면 새 기본 ID를 발급한다.
     * @param request 현재 요청
     * @param groupId 저장할 그룹 ID
     * @return 세션에 저장한 그룹 ID
     */
    String setGroupId(HttpServletRequest request, String groupId);

    /**
     * http paramMap 있은지 여부
     * @param request
     * @return
     */
    boolean isExist(HttpServletRequest request);

    /**
     * http paramMap 있은지 여부
     * @param request
     * @param cacheGroupId
     * @return
     */
    boolean isExist(HttpServletRequest request, String cacheGroupId);

    /**
     * http paramMap 있은지 여부
     * @param request
     * @param cacheGroupId
     * @param name
     * @return
     */
    boolean isExist(HttpServletRequest request, String cacheGroupId, String name);

    /**
     * HTTP 파라미터 값을 저장한다. {@code value}가 {@code null}이면 동일한 항목을 {@link #remove}로 삭제한다.
     * @param request 현재 HTTP 요청
     * @param cacheGroupId 캐시 그룹 식별자
     * @param name 파라미터 이름
     * @param value 저장할 값. 삭제할 때는 {@code null}
     */
    void set(HttpServletRequest request, String cacheGroupId, String name, String value);

    /**
     *http Map을 저장 한다.
     * @param request
     * @param cacheGroupId
     * @param name
     * @param value
     */
    void setMap(HttpServletRequest request, String cacheGroupId, String name, Map<String, String> map);

    /**
     * 원자적으로 삭제하고 저장된 문자열(맵은 JSON)을 반환한다. 없으면 null이다.
     * 로컬 세션 잠금은 HttpSessionMutexListener 등록 시 wrapper 간 공유되며 분산 잠금은 아니다.
     * @param request
     * @param cacheGroupId
     * @param name
     */
    String remove(HttpServletRequest request, String cacheGroupId, String name);

    /**
     * 문자열 값을 돌려준다.
     * @param request
     * @param cacheGroupId
     * @param name
     * @return
     */
    String get(HttpServletRequest request, String cacheGroupId, String name);

    /**
     * Map<String, String> 형식을 돌려준다.
     * @param request
     * @param cacheGroupId
     * @param name
     * @return
     */
    Map<String, String> getMap(HttpServletRequest request, String cacheGroupId, String name);

    /**
     * http paramMap을 저장 한다.
     * @param request
     * @param paramMap
     */
    void setParamMap(HttpServletRequest request, Map<String, String> paramMap);

    /**
     * http paramMap을 저장 한다.
     * @param request
     * @param cacheGroupId
     * @param paramMap
     */
    void setParamMap(HttpServletRequest request, String cacheGroupId, Map<String, String> paramMap);

    /**
     * http paramMap에 key value을 추가한다.
     * @param request
     * @param key
     * @param value
     */
    void addParamMap(HttpServletRequest request, String key, String value);

    /**
     * http paramMap에 key value을 추가한다.
     * @param request
     * @param cacheGroupId
     * @param key
     * @param value
     */
    void addParamMap(HttpServletRequest request, String cacheGroupId, String key, String value);

    /**
     * http paramMap를 가져온다.
     * @param request
     * @return
     */
    Map<String, String> getParamMap(HttpServletRequest request);

    /**
     * http paramMap를 가져온다.
     * @param request
     * @param cacheGroupId
     * @return
     */
    Map<String, String> getParamMap(HttpServletRequest request, String cacheGroupId);

    /**
     * http paramMap의 key를 통해서 값을 가져온다.
     * @param request
     * @param key
     * @return
     */
    String getParamMapValue(HttpServletRequest request, String key);

    /**
     *
     * @param request
     * @param cacheGroupId
     * @param key
     * @return
     */
    String getParamMapValue(HttpServletRequest request, String cacheGroupId, String key);

    /**
     * http paramMap를 삭제하고 삭제된 맵을 반환한다. 새 세션을 만들지 않는다.
     * @param request
     */
    Map<String, String> removeParamMap(HttpServletRequest request);

    /**
     * http paramMap를 삭제하고 삭제된 맵을 반환한다.
     * @param request
     * @param cacheGroupId
     */
    Map<String, String> removeParamMap(HttpServletRequest request, String cacheGroupId);

    /**
     * http paramMap에 값을 삭제 한다.
     * @param request
     * @param key
     */
    public void removeParamMapValue(HttpServletRequest request, String key);

    /**
     * http paramMap에 값을 삭제 한다.
     * @param request
     * @param cacheGroupId
     * @param key
     */
    void removeParamMapValue(HttpServletRequest request, String cacheGroupId, String key);

    /**
     * GET parametera만 Map으로 저장하고 groupId를 돌려준다.
     * @param request
     */
    String saveGetParam(HttpServletRequest request);
}
