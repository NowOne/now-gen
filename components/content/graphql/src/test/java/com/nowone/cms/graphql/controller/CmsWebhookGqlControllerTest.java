package com.nowone.cms.graphql.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.graphql.service.CmsWebhookGqlService;
import graphql.schema.GraphQLSchema;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/** 실제 SDL·UI 문서와 컨트롤러→GraphQL 서비스 위임을 단일 스키마에서 검증한다. */
class CmsWebhookGqlControllerTest {

    /** 요청 컨텍스트 없이 활성·비활성 식별자와 응답이 GraphQL 서비스까지 그대로 전달된다. */
    @Test
    void endpointOperationsDelegateWithoutTenant() {
        CmsWebhookGqlService cmsWebhookGqlService = mock(CmsWebhookGqlService.class);
        CmsWebhookMutationGqlController controller =
                new CmsWebhookMutationGqlController(cmsWebhookGqlService, mock(LoggedInfoService.class));
        CmsWebhook.DTO disabled =
                CmsWebhook.DTO.builder().oid("hook").itemStatus("DISABLED").build();
        CmsWebhook.DTO enabled = disabled.toBuilder().itemStatus("ENABLED").build();
        when(cmsWebhookGqlService.disable("hook")).thenReturn(disabled);
        when(cmsWebhookGqlService.enable("hook")).thenReturn(enabled);
        assertSame(disabled, controller.disable("hook"));
        assertSame(enabled, controller.enable("hook"));
        verify(cmsWebhookGqlService).disable("hook");
        verify(cmsWebhookGqlService).enable("hook");
    }

    /** 도메인 예외를 어느 공개 계층에서도 감추거나 다른 예외로 포장하지 않는다. */
    @Test
    void endpointErrorsPreserveIdentity() {
        CmsWebhookGqlService cmsWebhookGqlService = mock(CmsWebhookGqlService.class);
        CmsWebhookMutationGqlController controller =
                new CmsWebhookMutationGqlController(cmsWebhookGqlService, mock(LoggedInfoService.class));
        CmException failure = new CmException(CmErrorCode.DATA_NOT_FOUND);
        when(cmsWebhookGqlService.disable("missing")).thenThrow(failure);
        when(cmsWebhookGqlService.enable("missing")).thenThrow(failure);
        assertSame(failure, assertThrows(CmException.class, () -> controller.disable("missing")));
        assertSame(failure, assertThrows(CmException.class, () -> controller.enable("missing")));
    }

    /** 출력에서 secret을 제거해도 입력과 기존 CRUD 계약은 보존되며 UI 문서가 유효하다. */
    @Test
    void schemaAndUiKeepSecretWriteOnly() throws Exception {
        GraphQLSchema schema = CmsSchema.assemble("webhook");
        assertNull(schema.getObjectType("CmsWebhook").getFieldDefinition("webhookSecret"));
        assertNotNull(((graphql.schema.GraphQLInputObjectType) schema.getType("CmsWebhookInput"))
                .getFieldDefinition("webhookSecret"));
        for (String operation : List.of("disable", "enable")) {
            assertMapping(CmsWebhookMutationGqlController.class, operation, "oid", CmsWebhook.DTO.class);
        }
        for (String operation : List.of("add", "edit", "remove", "disable", "enable")) {
            assertNotNull(schema.getObjectType("CmsWebhookMutation").getFieldDefinition(operation));
        }
        CmsSchema.validate(schema, "disableCmsWebhook");
        CmsSchema.validate(schema, "enableCmsWebhook");
        JsonObject secret = CmsSchema.fields().getAsJsonArray("CmsWebhook").asList().stream()
                .map(JsonElement::getAsJsonObject)
                .filter(field -> field.get("name").getAsString().equals("webhookSecret"))
                .findFirst()
                .orElseThrow();
        assertEquals("InputText", secret.get("type").getAsString());
        for (String property : List.of("header", "filter", "view")) {
            assertFalse(secret.has(property) && secret.get(property).getAsBoolean());
        }
    }

    /** 명시적 인자 이름·필드 매핑·반환 타입이 SDL과 일치하는지 확인한다. */
    static void assertMapping(Class<?> controller, String operation, String argument, Class<?> result)
            throws Exception {
        java.lang.reflect.Method method = controller.getMethod(operation, String.class);
        assertEquals(operation, method.getAnnotation(SchemaMapping.class).field());
        assertEquals(
                argument,
                method.getParameters()[0].getAnnotation(Argument.class).name());
        assertEquals(result, method.getReturnType());
    }
}
