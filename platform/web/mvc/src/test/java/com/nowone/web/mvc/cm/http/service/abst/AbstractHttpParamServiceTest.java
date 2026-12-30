package com.nowone.web.mvc.cm.http.service.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.delegatesTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.http.service.impl.DefaultHttpParamService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import java.util.AbstractMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.util.HttpSessionMutexListener;
import org.springframework.web.util.WebUtils;

class AbstractHttpParamServiceTest {

    /** 같은 세션을 감싼 두 요청이 모두 초기값 부재를 관찰해도 하나의 기본 ID를 발급하고 공유한다. */
    @Test
    void concurrentFirstLookupsShareOneSessionGroupId() throws Exception {
        MockHttpSession backing = new MockHttpSession();
        new HttpSessionMutexListener().sessionCreated(new HttpSessionEvent(backing));
        Object mutex = WebUtils.getSessionMutex(backing);
        CountDownLatch firstReads = new CountDownLatch(2);
        MockHttpServletRequest left = initialGroupRequest(backing, mutex, firstReads);
        MockHttpServletRequest right = initialGroupRequest(backing, mutex, firstReads);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> first = executor.submit(() -> new DefaultHttpParamService().getGroupId(left));
            Future<String> second = executor.submit(() -> new DefaultHttpParamService().getGroupId(right));

            String id = first.get(5, TimeUnit.SECONDS);
            assertThat(id).startsWith("HP");
            assertThat(second.get(5, TimeUnit.SECONDS)).isEqualTo(id);
            assertThat(backing.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID)).isEqualTo(id);
        }
    }

    private static MockHttpServletRequest initialGroupRequest(
            MockHttpSession backing, Object mutex, CountDownLatch firstReads) {
        HttpSession wrapper = mock(HttpSession.class, delegatesTo(backing));
        doAnswer(invocation -> {
                    Object snapshot = backing.getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
                    if (snapshot == null && !Thread.holdsLock(mutex)) {
                        firstReads.countDown();
                        await(firstReads);
                    }
                    return snapshot;
                })
                .when(wrapper)
                .getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(wrapper);
        return request;
    }

    /** 요청 파라미터가 있으면 새 세션을 만들지 않고 그 값을 반환하며, 기존 세션 ID 값도 덮어쓰지 않는다. */
    @Test
    void requestGroupTakesPrecedenceWithoutChangingSessionGroup() {
        DefaultHttpParamService service = new DefaultHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter(CmParam.PARAM_CM_CACHE_GROUP_ID, "request-group");

        assertThat(service.getGroupId(request)).isEqualTo("request-group");
        assertThat(request.getSession(false)).isNull();
        service.setGroupId(request, "session-group");
        assertThat(service.getGroupId(request)).isEqualTo("request-group");
        assertThat(request.getSession().getAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID))
                .isEqualTo("session-group");
    }

    /** 명시적으로 지정한 ID는 빈 요청 파라미터보다 우선하고, null로 재설정하면 새 기본 ID를 저장한다. */
    @Test
    void explicitGroupAssignmentReplacesThePreviousDefault() {
        DefaultHttpParamService service = new DefaultHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter(CmParam.PARAM_CM_CACHE_GROUP_ID, "");
        String initial = service.getGroupId(request);

        assertThat(service.setGroupId(request, "assigned")).isEqualTo("assigned");
        assertThat(service.getGroupId(request)).isEqualTo("assigned");
        String replacement = service.setGroupId(request, null);
        assertThat(replacement).startsWith("HP").isNotEqualTo(initial);
        assertThat(service.getGroupId(request)).isEqualTo(replacement);
    }

    /** 세션에 값이 있으면 존재 여부·문자열·맵 조회는 각각 해당 속성을 한 번만 읽고 그 값을 사용한다. */
    @Test
    void readsEachPresentSessionAttributeOnce() {
        DefaultHttpParamService service = new DefaultHttpParamService();
        HttpSession session = mock(HttpSession.class);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        Map<String, String> map = Map.of("version", "first");
        when(session.getAttribute("present")).thenReturn("yes");
        when(session.getAttribute("text")).thenReturn("first", "second");
        when(session.getAttribute("map")).thenReturn(map, Map.of("version", "second"));

        assertThat(service.isExist(request, "group", "present")).isTrue();
        assertThat(service.get(request, "group", "text")).isEqualTo("first");
        assertThat(service.getMap(request, "group", "map")).isSameAs(map);
        verify(session).getAttribute("present");
        verify(session).getAttribute("text");
        verify(session).getAttribute("map");
    }

    /** 빈 요청에서 캐시 미스는 세션을 만들지 않고, 캐시의 문자열과 JSON 맵은 조회 시 세션에 복원한다. */
    @Test
    void createsSessionOnlyWhenRestoringCachedAttributes() {
        InMemoryHttpParamService service = new InMemoryHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.values.put(new CacheKey("group", "text"), "cached");
        service.values.put(new CacheKey("group", "map"), "{\"version\":\"cached\"}");

        assertThat(service.isExist(request, "group", "text")).isFalse();
        assertThat(service.get(request, "group", "missing")).isNull();
        assertThat(service.getMap(request, "group", "missing")).isNull();
        assertThat(request.getSession(false)).isNull();

        assertThat(service.get(request, "group", "text")).isEqualTo("cached");
        assertThat(request.getSession(false).getAttribute("text")).isEqualTo("cached");
        Map<String, String> restored = service.getMap(request, "group", "map");
        assertThat(restored).containsExactlyEntriesOf(Map.of("version", "cached"));
        assertThat(request.getSession(false).getAttribute("map")).isSameAs(restored);
    }

    /** null 이름과 null 맵을 전달해 빈 요청에 세션이 생기지 않고 기존 맵과 캐시 값도 보존되는지 확인한다. */
    @Test
    void ignoresMissingNamesAndNullMaps() {
        InMemoryHttpParamService service = new InMemoryHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        Map<String, String> values = Map.of("key", "value");

        service.set(request, "group", null, "value");
        service.setMap(request, "group", null, values);
        service.setMap(request, "group", "map", null);
        assertThat(request.getSession(false)).isNull();
        assertThat(service.values).isEmpty();

        service.setMap(request, "group", "map", values);
        service.setMap(request, "group", "map", null);
        assertThat(request.getSession(false).getAttribute("map")).isSameAs(values);
        assertThat(JsonUtil.toStringMap(service.values.get(new CacheKey("group", "map"))))
                .isEqualTo(values);
    }

    @Test
    void settingNullRemovesTheCachedValueAndPreventsRestoration() {
        InMemoryHttpParamService inMemoryHttpParamService = new InMemoryHttpParamService();
        HttpSession httpSession = mock(HttpSession.class);
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        when(httpServletRequest.getSession()).thenReturn(httpSession);
        when(httpServletRequest.getSession(false)).thenReturn(httpSession);

        // 영속 캐시에 화면 값이 기록된 상태를 먼저 확인한다.
        inMemoryHttpParamService.set(httpServletRequest, "search", "keyword", "문서");
        assertThat(inMemoryHttpParamService.values).containsEntry(new CacheKey("search", "keyword"), "문서");

        // null 저장은 세션 속성과 캐시 사본을 함께 지워야 한다.
        inMemoryHttpParamService.set(httpServletRequest, "search", "keyword", null);
        verify(httpSession).removeAttribute("keyword");
        assertThat(inMemoryHttpParamService.values).isEmpty();

        // 세션에 값이 없어도 이전 값이 캐시에서 복원되지 않아야 한다.
        assertThat(inMemoryHttpParamService.get(httpServletRequest, "search", "keyword"))
                .isNull();
    }

    private record CacheKey(String groupId, String name) {}

    @Test
    void removesStringAsIsAndSerializesMapBeforeReturningIt() {
        // 문자열은 변환 없이, setMap 값은 JSON으로 반환하며 두 번째 소비는 null이다.
        DefaultHttpParamService service = new DefaultHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.set(request, "group", "text", "{\"raw\":true}");
        assertThat(service.remove(request, "group", "text")).isEqualTo("{\"raw\":true}");
        assertThat(service.remove(request, "group", "text")).isNull();
        Map<String, String> values = Map.of("key", "값");
        service.setMap(request, "group", "map", values);
        assertThat(JsonUtil.toStringMap(service.remove(request, "group", "map")))
                .isEqualTo(values);
        service.setParamMap(request, "group", values);
        assertThat(service.removeParamMap(request, "group")).isEqualTo(values);
        service.setParamMap(request, "group", values);
        request.getSession().setAttribute(CmParam.PARAM_CM_CACHE_GROUP_ID, "group");
        assertThat(service.removeParamMap(request)).isEqualTo(values);
        assertThat(service.removeParamMap(request)).isNull();
    }

    @Test
    void removalNeverCreatesSessionAndNullKeysDoNotReachCache() {
        // 삭제 전용 호출은 세션을 만들지 않으며 null group이어도 로컬 사본은 지운다.
        InMemoryHttpParamService service = new InMemoryHttpParamService();
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThat(service.remove(request, null, null)).isNull();
        assertThat(service.remove(request, "group", "missing")).isNull();
        assertThat(service.removeParamMap(request)).isNull();
        assertThat(request.getSession(false)).isNull();
        request.addParameter(CmParam.PARAM_CM_CACHE_GROUP_ID, "request-group");
        assertThat(service.removeParamMap(request)).isNull();
        assertThat(request.getSession(false)).isNull();
        request.getSession().setAttribute("text", "local");
        assertThat(service.remove(request, null, "text")).isNull();
        assertThat(request.getSession().getAttribute("text")).isNull();
        assertThat(service.values).isEmpty();
    }

    @Test
    void unknownCacheMustProvideAtomicHookAndStillClearsLocalCopy() {
        // 미지원 캐시를 get+remove로 추정 구현하지 않고 실패 시에도 세션 사본을 폐기한다.
        AbstractHttpParamService service = new AbstractHttpParamService() {
            @Override
            protected boolean isUseCache() {
                return true;
            }
        };
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute("text", "local");
        assertThatThrownBy(() -> service.remove(request, "group", "text"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(request.getSession().getAttribute("text")).isNull();
    }

    @Test
    void sharedBackingWrappersAndDifferentAdaptersConsumeExactlyOnce() throws Exception {
        // listener가 게시한 동일 mutex를 공유하는 wrapper 두 개에서도 한 소비자만 값을 받는다.
        MockHttpSession backing = new MockHttpSession();
        new HttpSessionMutexListener().sessionCreated(new HttpSessionEvent(backing));
        backing.setAttribute("flow", Map.of("state", "server-state"));
        HttpSession first = mock(HttpSession.class, delegatesTo(backing));
        HttpSession second = mock(HttpSession.class, delegatesTo(backing));
        HttpServletRequest a = mock(HttpServletRequest.class);
        HttpServletRequest b = mock(HttpServletRequest.class);
        when(a.getSession(false)).thenReturn(first);
        when(b.getSession(false)).thenReturn(second);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> x = executor.submit(() -> take(a, ready, go));
            Future<String> y = executor.submit(() -> take(b, ready, go));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            go.countDown();
            String left = x.get(5, TimeUnit.SECONDS);
            String right = y.get(5, TimeUnit.SECONDS);
            assertThat((left == null ? 0 : 1) + (right == null ? 0 : 1)).isEqualTo(1);
            assertThat(JsonUtil.toStringMap(left == null ? right : left)).containsEntry("state", "server-state");
            assertThat(backing.getAttribute("flow")).isNull();
        } finally {
            go.countDown();
        }
    }

    private String take(HttpServletRequest request, CountDownLatch ready, CountDownLatch go) throws Exception {
        ready.countDown();
        if (!go.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("동시 소비 시작 대기 실패");
        }
        return new DefaultHttpParamService().remove(request, "group", "flow");
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void publicationWaitsForOldValueSerializationAndSurvivesRemoval(boolean publishMap) throws Exception {
        // 구 Map 직렬화를 멈춘 동안 String/Map 게시가 같은 listener mutex를 기다리는지 확인한다.
        MockHttpSession backing = new MockHttpSession();
        new HttpSessionMutexListener().sessionCreated(new HttpSessionEvent(backing));
        Object mutex = WebUtils.getSessionMutex(backing);
        CountDownLatch serializing = new CountDownLatch(1);
        CountDownLatch finishSerialization = new CountDownLatch(1);
        CountDownLatch publisherReachedMutex = new CountDownLatch(1);
        Map<String, String> oldValue = new BlockingSerializationMap(serializing, finishSerialization);
        backing.setAttribute("flow", oldValue);
        HttpSession consumer = mock(HttpSession.class, delegatesTo(backing));
        HttpSession publisher = mock(HttpSession.class, delegatesTo(backing));
        when(publisher.getAttribute(WebUtils.SESSION_MUTEX_ATTRIBUTE)).thenAnswer(invocation -> {
            publisherReachedMutex.countDown();
            return mutex;
        });
        doAnswer(invocation -> {
                    assertThat(Thread.holdsLock(mutex)).isTrue();
                    backing.setAttribute(invocation.getArgument(0), invocation.getArgument(1));
                    return null;
                })
                .when(publisher)
                .setAttribute(eq("flow"), any());
        HttpServletRequest removeRequest = mock(HttpServletRequest.class);
        HttpServletRequest setRequest = mock(HttpServletRequest.class);
        when(removeRequest.getSession(false)).thenReturn(consumer);
        when(setRequest.getSession()).thenReturn(publisher);
        DefaultHttpParamService service = new DefaultHttpParamService();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<String> removed = executor.submit(() -> service.remove(removeRequest, "group", "flow"));
            await(serializing);
            Future<?> published = executor.submit(() -> {
                if (publishMap) {
                    service.setMap(setRequest, "group", "flow", Map.of("version", "new"));
                } else {
                    service.set(setRequest, "group", "flow", "new");
                }
            });
            try {
                await(publisherReachedMutex);
                assertThat(published.isDone()).isFalse();
                assertThat(backing.getAttribute("flow")).isSameAs(oldValue);
            } finally {
                finishSerialization.countDown();
            }
            assertThat(JsonUtil.toStringMap(removed.get(5, TimeUnit.SECONDS))).containsEntry("version", "old");
            published.get(5, TimeUnit.SECONDS);
            assertThat(backing.getAttribute("flow")).isEqualTo(publishMap ? Map.of("version", "new") : "new");
        } finally {
            finishSerialization.countDown();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("결정적 동시 실행 경계 대기 실패");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("동시 실행 대기 중 인터럽트", e);
        }
    }

    private static final class BlockingSerializationMap extends AbstractMap<String, String> {
        private final CountDownLatch serializing;
        private final CountDownLatch finishSerialization;

        private BlockingSerializationMap(CountDownLatch serializing, CountDownLatch finishSerialization) {
            this.serializing = serializing;
            this.finishSerialization = finishSerialization;
        }

        @Override
        public Set<Entry<String, String>> entrySet() {
            serializing.countDown();
            await(finishSerialization);
            return Map.of("version", "old").entrySet();
        }
    }

    private static final class InMemoryHttpParamService extends AbstractHttpParamService {
        private final Map<CacheKey, String> values = new HashMap<>();

        @Override
        protected boolean isUseCache() {
            return true;
        }

        @Override
        protected String getCache(String cacheGroupId, String name) {
            return values.get(new CacheKey(cacheGroupId, name));
        }

        @Override
        protected void setCache(String cacheGroupId, String name, String value) {
            values.put(new CacheKey(cacheGroupId, name), value);
        }

        @Override
        protected String removeCacheAndGet(String cacheGroupId, String name) {
            return values.remove(new CacheKey(cacheGroupId, name));
        }
    }
}
