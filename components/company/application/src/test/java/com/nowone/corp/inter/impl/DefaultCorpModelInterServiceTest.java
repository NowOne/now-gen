package com.nowone.corp.inter.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.cmm.dto.CorpSchema;
import com.nowone.corp.service.CorpCompanyService;
import com.nowone.corp.service.CorpSchemaService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultCorpModelInterServiceTest {
    @Mock
    private CorpCompanyService corpCompanyService;

    @Mock
    private CorpSchemaService corpSchemaService;

    @Mock
    private CmSolidCache<CorpCompany.DTO> corpCompanySolidCache;

    @Mock
    private CmSolidCache<String> stringSolidCache;

    private DefaultCorpModelInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultCorpModelInterService(
                corpCompanyService, corpSchemaService, corpCompanySolidCache, stringSolidCache, 30L);
    }

    /** 캐시가 비어 있으면 요청한 회사만 조회하고 해당 회사 키에 저장한다. */
    @Test
    void cachesCompanyUnderItsOwnKey() {
        CorpCompany.DTO company = CorpCompany.DTO.builder().oid("company-1").build();
        when(corpCompanyService.get("company-1")).thenReturn(company);

        assertThat(service.getCompany("company-1")).isSameAs(company);
        verify(corpCompanySolidCache).put("company-1", company);
    }

    /** 한 회사만 캐시된 상태에서 미등록 회사에 이전 회사의 값을 돌려주지 않는다. */
    @Test
    void missingCompanyDoesNotReuseCachedCompany() {
        CorpCompany.DTO company = CorpCompany.DTO.builder().oid("company-1").build();
        when(corpCompanySolidCache.get("company-1")).thenReturn(Optional.of(company));

        assertThat(service.getCompany("company-1")).isSameAs(company);
        verifyNoInteractions(corpCompanyService);
        assertThat(service.getCompany("company-2")).isNull();
        verify(corpCompanyService).get("company-2");
    }

    /** 사용 가능 상태만 조회하고 비활성 항목이 섞여도 활성 스키마만 30초 동안 저장한다. */
    @Test
    void loadsEnabledSchemasAndCachesTheMap() {
        CorpSchema.DTO enabled = CorpSchema.DTO
                .builder()
                .oid("c1")
                .schemaId("schema1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        CorpSchema.DTO disabled = enabled.toBuilder()
                .oid("c2")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();
        when(corpSchemaService.list(any(SearchParam.class))).thenReturn(List.of(enabled, disabled));

        assertThat(service.getSchemaMap()).isEqualTo(Map.of("c1", "schema1"));

        ArgumentCaptor<SearchParam> query = ArgumentCaptor.forClass(SearchParam.class);
        verify(corpSchemaService).list(query.capture());
        assertThat(query.getValue().getColumnList().getFirst().getColumn()).isEqualTo("itemStatus");
        assertThat(query.getValue().getColumnList().getFirst().getKeyword()).isEqualTo(CmConst.ItemStatus.ENABLED);
        verify(stringSolidCache).put("CORP_COMP_SCHEMA_MAP", "{\"c1\":\"schema1\"}", 30L);
    }

    /** 캐시의 전체 맵과 회사별 값을 구별해 원본 조회 없이 각각 복원한다. */
    @Test
    void readsTheMapAndCompanyFromDistinctCacheKeys() {
        when(stringSolidCache.get("CORP_COMP_SCHEMA_MAP")).thenReturn(Optional.of("{\"c1\":\"schema1\"}"));
        when(stringSolidCache.get("CORP_COMP_SCHEMA_MAP.c2")).thenReturn(Optional.of("schema2"));

        assertThat(service.getSchemaMap()).isEqualTo(Map.of("c1", "schema1"));
        assertThat(service.getSchema("c2")).isEqualTo("schema2");
        verifyNoInteractions(corpSchemaService);
    }

    /** 원본 목록이 없거나 비어 있으면 빈 맵을 반환해 호출자가 안전하게 순회할 수 있다. */
    @Test
    void handlesMissingAndEmptySchemaLists() {
        when(corpSchemaService.list(any(SearchParam.class))).thenReturn(null).thenReturn(List.of());

        assertThat(service.getSchemaMap()).isEmpty();
        assertThat(service.getSchemaMap()).isEmpty();
    }

    /** 회사별 활성 스키마 조회는 대상 회사 키에만 저장하고 없는 회사에는 값을 남기지 않는다. */
    @Test
    void cachesOnlyTheRequestedCompanySchemaWhenFound() {
        CorpSchema.DTO schema =
                CorpSchema.DTO.builder().oid("c1").schemaId("schema1").build();
        when(corpSchemaService.getFirst(any(SearchParam.class)))
                .thenReturn(schema)
                .thenReturn(null);

        assertThat(service.getSchema("c1")).isEqualTo("schema1");
        ArgumentCaptor<SearchParam> query = ArgumentCaptor.forClass(SearchParam.class);
        verify(corpSchemaService).getFirst(query.capture());
        assertThat(query.getValue().getColumnList().getFirst().getColumn()).isEqualTo("compOid");
        assertThat(query.getValue().getColumnList().getFirst().getKeyword()).isEqualTo("c1");
        assertThat(query.getValue().getColumnList().getLast().getKeyword()).isEqualTo(CmConst.ItemStatus.ENABLED);
        verify(stringSolidCache).put("CORP_COMP_SCHEMA_MAP.c1", "schema1", 30L);

        assertThat(service.getSchema("c2")).isNull();
        verify(stringSolidCache, never()).put(eq("CORP_COMP_SCHEMA_MAP.c2"), any(), anyLong());
    }
}
