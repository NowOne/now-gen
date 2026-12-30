package com.nowone.web.mvc.cm.http.service.abst;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.UuidUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.http.service.HttpParamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.util.WebUtils;

/**
 * Session 및 DB 동시에 저장 및 삭제
 * @author nowone
 *
 */
public abstract class AbstractHttpParamService implements HttpParamService {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected final long cooldownMillis = 5000; // 이시간 지나지 않으면 다시 입력하지 않는다.

    protected boolean isUseCache() {
        return false;
    }

    protected String getCache(String cacheGroupId, String name) {
        return null;
    }

    protected void setCache(String cacheGroupId, String name, String value) {}

    protected void removeCache(String cacheGroupId) {}

    protected void removeCache(String cacheGroupId, String name) {}

    /** 캐시 구현은 저장소 자체의 원자적 삭제·반환을 제공해야 한다. */
    protected String removeCacheAndGet(String cacheGroupId, String name) {
        throw new UnsupportedOperationException("원자적 캐시 삭제·반환 구현이 필요합니다.");
    }

    @Override
    public boolean isExist(HttpServletRequest request) {
        return isExist(request, getGroupId(request));
    }

    @Override
    public boolean isExist(HttpServletRequest request, String cacheGroupId) {
        return isExist(request, cacheGroupId, CmParam.SESSION_HTTP_PARAM_MAP);
    }

    @Override
    public boolean isExist(HttpServletRequest request, String cacheGroupId, String name) {
        return WebUtils.getSessionAttribute(request, name) != null;
    }

    @Override
    public String setGroupId(HttpServletRequest request, String cacheGroupId) {

        HttpSession session = request.getSession();
        synchronized (WebUtils.getSessionMutex(session)) {
            String groupId = cacheGroupId != null ? cacheGroupId : "HP" + UuidUtil.v4ToCBase32();
            session.setAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID, groupId);
            return groupId;
        }
    }

    @Override
    public String getGroupId(HttpServletRequest request) {

        String requestGroupId = request.getParameter(CmParam.PARAM_CM_CACHE_GROUP_ID);
        if (StringCheck.isNotEmpty(requestGroupId)) {
            return requestGroupId;
        }

        HttpSession session = request.getSession();
        String sessionGroupId = (String) session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
        if (sessionGroupId != null) {
            return sessionGroupId;
        }

        synchronized (WebUtils.getSessionMutex(session)) {
            // 첫 조회 이후 다른 요청이 기본 ID를 만들거나 명시적으로 지정했을 수 있다.
            sessionGroupId = (String) session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
            return sessionGroupId != null ? sessionGroupId : setGroupId(request, null);
        }
    }

    @Override
    public void set(HttpServletRequest request, String cacheGroupId, String name, String value) {

        if (value == null) {
            remove(request, cacheGroupId, name);
            return;
        }

        if (name != null) {
            setSessionAttribute(request, name, value);
        }

        if (!isUseCache()) {
            // cache 사용하지 않으면
            return;
        }

        if (cacheGroupId == null || name == null) {
            return;
        }

        // db cache에 저장
        try {
            setCache(cacheGroupId, name, value);
        } catch (Exception e) {
            // loginget 처리가 끝나기 전에 동시에 ajex 같은 방식으로 여러번 동시 실행할 경우
            // primary key violation 에러서 (입력이 batch로 이루어져서 insert query가 동시에 보내짐)
            // 에러시 메세지만 남긴다.
            logger.error(
                    "DefaultHttpParamService.setParamMap webCmCacheService.set:{} error:{}",
                    cacheGroupId,
                    e.getMessage());
        }
    }

    @Override
    public void setMap(HttpServletRequest request, String cacheGroupId, String name, Map<String, String> map) {

        if (name == null || map == null) {
            return;
        }

        setSessionAttribute(request, name, map);

        if (!isUseCache()) {
            // cache 사용하지 않으면
            return;
        }

        if (cacheGroupId == null || name == null || map == null) {
            return;
        }

        // db cache에 저장
        try {

            String value = JsonUtil.objectToString(map);
            setCache(cacheGroupId, name, value);
        } catch (Exception e) {
            // loginget 처리가 끝나기 전에 동시에 ajex 같은 방식으로 여러번 동시 실행할 경우
            // primary key violation 에러서 (입력이 batch로 이루어져서 insert query가 동시에 보내짐)
            // 에러시 메세지만 남긴다.
            logger.error(
                    "DefaultHttpParamService.setParamMap webCmCacheService.set:{} error:{}",
                    cacheGroupId,
                    e.getMessage());
        }
    }

    private void setSessionAttribute(HttpServletRequest request, String name, Object value) {
        HttpSession session = request.getSession();
        // 같은 세션의 삭제·반환과 쓰기를 직렬화하고 캐시 저장은 잠금 밖에서 수행한다.
        synchronized (WebUtils.getSessionMutex(session)) {
            session.setAttribute(name, value);
        }
    }

    @Override
    public String remove(HttpServletRequest request, String cacheGroupId, String name) {
        HttpSession session = request.getSession(false);
        if (name == null) {
            return null;
        }
        if (isUseCache()) {
            try {
                // 영속 저장소만 권위 값이다. null/오류 시 세션 사본으로 복원하지 않는다.
                return cacheGroupId == null ? null : removeCacheAndGet(cacheGroupId, name);
            } finally {
                if (session != null) {
                    synchronized (WebUtils.getSessionMutex(session)) {
                        session.removeAttribute(name);
                    }
                }
            }
        }
        if (session == null) {
            return null;
        }
        synchronized (WebUtils.getSessionMutex(session)) {
            try {
                Object value = session.getAttribute(name);
                return value == null ? null : value instanceof String text ? text : JsonUtil.objectToString(value);
            } finally {
                session.removeAttribute(name);
            }
        }
    }

    @Override
    public String get(HttpServletRequest request, String cacheGroupId, String name) {

        if (name == null) {
            return null;
        }

        Object sessionValue = WebUtils.getSessionAttribute(request, name);
        if (sessionValue != null) {
            return (String) sessionValue;
        }

        if (!isUseCache() || cacheGroupId == null) {
            return null;
        }

        String value = getCache(cacheGroupId, name);
        if (value == null) {
            return null;
        }

        request.getSession().setAttribute(name, value);

        return value;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, String> getMap(HttpServletRequest request, String cacheGroupId, String name) {

        if (name == null) {
            return null;
        }

        Object sessionValue = WebUtils.getSessionAttribute(request, name);
        if (sessionValue != null) {
            return (Map<String, String>) sessionValue;
        }

        if (!isUseCache() || cacheGroupId == null) {
            return null;
        }

        String value = getCache(cacheGroupId, name);
        if (value == null) {
            return null;
        }

        try {
            Map<String, String> map = JsonUtil.toStringMap(value);

            request.getSession().setAttribute(name, map);

            return map;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void setParamMap(HttpServletRequest request, Map<String, String> paramMap) {
        String cacheGroupId = getGroupId(request);

        setParamMap(request, cacheGroupId, paramMap);
    }

    @Override
    public void setParamMap(HttpServletRequest request, String cacheGroupId, Map<String, String> paramMap) {
        setMap(request, cacheGroupId, CmParam.SESSION_HTTP_PARAM_MAP, paramMap);
    }

    @Override
    public void addParamMap(HttpServletRequest request, String key, String value) {
        String cacheGroupId = getGroupId(request);
        addParamMap(request, cacheGroupId, key, value);
    }

    @Override
    public void addParamMap(HttpServletRequest request, String cacheGroupId, String key, String value) {

        if (key == null || value == null) {
            return;
        }

        Map<String, String> paramMap = getParamMap(request, cacheGroupId);

        if (paramMap == null) {
            paramMap = new HashMap<>();
        }

        paramMap.put(key, value);

        setMap(request, cacheGroupId, CmParam.SESSION_HTTP_PARAM_MAP, paramMap);
    }

    @Override
    public Map<String, String> getParamMap(HttpServletRequest request) {
        String cacheGroupId = getGroupId(request);
        return getParamMap(request, cacheGroupId);
    }

    @Override
    public Map<String, String> getParamMap(HttpServletRequest request, String cacheGroupId) {
        return getMap(request, cacheGroupId, CmParam.SESSION_HTTP_PARAM_MAP);
    }

    @Override
    public String getParamMapValue(HttpServletRequest request, String key) {
        String cacheGroupId = getGroupId(request);
        return getParamMapValue(request, cacheGroupId, key);
    }

    @Override
    public String getParamMapValue(HttpServletRequest request, String cacheGroupId, String key) {

        Map<String, String> paramMap = getParamMap(request, cacheGroupId);

        if (paramMap == null) {
            return null;
        }

        return paramMap.get(key);
    }

    @Override
    public Map<String, String> removeParamMap(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String cacheGroupId = session == null ? null : (String) session.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
        if (cacheGroupId == null) {
            // 범용 파라미터의 기존 요청 group 호환성을 유지하되 새 세션/group을 만들지 않는다.
            cacheGroupId = request.getParameter(CmParam.PARAM_CM_CACHE_GROUP_ID);
        }
        return removeParamMap(request, cacheGroupId);
    }

    @Override
    public Map<String, String> removeParamMap(HttpServletRequest request, String cacheGroupId) {
        String value = remove(request, cacheGroupId, CmParam.SESSION_HTTP_PARAM_MAP);
        return value == null ? null : JsonUtil.toStringMap(value);
    }

    @Override
    public void removeParamMapValue(HttpServletRequest request, String key) {
        String cacheGroupId = getGroupId(request);
        removeParamMapValue(request, cacheGroupId, key);
    }

    @Override
    public void removeParamMapValue(HttpServletRequest request, String cacheGroupId, String key) {

        if (key == null) {
            return;
        }

        Map<String, String> paramMap = getParamMap(request, cacheGroupId);

        if (paramMap == null) {
            return;
        }

        if (!paramMap.containsKey(key)) {
            return;
        }

        paramMap.remove(key);

        setParamMap(request, cacheGroupId, paramMap);
    }

    @Override
    public String saveGetParam(HttpServletRequest request) {

        String cacheGroupId = getGroupId(request);

        if (request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP) != null) {
            Long saveTime = (Long) request.getSession().getAttribute(CmParam.SESSION_HTTP_PARAM_MAP_TIME);
            long curTime = DateUtil.currentTime();
            if (saveTime != null && curTime < (saveTime + cooldownMillis)) {
                // 저장 시간이  5초를 지나지 않았으면 다시 입력하지 않는다.
                return cacheGroupId;
            }
        }

        String queryString = request.getQueryString();
        Map<String, String> getMap = new HashMap<>();

        if (StringCheck.isNotEmpty(queryString)) {

            Set<String> getKeys = new HashSet<>();

            Charset queryCharset = StandardCharsets.UTF_8;
            for (String parameter : queryString.split("&")) {
                if (parameter.isEmpty()) {
                    continue;
                }

                int separator = parameter.indexOf('=');
                String encodedName = separator < 0 ? parameter : parameter.substring(0, separator);
                getKeys.add(URLDecoder.decode(encodedName, queryCharset));
            }

            Map<String, String[]> parameterMap = request.getParameterMap();
            for (String key : getKeys) {
                String[] values = parameterMap.get(key);
                if (values != null) {
                    getMap.put(key, values[0]);
                }
            }
        }

        setParamMap(request, cacheGroupId, getMap);

        // 저장시간 , 5초 지나지 않았으면 다시 저장 하지 않기 위해서
        long curTime = DateUtil.currentTime();
        request.getSession().setAttribute(CmParam.SESSION_HTTP_PARAM_MAP_TIME, curTime);

        return cacheGroupId;
    }
}
