/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 */

package com.nowone.cms.cmm.util;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scene 콘텐츠({@code cnt_type='SCENE'}) 리비전 본문 JSON 검증기.
 *
 * <p>{@code id} 는 정의 내 식별자, {@code ref} 는 지정된 종류의
 * Registry/정의 참조, {@code type} 은 등록된 구현 선택자, {@code version} 은 참조 계약 버전이다.
 * 같은 Scene 안의 ID 는 종류별 이름 공간을 가지며 같은 종류 안에서는 유일해야 한다.</p>
 *
 * <p>두 검증 수준을 제공한다.</p>
 * <ul>
 *   <li><strong>작성용({@link #validateAuthoring(String)})</strong> — JSON 구조·{@code schemaVersion}·
 *       {@code id} 계약, 알 수 없는 필드 거부, Object/Asset/Window/Behavior ID 유일성(종류별 이름 공간)을
 *       검사한다. 필수 컬렉션이나 필드가 비어 있는 <strong>불완전 초안은 허용</strong>한다. 하드 구조
 *       오류(문법·타입·중복·알 수 없는 필드)만 거부한다.</li>
 *   <li><strong>실행용({@link #validateRuntime(String)})</strong> — 작성용 검사에 더해 필수 속성
 *       ({@code name}·{@code scene}·world/viewport/projection 등), {@code ref/type/version} 참조 계약
 *       (visual.asset → assets, behavior.ref → behaviors, 이벤트 target → windows), 허용 조합
 *       (image visual 의 asset 필수, grid layout 의 columns/rows 필수, Object 는 preset 또는
 *       컴포넌트 1개 이상)을 검사한다. 실행 불가 정의는 저장 단계에서 거부한다.</li>
 * </ul>
 *
 * <p>JSON 파싱은 공통 {@link JsonUtil}(Gson)을 재사용하고 신규 의존성을 추가하지 않는다. 파싱 실패는
 * 공통 규약에 따라 {@code JSON_SYNTAX_ERROR}, 구조·계약 오류는 {@code DATA_VALIDATE_ERROR} 로
 * 보고하며 예외 인자에 오류 위치(JSON 경로)를 담는다. 모든 깊이에서 {@code __proto__},
 * {@code constructor}, {@code prototype} 키를 차단한다(§15.1 원형 오염 방지).</p>
 *
 * <p>허용 필드 집합은 §16 예제와 §14(Asset 유형)·§15(Preset 구성) 표를 기준으로 정의했다.
 * 예제에 스키마가 정의되지 않은 컴포넌트(motion·animation·direction 등)는 객체 형태와 차단 키만
 * 검사한다. 정의가 확정되면 허용 필드 집합을 확장한다.</p>
 */
public final class CmsSceneValidator {

    /** 현재 지원하는 Scene JSON 형식 버전. §16.1 의 미발행 초안 규격값이다. */
    public static final String SUPPORTED_SCHEMA_VERSION = "1.0";

    /** 최상위 허용 필드. §16 예제 구조 + §16.2 선택적 contents 배열. */
    private static final Set<String> TOP_LEVEL_FIELDS =
            Set.of("schemaVersion", "id", "name", "scene", "assets", "objects", "windows", "behaviors", "contents");

    /** scene 객체의 허용 필드. */
    private static final Set<String> SCENE_FIELDS = Set.of("world", "viewport", "projection", "camera");

    /** scene.world 허용 필드. */
    private static final Set<String> WORLD_FIELDS = Set.of("width", "height");

    /** scene.viewport 허용 필드. */
    private static final Set<String> VIEWPORT_FIELDS = Set.of("width", "height");

    /** scene.projection 허용 필드. */
    private static final Set<String> PROJECTION_FIELDS = Set.of("type", "tileWidth", "tileHeight", "heightScale");

    /** scene.camera 허용 필드. */
    private static final Set<String> CAMERA_FIELDS = Set.of("zoom", "draggable", "minZoom", "maxZoom");

    /** assets 항목 허용 필드. id/type/url/version + §14 예제의 스프라이트 프레임 크기. */
    private static final Set<String> ASSET_FIELDS = Set.of("id", "type", "url", "version", "frameWidth", "frameHeight");

    /** 허용 Asset 유형. §14 Asset Engine 유형 표. */
    private static final Set<String> ASSET_TYPES =
            Set.of("image", "spritesheet", "atlas", "spine", "tilemap", "audio", "video", "font", "json");

    /** objects 항목 허용 필드. id/preset + §15 Preset 구성 표의 컴포넌트 + 이벤트. */
    private static final Set<String> OBJECT_FIELDS = Set.of(
            "id",
            "preset",
            "transform",
            "visual",
            "motion",
            "animation",
            "direction",
            "collider",
            "interaction",
            "behavior",
            "events",
            "content",
            "text",
            "window",
            "screen",
            "html",
            "video",
            "list",
            "grid",
            "anchor",
            "world");

    /** transform 허용 필드. */
    private static final Set<String> TRANSFORM_FIELDS = Set.of("x", "y", "z", "scale");

    /** visual 허용 필드. type 은 등록된 구현 선택자, asset 은 assets ID 참조이다. */
    private static final Set<String> VISUAL_FIELDS = Set.of("type", "asset");

    /** behavior 허용 필드. ref 는 behaviors 정의 참조이다. */
    private static final Set<String> BEHAVIOR_FIELDS = Set.of("ref", "version");

    /** 이벤트 액션 허용 필드. target 은 windows 참조이다. */
    private static final Set<String> EVENT_ACTION_FIELDS = Set.of("type", "target");

    /** content 허용 필드. §16 예제 기준. */
    private static final Set<String> CONTENT_FIELDS = Set.of("source", "renderer", "layout", "presentation");

    /** content.source 허용 필드. ref 는 API Registry 참조(외부, 로컬 검증 제외). */
    private static final Set<String> CONTENT_SOURCE_FIELDS = Set.of("type", "ref");

    /** content.renderer 허용 필드. ref 는 Canvas Registry 참조(외부, 로컬 검증 제외). */
    private static final Set<String> CONTENT_RENDERER_FIELDS = Set.of("type", "ref");

    /** content.layout 허용 필드. */
    private static final Set<String> CONTENT_LAYOUT_FIELDS = Set.of("type", "columns", "rows");

    /** content.presentation 허용 필드. */
    private static final Set<String> CONTENT_PRESENTATION_FIELDS = Set.of("type", "backend");

    /** windows/behaviors 항목 허용 필드. ref 는 Registry 참조 식별자이다. */
    private static final Set<String> REF_ENTRY_FIELDS = Set.of("ref", "version");

    /** 원형 오염 차단 키. §15.1 에 따라 모든 깊이에서 거부한다. */
    private static final Set<String> BLOCKED_KEYS = Set.of("__proto__", "constructor", "prototype");

    /** id/ref 식별자 형식. 첫 글자는 영숫자, 이후 영숫자·점·밑줄·하이픈. */
    private static final String ID_PATTERN = "^[A-Za-z0-9][A-Za-z0-9._-]*$";

    /** 실행용 검증에서 preset 이 아닌 Object 가 반드시 1개 이상 가져야 하는 컴포넌트 필드. */
    private static final Set<String> OBJECT_COMPONENT_FIELDS = Set.of(
            "transform",
            "visual",
            "motion",
            "animation",
            "direction",
            "collider",
            "interaction",
            "behavior",
            "events",
            "content",
            "text",
            "window",
            "screen",
            "html",
            "video",
            "list",
            "grid",
            "anchor",
            "world");

    private CmsSceneValidator() {}

    /**
     * Scene JSON 을 작성용(초안 허용)으로 검증한다.
     *
     * <p>DRAFT 상태 저장 경로에서 사용한다. 하드 구조 오류만 거부하고 불완전 초안은 통과시킨다.</p>
     *
     * @param sceneJson 검증할 Scene JSON 본문
     * @throws CmException 문법 오류는 {@code JSON_SYNTAX_ERROR}, 구조·계약 오류는
     *         {@code DATA_VALIDATE_ERROR} (인자에 오류 JSON 경로)
     */
    public static void validateAuthoring(String sceneJson) {
        validate(sceneJson, false);
    }

    /**
     * Scene JSON 을 실행용(완전 검증)으로 검증한다.
     *
     * <p>REVIEW/PUBLISHED 대상 저장·미리보기·발행 경로에서 사용한다. 실행 불가 정의는 거부한다.</p>
     *
     * @param sceneJson 검증할 Scene JSON 본문
     * @throws CmException 문법 오류는 {@code JSON_SYNTAX_ERROR}, 구조·계약 오류는
     *         {@code DATA_VALIDATE_ERROR} (인자에 오류 JSON 경로)
     */
    public static void validateRuntime(String sceneJson) {
        validate(sceneJson, true);
    }

    /**
     * Scene JSON 을 검증한다.
     *
     * @param sceneJson 검증할 Scene JSON 본문
     * @param runtime 실행용 완전 검증이면 true, 작성용 초안 허용 검증이면 false
     * @throws CmException 문법 오류는 {@code JSON_SYNTAX_ERROR}, 구조·계약 오류는
     *         {@code DATA_VALIDATE_ERROR} (인자에 오류 JSON 경로)
     */
    public static void validate(String sceneJson, boolean runtime) {
        validate(sceneJson, runtime, new Validation(null));
    }

    /**
     * 기존 검증 규칙을 사용해 Scene 편집기에 표시할 오류를 모은다.
     *
     * @param sceneJson 검증할 Scene JSON 본문
     * @param runtime 실행용 검증이면 true, 작성용 검증이면 false
     * @return 검증 순서대로 정렬한 불변 오류 목록. 경로마다 최초 오류만 포함하며 정상이면 빈 목록
     */
    public static List<ValidationError> validateDetailed(String sceneJson, boolean runtime) {
        Map<String, ValidationError> errors = new LinkedHashMap<>();
        try {
            validate(sceneJson, runtime, new Validation(errors));
        } catch (CmException exception) {
            if (!CmErrorCode.JSON_SYNTAX_ERROR.getErrorId().equals(exception.getErrorId())) {
                throw exception;
            }
            return List.of(new ValidationError("cntBody", "올바른 JSON 본문이 아닙니다.", exception.getErrorId()));
        }
        return List.copyOf(errors.values());
    }

    /**
     * 작성용 Scene JSON의 특정 위치에서 발견한 불변 검증 오류.
     *
     * @param path 기존 예외와 동일한 본문 경로(예: {@code cntBody.objects[0].visual.asset})
     * @param reason 사용자에게 표시할 검증 실패 원인
     * @param code 공통 오류 코드({@code DATA_VALIDATE_ERROR} 또는 {@code JSON_SYNTAX_ERROR})
     */
    public record ValidationError(String path, String reason, String code) {}

    /** 기존 호출자는 최초 오류에서 예외를 받고, 상세 호출만 경로별 오류를 누적한다. */
    private record Validation(Map<String, ValidationError> errors) {
        private void reject(String path, String reason) {
            if (errors == null) {
                throw dataError(path);
            }
            errors.putIfAbsent(path, new ValidationError(path, reason, CmErrorCode.DATA_VALIDATE_ERROR.getErrorId()));
        }

        private boolean hasErrors() {
            return errors != null && !errors.isEmpty();
        }
    }

    private static void validate(String sceneJson, boolean runtime, Validation validation) {
        Map<String, Object> root = parseRoot(sceneJson, validation);
        if (root == null) {
            return;
        }

        assertNoBlockedKeys(root, "cntBody", validation);
        if (validation.hasErrors()) {
            return;
        }
        assertOnlyKnownFields(root, TOP_LEVEL_FIELDS, "cntBody", validation);

        assertSchemaVersion(root.get("schemaVersion"), validation);
        assertIdContract(root.get("id"), "cntBody.id", validation);

        // name 은 작성용에서는 생략 가능하고 실행용에서는 필수이다.
        if (runtime) {
            requireNonBlankString(root.get("name"), "cntBody.name", true, validation);
        } else if (root.containsKey("name") && root.get("name") != null) {
            requireNonBlankString(root.get("name"), "cntBody.name", false, validation);
        }

        Map<String, Object> scene = asObject(root.get("scene"), "cntBody.scene", runtime, validation);
        if (scene != null) {
            validateScene(scene, runtime, validation);
        }

        // 종류별 이름 공간: assets(objects)/windows/behaviors 는 각각 자기 종류 안에서만 유일하다.
        Set<String> assetIds = new HashSet<>();
        List<Map<String, Object>> assets = asObjectList(root.get("assets"), "cntBody.assets", runtime, validation);
        if (assets != null) {
            for (int i = 0; i < assets.size(); i++) {
                if (assets.get(i) != null) {
                    validateAsset(assets.get(i), "cntBody.assets[" + i + "]", assetIds, runtime, validation);
                }
            }
        }

        Set<String> behaviorRefs = new HashSet<>();
        // windows/behaviors 는 컬렉션 자체는 생략 가능하다. 참조하는 쪽에서 정의 확인이 이루어진다.
        List<Map<String, Object>> behaviors =
                asObjectList(root.get("behaviors"), "cntBody.behaviors", false, validation);
        if (behaviors != null) {
            for (int i = 0; i < behaviors.size(); i++) {
                if (behaviors.get(i) != null) {
                    validateRefEntry(behaviors.get(i), "cntBody.behaviors[" + i + "]", behaviorRefs, validation);
                }
            }
        }

        Set<String> windowRefs = new HashSet<>();
        List<Map<String, Object>> windows = asObjectList(root.get("windows"), "cntBody.windows", false, validation);
        if (windows != null) {
            for (int i = 0; i < windows.size(); i++) {
                if (windows.get(i) != null) {
                    validateRefEntry(windows.get(i), "cntBody.windows[" + i + "]", windowRefs, validation);
                }
            }
        }

        List<Map<String, Object>> objects = asObjectList(root.get("objects"), "cntBody.objects", runtime, validation);
        if (objects != null) {
            Set<String> objectIds = new HashSet<>();
            for (int i = 0; i < objects.size(); i++) {
                if (objects.get(i) != null) {
                    validateObject(
                            objects.get(i),
                            "cntBody.objects[" + i + "]",
                            objectIds,
                            assetIds,
                            behaviorRefs,
                            windowRefs,
                            runtime,
                            validation);
                }
            }
        }

        // contents(§16.2 독립 콘텐츠 배열)는 형태만 검사한다. 별도 스키마가 아직 없다.
        asObjectList(root.get("contents"), "cntBody.contents", false, validation);
    }

    /**
     * 루트 JSON 을 파싱한다.
     *
     * @param sceneJson Scene JSON 본문
     * @param validation 검증 오류 처리 상태
     * @return 루트 객체
     * @throws CmException 본문이 비었거나 JSON 객체가 아니면 {@code DATA_VALIDATE_ERROR}
     */
    private static Map<String, Object> parseRoot(String sceneJson, Validation validation) {
        if (sceneJson == null || sceneJson.isBlank()) {
            validation.reject("cntBody", "Scene JSON 본문이 비어 있습니다.");
            return null;
        }

        // 파싱 실패는 JsonUtil 규약에 따라 JSON_SYNTAX_ERROR 로 전파된다.
        Map<String, Object> root = JsonUtil.toObjectMap(sceneJson);

        if (root == null) {
            validation.reject("cntBody", "Scene JSON 본문은 객체여야 합니다.");
        }

        return root;
    }

    /**
     * scene 객체를 검증한다.
     *
     * @param scene scene 객체
     * @param runtime 실행용 검증이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void validateScene(Map<String, Object> scene, boolean runtime, Validation validation) {
        assertOnlyKnownFields(scene, SCENE_FIELDS, "cntBody.scene", validation);

        Map<String, Object> world = asObject(scene.get("world"), "cntBody.scene.world", runtime, validation);
        if (world != null) {
            assertOnlyKnownFields(world, WORLD_FIELDS, "cntBody.scene.world", validation);
            requirePositiveNumber(world.get("width"), "cntBody.scene.world.width", runtime, validation);
            requirePositiveNumber(world.get("height"), "cntBody.scene.world.height", runtime, validation);
        }

        Map<String, Object> viewport = asObject(scene.get("viewport"), "cntBody.scene.viewport", runtime, validation);
        if (viewport != null) {
            assertOnlyKnownFields(viewport, VIEWPORT_FIELDS, "cntBody.scene.viewport", validation);
            requirePositiveNumber(viewport.get("width"), "cntBody.scene.viewport.width", runtime, validation);
            requirePositiveNumber(viewport.get("height"), "cntBody.scene.viewport.height", runtime, validation);
        }

        Map<String, Object> projection =
                asObject(scene.get("projection"), "cntBody.scene.projection", runtime, validation);
        if (projection != null) {
            assertOnlyKnownFields(projection, PROJECTION_FIELDS, "cntBody.scene.projection", validation);
            requireNonBlankString(projection.get("type"), "cntBody.scene.projection.type", runtime, validation);
        }

        Map<String, Object> camera = asObject(scene.get("camera"), "cntBody.scene.camera", false, validation);
        if (camera != null) {
            assertOnlyKnownFields(camera, CAMERA_FIELDS, "cntBody.scene.camera", validation);
        }
    }

    /**
     * assets 항목을 검증한다.
     *
     * @param asset 항목
     * @param path 오류 보고용 JSON 경로
     * @param assetIds 종류별 이름 공간에 채울 ID 집합
     * @param runtime 실행용 검증이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void validateAsset(
            Map<String, Object> asset, String path, Set<String> assetIds, boolean runtime, Validation validation) {
        assertOnlyKnownFields(asset, ASSET_FIELDS, path, validation);

        String id = requireNonBlankString(asset.get("id"), path + ".id", true, validation);
        if (assertIdContract(id, path + ".id", validation)) {
            assertUniqueInNamespace(assetIds, id, path + ".id", validation);
        }

        String type = requireNonBlankString(asset.get("type"), path + ".type", runtime, validation);
        if (type != null && !ASSET_TYPES.contains(type)) {
            // type 은 등록된 구현 선택자이므로 알려진 Asset 유형만 허용한다(§14).
            validation.reject(path + ".type", "등록되지 않은 Asset 유형입니다.");
        }

        requireNonBlankString(asset.get("url"), path + ".url", runtime, validation);
    }

    /**
     * windows/behaviors 항목을 검증한다.
     *
     * @param entry 항목
     * @param path 오류 보고용 JSON 경로
     * @param refs 종류별 이름 공간에 채울 ref 집합
     * @param validation 검증 오류 처리 상태
     */
    private static void validateRefEntry(
            Map<String, Object> entry, String path, Set<String> refs, Validation validation) {
        assertOnlyKnownFields(entry, REF_ENTRY_FIELDS, path, validation);

        String ref = requireNonBlankString(entry.get("ref"), path + ".ref", true, validation);
        if (assertIdContract(ref, path + ".ref", validation)) {
            assertUniqueInNamespace(refs, ref, path + ".ref", validation);
        }
    }

    /**
     * objects 항목을 검증한다.
     *
     * @param object 항목
     * @param path 오류 보고용 JSON 경로
     * @param objectIds Object 종류 이름 공간
     * @param assetIds 정의된 assets ID 집합
     * @param behaviorRefs 정의된 behaviors ref 집합
     * @param windowRefs 정의된 windows ref 집합
     * @param runtime 실행용 검증이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void validateObject(
            Map<String, Object> object,
            String path,
            Set<String> objectIds,
            Set<String> assetIds,
            Set<String> behaviorRefs,
            Set<String> windowRefs,
            boolean runtime,
            Validation validation) {
        assertOnlyKnownFields(object, OBJECT_FIELDS, path, validation);

        String id = requireNonBlankString(object.get("id"), path + ".id", true, validation);
        if (assertIdContract(id, path + ".id", validation)) {
            assertUniqueInNamespace(objectIds, id, path + ".id", validation);
        }

        requireNonBlankString(object.get("preset"), path + ".preset", false, validation);

        Map<String, Object> transform = asObject(object.get("transform"), path + ".transform", false, validation);
        if (transform != null) {
            assertOnlyKnownFields(transform, TRANSFORM_FIELDS, path + ".transform", validation);
        }

        Map<String, Object> visual = asObject(object.get("visual"), path + ".visual", false, validation);
        if (visual != null) {
            assertOnlyKnownFields(visual, VISUAL_FIELDS, path + ".visual", validation);

            String visualType = requireNonBlankString(visual.get("type"), path + ".visual.type", runtime, validation);

            String assetRef = requireNonBlankString(visual.get("asset"), path + ".visual.asset", false, validation);
            if (runtime) {
                // image visual 은 실행을 위해 반드시 정의된 asset 을 참조해야 한다.
                if ("image".equals(visualType) && assetRef == null) {
                    validation.reject(path + ".visual.asset", "이미지에 Asset 참조가 필요합니다.");
                }
                if (assetRef != null && !assetIds.contains(assetRef)) {
                    validation.reject(path + ".visual.asset", "정의되지 않은 Asset 참조입니다.");
                }
            }
        }

        Map<String, Object> behavior = asObject(object.get("behavior"), path + ".behavior", false, validation);
        if (behavior != null) {
            assertOnlyKnownFields(behavior, BEHAVIOR_FIELDS, path + ".behavior", validation);

            String behaviorRef = requireNonBlankString(behavior.get("ref"), path + ".behavior.ref", true, validation);
            if (runtime && behaviorRef != null && !behaviorRefs.contains(behaviorRef)) {
                validation.reject(path + ".behavior.ref", "정의되지 않은 Behavior 참조입니다.");
            }
        }

        Map<String, Object> events = asObject(object.get("events"), path + ".events", false, validation);
        if (events != null) {
            validateEvents(events, path + ".events", windowRefs, runtime, validation);
        }

        Map<String, Object> content = asObject(object.get("content"), path + ".content", false, validation);
        if (content != null) {
            validateContent(content, path + ".content", runtime, validation);
        }

        // 스키마가 확정되지 않은 나머지 컴포넌트는 객체 형태와 차단 키만 검사한다.
        for (String component : List.of(
                "motion",
                "animation",
                "direction",
                "collider",
                "interaction",
                "text",
                "window",
                "screen",
                "html",
                "video",
                "list",
                "grid",
                "anchor",
                "world")) {
            asObject(object.get(component), path + "." + component, false, validation);
        }

        if (runtime) {
            // preset 과 컴포넌트가 모두 없는 Object 는 실행할 수 없다.
            if (object.get("preset") == null && !hasAnyComponent(object)) {
                validation.reject(path + ".preset", "Preset 또는 컴포넌트가 하나 이상 필요합니다.");
            }
        }
    }

    /**
     * Object 가 컴포넌트를 1개 이상 가지는지 판정한다.
     *
     * @param object 검사할 Object
     * @return 컴포넌트가 있으면 true
     */
    private static boolean hasAnyComponent(Map<String, Object> object) {
        for (String component : OBJECT_COMPONENT_FIELDS) {
            if (object.get(component) != null) {
                return true;
            }
        }

        return false;
    }

    /**
     * events 맵을 검증한다.
     *
     * <p>이벤트 이름은 자유 키를 허용하고(예: click, item:click), 값은 액션 배열이어야 한다.
     * openWindow 액션의 target 은 windows ref 를 참조한다.</p>
     *
     * @param events events 맵
     * @param path 오류 보고용 JSON 경로
     * @param windowRefs 정의된 windows ref 집합
     * @param runtime 실행용 검증이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void validateEvents(
            Map<String, Object> events, String path, Set<String> windowRefs, boolean runtime, Validation validation) {
        for (Map.Entry<String, Object> entry : events.entrySet()) {
            String eventPath = path + "." + entry.getKey();

            if (!(entry.getValue() instanceof List<?> actions)) {
                validation.reject(eventPath, "이벤트 액션 목록은 배열이어야 합니다.");
                continue;
            }

            for (int i = 0; i < actions.size(); i++) {
                String actionPath = eventPath + "[" + i + "]";
                Map<String, Object> action = asObject(actions.get(i), actionPath, true, validation);
                if (action == null) {
                    continue;
                }
                assertOnlyKnownFields(action, EVENT_ACTION_FIELDS, actionPath, validation);

                String actionType =
                        requireNonBlankString(action.get("type"), actionPath + ".type", runtime, validation);

                String target = requireNonBlankString(action.get("target"), actionPath + ".target", false, validation);

                if (runtime && "openWindow".equals(actionType)) {
                    // openWindow 액션은 실행을 위해 정의된 window 를 참조해야 한다.
                    if (target == null) {
                        validation.reject(actionPath + ".target", "openWindow 액션에 Window 참조가 필요합니다.");
                    } else if (!windowRefs.contains(target)) {
                        validation.reject(actionPath + ".target", "정의되지 않은 Window 참조입니다.");
                    }
                }
            }
        }
    }

    /**
     * content 객체를 검증한다.
     *
     * @param content content 객체
     * @param path 오류 보고용 JSON 경로
     * @param runtime 실행용 검증이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void validateContent(
            Map<String, Object> content, String path, boolean runtime, Validation validation) {
        assertOnlyKnownFields(content, CONTENT_FIELDS, path, validation);

        Map<String, Object> source = asObject(content.get("source"), path + ".source", false, validation);
        if (source != null) {
            assertOnlyKnownFields(source, CONTENT_SOURCE_FIELDS, path + ".source", validation);
            requireNonBlankString(source.get("type"), path + ".source.type", runtime, validation);
            requireNonBlankString(source.get("ref"), path + ".source.ref", false, validation);
        }

        Map<String, Object> renderer = asObject(content.get("renderer"), path + ".renderer", false, validation);
        if (renderer != null) {
            assertOnlyKnownFields(renderer, CONTENT_RENDERER_FIELDS, path + ".renderer", validation);
            requireNonBlankString(renderer.get("type"), path + ".renderer.type", runtime, validation);
            requireNonBlankString(renderer.get("ref"), path + ".renderer.ref", false, validation);
        }

        Map<String, Object> layout = asObject(content.get("layout"), path + ".layout", false, validation);
        if (layout != null) {
            assertOnlyKnownFields(layout, CONTENT_LAYOUT_FIELDS, path + ".layout", validation);

            String layoutType = requireNonBlankString(layout.get("type"), path + ".layout.type", runtime, validation);

            if (runtime && "grid".equals(layoutType)) {
                // grid layout 은 실행을 위해 행·열 수가 반드시 필요하다.
                requirePositiveNumber(layout.get("columns"), path + ".layout.columns", true, validation);
                requirePositiveNumber(layout.get("rows"), path + ".layout.rows", true, validation);
            }
        }

        Map<String, Object> presentation =
                asObject(content.get("presentation"), path + ".presentation", false, validation);
        if (presentation != null) {
            assertOnlyKnownFields(presentation, CONTENT_PRESENTATION_FIELDS, path + ".presentation", validation);
            requireNonBlankString(presentation.get("type"), path + ".presentation.type", runtime, validation);
        }
    }

    /**
     * schemaVersion 계약을 검증한다.
     *
     * @param value schemaVersion 값
     * @param validation 검증 오류 처리 상태
     */
    private static void assertSchemaVersion(Object value, Validation validation) {
        if (!(value instanceof String schemaVersion)) {
            validation.reject("cntBody.schemaVersion", "Scene 스키마 버전 문자열이 필요합니다.");
            return;
        }

        if (!SUPPORTED_SCHEMA_VERSION.equals(schemaVersion)) {
            validation.reject("cntBody.schemaVersion", "지원하지 않는 Scene 스키마 버전입니다.");
        }
    }

    /**
     * id/ref 식별자 계약을 검증한다.
     *
     * @param value id 값
     * @param path 오류 보고용 JSON 경로
     * @param validation 검증 오류 처리 상태
     * @return 식별자 형식에 맞으면 true
     */
    private static boolean assertIdContract(Object value, String path, Validation validation) {
        if (!(value instanceof String id) || !id.matches(ID_PATTERN)) {
            validation.reject(path, "유효한 식별자가 필요합니다(첫 글자는 영숫자, 이후 영숫자·점·밑줄·하이픈).");
            return false;
        }
        return true;
    }

    /**
     * 종류별 이름 공간 안에서 ID 유일성을 검사한다.
     *
     * @param namespace 종류별 이름 공간(이미 만난 ID 집합)
     * @param id 검사할 ID
     * @param path 오류 보고용 JSON 경로
     * @param validation 검증 오류 처리 상태
     */
    private static void assertUniqueInNamespace(Set<String> namespace, String id, String path, Validation validation) {
        if (!namespace.add(id)) {
            validation.reject(path, "같은 종류 안에 중복된 식별자가 있습니다.");
        }
    }

    /**
     * 알 수 없는 필드를 거부한다.
     *
     * @param object 검사할 JSON 객체
     * @param allowedFields 허용 필드 집합
     * @param path 오류 보고용 JSON 경로
     * @param validation 검증 오류 처리 상태
     */
    private static void assertOnlyKnownFields(
            Map<String, Object> object, Set<String> allowedFields, String path, Validation validation) {
        for (String key : object.keySet()) {
            if (BLOCKED_KEYS.contains(key)) {
                validation.reject(path + "." + key, "허용하지 않는 JSON 키입니다.");
            }

            if (!allowedFields.contains(key)) {
                // 초기 규격은 알 수 없는 필드를 거부한다(§16.1).
                validation.reject(path + "." + key, "허용되지 않는 필드입니다.");
            }
        }
    }

    /**
     * 전체 깊이에서 원형 오염 키를 차단한다.
     *
     * @param value 검사할 값
     * @param path 오류 보고용 JSON 경로
     * @param validation 검증 오류 처리 상태
     */
    private static void assertNoBlockedKeys(Object value, String path, Validation validation) {
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() instanceof String key && BLOCKED_KEYS.contains(key)) {
                    validation.reject(path + "." + key, "허용하지 않는 JSON 키입니다.");
                    continue;
                }

                assertNoBlockedKeys(entry.getValue(), path + "." + entry.getKey(), validation);
            }

            return;
        }

        if (value instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                assertNoBlockedKeys(list.get(i), path + "[" + i + "]", validation);
            }
        }
    }

    /**
     * 값을 JSON 객체로 해석한다.
     *
     * @param value 대상 값
     * @param path 오류 보고용 JSON 경로
     * @param required 실행용 검증에서 필수이면 true
     * @param validation 검증 오류 처리 상태
     * @return JSON 객체 또는 상세 검증에서 계속 검사할 수 없으면 null
     */
    private static Map<String, Object> asObject(Object value, String path, boolean required, Validation validation) {
        if (value == null) {
            if (required) {
                validation.reject(path, "필수 객체가 없습니다.");
            }
            return null;
        }

        if (value instanceof Map<?, ?> map) {
            return asObject(map, path, validation);
        }

        validation.reject(path, "JSON 객체여야 합니다.");
        return null;
    }

    /**
     * 원시 맵을 String 키 맵으로 변환한다.
     *
     * @param map 원시 맵
     * @param path 오류 보고용 JSON 경로
     * @param validation 검증 오류 처리 상태
     * @return String 키 맵
     */
    private static Map<String, Object> asObject(Map<?, ?> map, String path, Validation validation) {
        Map<String, Object> result = new HashMap<>();

        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                validation.reject(path, "JSON 객체의 키는 문자열이어야 합니다.");
                return null;
            }

            result.put(key, entry.getValue());
        }

        return result;
    }

    /**
     * 값을 JSON 객체 배열로 해석한다.
     *
     * @param value 대상 값
     * @param path 오류 보고용 JSON 경로
     * @param required 실행용 검증에서 필수이면 true
     * @param validation 검증 오류 처리 상태
     * @return JSON 객체 목록. 잘못된 항목은 인덱스 보존을 위해 null로 남기며 목록 자체를 읽을 수 없으면 null
     */
    private static List<Map<String, Object>> asObjectList(
            Object value, String path, boolean required, Validation validation) {
        if (value == null) {
            if (required) {
                validation.reject(path, "필수 배열이 없습니다.");
            }
            return null;
        }

        if (!(value instanceof List<?> list)) {
            validation.reject(path, "JSON 배열이어야 합니다.");
            return null;
        }

        List<Map<String, Object>> result = new ArrayList<>();

        for (int i = 0; i < list.size(); i++) {
            result.add(asObject(list.get(i), path + "[" + i + "]", true, validation));
        }

        return result;
    }

    /**
     * 값을 비지 않은 문자열로 해석한다.
     *
     * @param value 대상 값
     * @param path 오류 보고용 JSON 경로
     * @param required 필수이면 true. 필수가 아니면 값이 없을 때 null 을 돌려준다
     * @param validation 검증 오류 처리 상태
     * @return 비지 않은 문자열 또는 값이 없거나 상세 검증에서 읽을 수 없으면 null
     */
    private static String requireNonBlankString(Object value, String path, boolean required, Validation validation) {
        if (value == null) {
            if (required) {
                validation.reject(path, "필수 문자열이 없습니다.");
            }
            return null;
        }

        if (value instanceof String text && !text.isBlank()) {
            return text;
        }

        validation.reject(path, "비어 있지 않은 문자열이어야 합니다.");
        return null;
    }

    /**
     * 값을 양수로 해석한다.
     *
     * @param value 대상 값
     * @param path 오류 보고용 JSON 경로
     * @param required 필수이면 true
     * @param validation 검증 오류 처리 상태
     */
    private static void requirePositiveNumber(Object value, String path, boolean required, Validation validation) {
        if (value == null) {
            if (required) {
                validation.reject(path, "필수 숫자가 없습니다.");
            }
            return;
        }

        // JsonUtil 은 숫자를 Long 또는 Double 로 해석한다.
        if (value instanceof Number number) {
            if (number.doubleValue() <= 0) {
                validation.reject(path, "0보다 큰 숫자여야 합니다.");
            }
            return;
        }

        validation.reject(path, "숫자여야 합니다.");
    }

    /**
     * 검증 오류 예외를 만든다.
     *
     * @param field 오류 위치(JSON 경로)
     * @return DATA_VALIDATE_ERROR 예외
     */
    private static CmException dataError(String field) {
        return new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {field});
    }
}
