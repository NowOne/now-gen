package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.util.CmsSceneValidator.ValidationError;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link CmsSceneValidator} 의 Scene JSON 규격 검증.
 *
 * <p>작성용 검증은
 * 불완전 초안을 허용하고 하드 구조 오류만 거부하며, 실행용 검증은 필수 속성·참조 계약·허용
 * 조합까지 검사해 실행 불가 정의를 거부한다.</p>
 */
class CmsSceneValidatorTest {

    /**
     * §16 의 통합 예제를 기준으로 한 실행 가능한 정상 Scene JSON.
     *
     * <p>외부 Registry 참조(product-list API, product-card-canvas)는 로컬 검증 대상이 아니므로
     * 그대로 둔다. 로컬 참조(visual.asset → assets, behavior.ref → behaviors, 이벤트 target →
     * windows)는 모두 정의되어 있어야 한다.</p>
     */
    private static final String VALID_SCENE = """
            {
              "schemaVersion": "1.0",
              "id": "virtual-shop",
              "name": "가상 쇼핑몰",
              "scene": {
                "world": {"width": 30, "height": 20},
                "viewport": {"width": 1920, "height": 1080},
                "projection": {"type": "isometric", "tileWidth": 128, "tileHeight": 64, "heightScale": 64},
                "camera": {"zoom": 1, "draggable": true, "minZoom": 0.5, "maxZoom": 2}
              },
              "assets": [
                {"id": "shop-background", "type": "image", "url": "/assets/shop/background.webp"},
                {"id": "shop-shelf", "type": "image", "url": "/assets/shop/shelf.webp"}
              ],
              "objects": [
                {"id": "background", "preset": "background", "visual": {"type": "image", "asset": "shop-background"}},
                {
                  "id": "shop-manager", "preset": "shop-assistant",
                  "transform": {"x": 5, "y": 6, "z": 0},
                  "behavior": {"ref": "greet-customer"},
                  "events": {"click": [{"type": "openWindow", "target": "ai-chat"}]}
                },
                {
                  "id": "product-shelf", "preset": "content-shelf",
                  "transform": {"x": 8, "y": 4, "z": 0},
                  "visual": {"type": "image", "asset": "shop-shelf"},
                  "content": {
                    "source": {"type": "api", "ref": "product-list"},
                    "renderer": {"type": "card", "ref": "product-card-canvas"},
                    "layout": {"type": "grid", "columns": 3, "rows": 2},
                    "presentation": {"type": "world", "backend": "canvas"}
                  },
                  "events": {"item:click": [{"type": "openWindow", "target": "product-detail"}]}
                }
              ],
              "windows": [{"ref": "product-detail"}, {"ref": "ai-chat"}],
              "behaviors": [{"ref": "greet-customer"}]
            }
            """;

    /**
     * 이름·scene 필수 요소가 없는 불완전 초안. 작성용으로는 통과해야 한다.
     */
    private static final String INCOMPLETE_DRAFT = """
            {"schemaVersion": "1.0", "id": "draft-scene", "objects": [{"id": "only-object"}]}
            """;

    /** 정상 Scene 은 작성용·실행용 모두 통과한다. */
    @Test
    void 정상_Scene은_작성용과_실행용_모두_통과한다() {
        assertDoesNotThrow(() -> CmsSceneValidator.validateAuthoring(VALID_SCENE));
        assertDoesNotThrow(() -> CmsSceneValidator.validateRuntime(VALID_SCENE));
    }

    /** 불완전 초안은 작성용 검증을 통과한다. DRAFT 저장이 초안을 허용하기 때문이다. */
    @Test
    void 불완전_초안은_작성용_검증을_통과한다() {
        assertDoesNotThrow(() -> CmsSceneValidator.validateAuthoring(INCOMPLETE_DRAFT));
    }

    /** 불완전 초안은 실행용 검증에서 거부된다. name·scene 등 필수 속성이 없기 때문이다. */
    @Test
    void 불완전_초안은_실행용_검증에서_거부된다() {
        CmException exception =
                assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(INCOMPLETE_DRAFT));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 최상위 알 수 없는 필드는 작성용에서도 거부한다. 초기 규격은 확장을 허용하지 않는다. */
    @Test
    void 최상위_알_수_없는_필드는_거부한다() {
        String scene = """
                {"schemaVersion": "1.0", "id": "s", "unknownTop": 1}
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 중첩 객체(scene)의 알 수 없는 필드도 거부한다. */
    @Test
    void 중첩_객체의_알_수_없는_필드도_거부한다() {
        String scene = """
                {"schemaVersion": "1.0", "id": "s", "scene": {"world": {"width": 10, "height": 10, "depth": 5}}}
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** Object ID 중복은 종류 내 유일성 위반이므로 작성용에서도 거부한다. */
    @Test
    void Object_ID_중복은_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s",
                  "objects": [
                    {"id": "dup", "preset": "static-object"},
                    {"id": "dup", "preset": "static-object"}
                  ]
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 같은 ID 라도 종류가 다르면(assets 와 objects) 이름 공간이 달라 허용한다. */
    @Test
    void 종류가_다른_같은_ID는_이름_공간이_달라_허용한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [{"id": "shared", "type": "image", "url": "/assets/a.webp"}],
                  "objects": [{"id": "shared", "visual": {"type": "image", "asset": "shared"}}]
                }
                """;

        assertDoesNotThrow(() -> CmsSceneValidator.validateRuntime(scene));
    }

    /** 정의되지 않은 asset 을 참조하는 실행용 정의는 거부한다. 참조 계약 위반이다. */
    @Test
    void 정의되지_않은_asset_참조는_실행용에서_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [],
                  "objects": [{"id": "o1", "visual": {"type": "image", "asset": "missing-asset"}}]
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** image visual 이 asset 없이 정의된 실행용 정의는 거부한다. 허용 조합 위반이다. */
    @Test
    void image_visual은_asset이_없으면_실행용에서_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [],
                  "objects": [{"id": "o1", "visual": {"type": "image"}}]
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** openWindow 액션이 정의되지 않은 window 를 대상으로 하면 실행용에서 거부한다. */
    @Test
    void 정의되지_않은_window_대상_openWindow는_실행용에서_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [],
                  "objects": [
                    {"id": "o1", "events": {"click": [{"type": "openWindow", "target": "no-window"}]}}
                  ],
                  "windows": []
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** preset 과 컴포넌트가 모두 없는 Object 는 실행 불가이므로 실행용에서 거부한다. */
    @Test
    void 컴포넌트가_없는_Object는_실행용에서_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [],
                  "objects": [{"id": "empty-object"}]
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** grid layout 이 columns/rows 없이 정의되면 실행용에서 거부한다. */
    @Test
    void grid_layout은_행렬_수가_없으면_실행용에서_거부한다() {
        String scene = """
                {
                  "schemaVersion": "1.0", "id": "s", "name": "이름",
                  "scene": {
                    "world": {"width": 10, "height": 10},
                    "viewport": {"width": 800, "height": 600},
                    "projection": {"type": "isometric"}
                  },
                  "assets": [],
                  "objects": [
                    {"id": "o1", "content": {"layout": {"type": "grid"}}}
                  ]
                }
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 지원하지 않는 schemaVersion 은 거부한다. 형식 버전 계약이다. */
    @Test
    void 지원하지_않는_schemaVersion은_거부한다() {
        String scene = """
                {"schemaVersion": "9.9", "id": "s"}
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 원형 오염 키는 모든 깊이에서 차단한다. §15.1 의 보안 규칙이다. */
    @Test
    void 원형_오염_키는_차단한다() {
        String scene = """
                {"schemaVersion": "1.0", "id": "s", "objects": [{"id": "o1", "transform": {"x": 1, "y": 2, "z": 3, "scale": 1, "__proto__": {}}}]}
                """;

        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 문법 오류는 JSON_SYNTAX_ERROR 로 구분해 보고한다. */
    @Test
    void 문법_오류는_JSON_SYNTAX_ERROR로_보고한다() {
        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring("{not json"));

        assertEqualsErrorId(CmErrorCode.JSON_SYNTAX_ERROR, exception);
    }

    /** 빈 본문은 구조 오류로 거부한다. */
    @Test
    void 빈_본문은_거부한다() {
        CmException exception = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring("  "));

        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, exception);
    }

    /** 배열 항목 오류가 있어도 다음 객체의 원본 인덱스에서 알 수 없는 필드를 보고한다. */
    @Test
    void 상세_작성용은_알_수_없는_필드와_원본_배열_경로를_보존한다() {
        String scene = """
                {"schemaVersion": "1.0", "id": "s", "objects": [
                    false, {"id": "obj", "transform": {"legacy": 3}}
                ]}
                """;
        List<ValidationError> errors = CmsSceneValidator.validateDetailed(scene, false);

        assertEquals(
                List.of(
                        new ValidationError("cntBody.objects[0]", "JSON 객체여야 합니다.", "DATA_VALIDATE_ERROR"),
                        new ValidationError(
                                "cntBody.objects[1].transform.legacy", "허용되지 않는 필드입니다.", "DATA_VALIDATE_ERROR")),
                errors);
        assertThrows(UnsupportedOperationException.class, () -> errors.add(errors.getFirst()));
        CmException legacy = assertThrows(CmException.class, () -> CmsSceneValidator.validateAuthoring(scene));
        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, legacy);
        assertEquals(errors.getFirst().path(), legacy.getMsgArgs()[0]);
    }

    /** 참조와 조합 오류를 구분하고 작성용 저장은 기존처럼 미해결 참조를 허용한다. */
    @Test
    void 상세_실행용은_미정의_참조와_필수_참조_누락을_구분한다() {
        String scene = VALID_SCENE
                .replace("\"asset\": \"shop-background\"", "\"asset\": \"missing\"")
                .replace(", \"asset\": \"shop-shelf\"", "");
        assertEquals(List.of(), CmsSceneValidator.validateDetailed(scene, false));
        assertDoesNotThrow(() -> CmsSceneValidator.validateAuthoring(scene));
        List<ValidationError> errors = CmsSceneValidator.validateDetailed(scene, true);

        assertEquals(
                List.of(
                        new ValidationError(
                                "cntBody.objects[0].visual.asset", "정의되지 않은 Asset 참조입니다.", "DATA_VALIDATE_ERROR"),
                        new ValidationError(
                                "cntBody.objects[2].visual.asset", "이미지에 Asset 참조가 필요합니다.", "DATA_VALIDATE_ERROR")),
                errors);
        CmException legacy = assertThrows(CmException.class, () -> CmsSceneValidator.validateRuntime(scene));
        assertEqualsErrorId(CmErrorCode.DATA_VALIDATE_ERROR, legacy);
        assertEquals(errors.getFirst().path(), legacy.getMsgArgs()[0]);
    }

    /** 유효한 정의는 빈 목록이고, 불완전 초안의 필수 속성은 실행용에서만 보고한다. */
    @Test
    void 상세_실행용은_불완전_초안만_거부한다() {
        assertEquals(List.of(), CmsSceneValidator.validateDetailed(VALID_SCENE, true));
        assertEquals(List.of(), CmsSceneValidator.validateDetailed(INCOMPLETE_DRAFT, false));

        List<ValidationError> errors = CmsSceneValidator.validateDetailed(INCOMPLETE_DRAFT, true);
        assertEquals(
                List.of("cntBody.name", "cntBody.scene", "cntBody.assets", "cntBody.objects[0].preset"),
                errors.stream().map(ValidationError::path).toList());
        assertEquals("필수 문자열이 없습니다.", errors.getFirst().reason());
    }

    /** JSON 파싱 실패는 본문 오류로만 반환하고 원본 파서 예외를 노출하지 않는다. */
    @Test
    void 상세_문법_오류는_본문_경로와_공통_코드를_반환한다() {
        List<ValidationError> errors = CmsSceneValidator.validateDetailed("{not json", false);
        assertEquals(List.of(new ValidationError("cntBody", "올바른 JSON 본문이 아닙니다.", "JSON_SYNTAX_ERROR")), errors);
    }

    /**
     * 예외의 오류 코드가 기대값과 같은지 확인한다.
     *
     * @param expected 기대 오류 코드
     * @param exception 발생한 예외
     */
    private void assertEqualsErrorId(CmErrorCode expected, CmException exception) {
        assertEquals(expected.getErrorId(), exception.getErrorId());
    }
}
