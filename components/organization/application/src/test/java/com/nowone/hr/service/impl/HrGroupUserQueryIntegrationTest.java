package com.nowone.hr.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.dto.KeyValueDTO;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.jpa.HrGroupUserJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupEntity;
import com.nowone.hr.persistence.jpa.entity.HrGroupUserEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupUserJPARepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

/** 실제 그룹 연관과 소속 이력에 실행된 조회 결과를 독립된 H2에서 확인한다. */
class HrGroupUserQueryIntegrationTest extends HrGroupUserIntegrationSupport {
    /** 한 사용자에게 부서와 가상그룹을 주고 같은 부서의 다른 사용자까지 넣어 두 조건을 각각 검증한다. */
    @Test
    void separatesGroupTypeAndUser() {
        tx(() -> {
            em.find(HrGroupEntity.class, "B").setGroupType("VG");
            return null;
        });
        tx(() -> service.add(membership("dept", "A", "N", 100, 200)));
        tx(() -> service.add(membership("virtual", "B", "N", 100, 200)));
        tx(() -> service.add(membership("other", "A", "N", 100, 200).toBuilder()
                .userOid("u2")
                .build()));

        assertEquals(List.of("dept"), membershipIds("DEPT", "u1"));
        assertEquals(List.of("virtual"), membershipIds("VG", "u1"));
        assertEquals(List.of("other"), membershipIds("DEPT", "u2"));
        assertEquals(List.of(), membershipIds("VG", "u2"));
    }

    /** 부서와 가상 그룹의 이동일을 다르게 잡아 전환 시각에 새 소속만 집계되고 종료된 소속도 이력에 남는지 확인한다. */
    @Test
    void switchesDepartmentAndVirtualGroupAtDifferentInstants() {
        tx(() -> {
            em.find(HrGroupEntity.class, "B").setGroupType("VG");
            addChild("A", "A1");
            addChild("B", "B1");
            return null;
        });
        tx(() -> service.add(membership("dept", "A", "N", 100, 0)));
        tx(() -> service.add(membership("virtual", "B", "N", 150, 0)));
        tx(() -> service.terminateAdditionalGroupRelation("dept", 200L, "hr"));
        tx(() -> service.add(membership("newDept", "A1", "N", 200, 300)));
        tx(() -> service.terminateAdditionalGroupRelation("virtual", 250L, "hr"));
        tx(() -> service.add(membership("newVirtual", "B1", "N", 250, 350)));

        assertEquals(Map.of(), at(99));
        assertEquals(Map.of("A", 1L), at(100));
        assertEquals(Map.of(), at("VG", 149));
        assertEquals(Map.of("B", 1L), at("VG", 150));
        assertEquals(Map.of("A", 1L), at(199));
        assertEquals(Map.of("A1", 1L), at(200));
        assertEquals(Map.of("B", 1L), at("VG", 200));
        assertEquals(Map.of("B", 1L), at("VG", 249));
        assertEquals(Map.of("B1", 1L), at("VG", 250));
        assertEquals(Map.of(), at(300));
        assertEquals(Map.of("B1", 1L), at("VG", 300));
        assertEquals(Map.of(), at("VG", 350));

        assertThat(memberships(this, "DEPT"))
                .extracting(HrGroupUser.DTO::getGroupOid, HrGroupUser.DTO::getStartTime, HrGroupUser.DTO::getEndTime)
                .containsExactlyInAnyOrder(tuple("A", 100L, 200L), tuple("A1", 200L, 300L));
        assertThat(memberships(this, "VG"))
                .extracting(HrGroupUser.DTO::getGroupOid, HrGroupUser.DTO::getStartTime, HrGroupUser.DTO::getEndTime)
                .containsExactlyInAnyOrder(tuple("B", 150L, 250L), tuple("B1", 250L, 350L));
    }

    /** 두 회사의 독립 스키마에서 같은 소속 키를 사용해 한쪽의 종료 처리가 상대 회사의 기간을 바꾸지 않는지 확인한다. */
    @Test
    void keepsMembershipPeriodsSeparateAcrossCompanySchemas() {
        HrGroupUserIntegrationSupport other = new HrGroupUserIntegrationSupport() {};
        try {
            other.setUpDatabase();
            tx(() -> service.add(membership("same", "A", "N", 100, 400)));
            other.tx(() -> other.service.add(other.membership("same", "A", "N", 100, 400)));
            tx(() -> service.terminateAdditionalGroupRelation("same", 200L, "hr"));

            assertThat(memberships(this, "DEPT"))
                    .extracting(HrGroupUser.DTO::getEndTime)
                    .containsExactly(200L);
            assertThat(memberships(other, "DEPT"))
                    .extracting(HrGroupUser.DTO::getEndTime)
                    .containsExactly(400L);
            assertEquals(Map.of(), at(200));
        } finally {
            other.closeDatabase();
        }
    }

    private List<HrGroupUser.DTO> memberships(HrGroupUserIntegrationSupport company, String type) {
        return company.tx(() -> company.service.groupList(type, "u1"));
    }

    private void addChild(String parentOid, String oid) {
        HrGroupEntity parent = em.find(HrGroupEntity.class, parentOid);
        parent.setFullPath("/" + parentOid);
        parent.setNodeDepth(0);
        HrGroupEntity child = new HrGroupEntity();
        child.setOid(oid);
        child.setGroupId(oid);
        child.setGroupName(oid);
        child.setGroupType(parent.getGroupType());
        child.setParentOid(parentOid);
        child.setFullPath(parent.getFullPath() + "/" + oid);
        child.setNodeDepth(1);
        em.persist(child);
    }

    /** 그룹 이름과 식별자의 순서를 반대로 두어 이름 검색과 정렬이 실제 그룹 속성을 사용하는지 확인한다. */
    @Test
    void searchesAndSortsByGroupName() {
        tx(() -> {
            em.find(HrGroupEntity.class, "A").setGroupName("Zulu");
            em.find(HrGroupEntity.class, "B").setGroupName("Alpha");
            return null;
        });
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        tx(() -> service.add(membership("second", "B", "N", 100, 200)));

        assertEquals(
                List.of("second"),
                searchIds(SearchParam.builder().addColumn("groupName", "Alpha").build()));
        assertEquals(
                List.of("second", "first"),
                searchIds(SearchParam.builder()
                        .addColumn("groupType", "DEPT")
                        .addSort("groupName", SortOrderType.ASC)
                        .build()));
    }

    /** 유형과 사용자명으로 각각 다른 연관을 조회하고 기존 점 경로와 짧은 유형 키의 정렬 결과를 비교한다. */
    @Test
    void searchesAndSortsByGroupType() {
        tx(() -> {
            em.find(HrGroupEntity.class, "B").setGroupType("VG");
            return null;
        });
        tx(() -> service.add(membership("dept", "A", "N", 100, 200)));
        tx(() -> service.add(membership("virtual", "B", "N", 100, 200)));
        tx(() -> service.add(membership("other", "A", "N", 100, 200).toBuilder()
                .userOid("u2")
                .build()));

        assertEquals(
                List.of("dept"),
                searchIds(SearchParam.builder()
                        .addColumn("groupType", "DEPT")
                        .addColumn("userName", "u1")
                        .build()));
        for (String column : List.of("groupType", "hrGroup.groupType")) {
            assertEquals(
                    List.of("virtual", "dept"),
                    searchIds(SearchParam.builder()
                            .addColumn("userOid", "u1")
                            .addSort(column, SortOrderType.DESC)
                            .build()));
        }
    }

    private List<String> searchIds(SearchParam searchParam) {
        return tx(() ->
                service.list(searchParam).stream().map(HrGroupUser.DTO::getOid).toList());
    }

    /** 과거·예약·중복 소속과 폐지 부서가 이력에는 남아도 현재 A 부서의 사용자는 한 명이다. */
    @Test
    void countsCurrentUsersWithoutFilteringHistory() {
        tx(() -> service.add(membership("past", "A", "N", 100, 200)));
        tx(() -> service.add(membership("current", "A", "N", 200, 0)));
        tx(() -> service.add(membership("representative", "A", "Y", 0, 0)));
        tx(() -> service.add(membership("future", "A", "N", CmConst.Date.END_TIME - 1, 0).toBuilder()
                .userOid("u2")
                .build()));
        tx(() -> service.add(membership("closed", "B", "N", 100, 0)));
        tx(() -> {
            em.find(HrGroupEntity.class, "B").setItemStatus("DISABLED");
            return null;
        });

        assertEquals(Map.of("A", 1L), counts(tx(() -> service.getUserCount("DEPT"))));
        assertEquals(List.of("closed", "current", "past", "representative"), membershipIds("DEPT", "u1"));
        assertEquals(List.of("future"), membershipIds("DEPT", "u2"));
    }

    /** 시작과 종료가 맞닿은 시각에는 다음 기간만 세고 무효화한 행은 이력 조회에서만 확인한다. */
    @Test
    void appliesHalfOpenPeriodsAndKeepsDisabledHistory() {
        tx(() -> service.add(membership("first", "A", "N", 100, 200)));
        tx(() -> service.add(membership("next", "B", "N", 200, 300)));
        tx(() -> service.add(membership("disabled", "B", "N", 100, 200).toBuilder()
                .itemStatus("DISABLED")
                .build()));

        assertEquals(Map.of(), at(99));
        assertEquals(Map.of("A", 1L), at(100));
        assertEquals(Map.of("A", 1L), at(199));
        assertEquals(Map.of("B", 1L), at(200));
        assertEquals(Map.of(), at(300));
        assertEquals(List.of("disabled", "first", "next"), membershipIds("DEPT", "u1"));
    }

    /** 과거 저장값 null과 0은 종료 기준값 직전까지 유효하며, 시작이 누락된 일반 소속은 제외한다. */
    @Test
    void appliesLegacyEndTimeAndExcludesMissingStart() {
        tx(() -> service.add(membership("open", "A", "N", 100, 200)));
        tx(() -> service.add(membership("zero", "B", "N", 100, 200)));
        tx(() -> {
            em.find(HrGroupUserEntity.class, "open").setEndTime(null);
            em.find(HrGroupUserEntity.class, "zero").setEndTime(0L);
            return null;
        });
        assertEquals(Map.of("A", 1L, "B", 1L), at(CmConst.Date.END_TIME - 1));
        assertEquals(Map.of(), at(CmConst.Date.END_TIME));
        tx(() -> {
            em.find(HrGroupUserEntity.class, "zero").setStartTime(null);
            return null;
        });
        assertEquals(Map.of("A", 1L), at(150));
    }

    private Map<String, Long> at(long instant) {
        return at("DEPT", instant);
    }

    private Map<String, Long> at(String type, long instant) {
        HrGroupUserJPARepository repository =
                new JpaRepositoryFactory(em).getRepository(HrGroupUserJPARepository.class);
        return counts(tx(() -> repository.findUserCount(type, instant, CmConst.Date.END_TIME)));
    }

    private Map<String, Long> counts(List<KeyValueDTO<Long>> rows) {
        return rows.stream().collect(Collectors.toMap(KeyValueDTO::getKey, KeyValueDTO::getValue));
    }

    private List<String> membershipIds(String type, String userOid) {
        return tx(() -> service.groupList(type, userOid).stream()
                .map(HrGroupUser.DTO::getOid)
                .sorted()
                .toList());
    }

    /** 같은 자료의 목록과 페이지에서 행 수에 따라 발생하는 사용자 연관 조회와 페이지 정보를 대조한다. */
    @Test
    void comparesListAndPageQueries() {
        tx(() -> service.add(membership("a", "A", "N", 100, 200)));
        HrGroupUser.DTO second = membership("b", "B", "N", 100, 200);
        tx(() -> service.add(second.toBuilder().userOid("u2").build()));

        Statistics stats = factory.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        for (int size : List.of(1, 2)) {
            SearchParam.Builder query = SearchParam.builder();
            if (size == 1) {
                query.addColumn("groupOid", "A");
            }
            SearchParam list = query.addSort("oid", SortOrderType.ASC).build();
            stats.clear();
            List<HrGroupUser.DTO> rows = tx(() -> service.list(list));
            checkQueries(stats, "list", size, 1, 0);
            assertEquals(size, rows.size());
            assertEquals("u1", rows.getFirst().getUserName());
            assertNull(rows.getFirst().getGroup());

            stats.clear();
            PageResult<HrGroupUser.DTO> page = tx(() -> service.listWithPage(pageRequest(0, size)));
            // 기존 페이지는 본문·전체 건수와 서로 다른 사용자별 조회가 있다. 추가 조회는 허용하지 않는다.
            checkQueries(stats, "page", size, 2 + size, size);
            assertEquals(0, page.getPage());
            assertEquals(size, page.getSize());
            assertEquals(2L, page.getTotalCount());
            assertEquals(List.of("a", "b").subList(0, size), ids(page.getList()));
            assertEquals(ids(rows), ids(page.getList()));
            HrGroupUser.DTO last = page.getList().getLast();
            assertEquals("u" + size, last.getUser().getOid());
        }

        PageResult<HrGroupUser.DTO> empty = tx(() -> service.listWithPage(pageRequest(1, 2)));
        assertEquals(1, empty.getPage());
        assertEquals(2L, empty.getTotalCount());
        assertEquals(List.of(), empty.getList());
    }

    private SearchParam pageRequest(int page, int size) {
        return SearchParam.builder()
                .needPage(true)
                .page(page)
                .size(size)
                .addSort("oid", SortOrderType.ASC)
                .build();
    }

    private List<String> ids(List<HrGroupUser.DTO> rows) {
        return rows.stream().map(HrGroupUser.DTO::getOid).toList();
    }

    private void checkQueries(Statistics stats, String kind, int size, int maxSql, int maxFetches) {
        long statements = stats.getPrepareStatementCount();
        long fetches = stats.getEntityFetchCount();
        assertTrue(statements > 0 && statements <= maxSql);
        assertTrue(fetches <= maxFetches);
        System.out.println(kind + " rows=" + size + " statements=" + statements + " fetches=" + fetches);
    }

    /** 같은 사용자라도 소속에는 표시값만 담고 직접 조회는 원문 요청에 따라 암호문을 구분한다. */
    @Test
    void separatesMembershipContactsFromDirectLookup() {
        tx(() -> {
            HrUserEntity user = em.find(HrUserEntity.class, "u1");
            user.setUserEmail("u***@example.test");
            user.setUserEmailEnc("test:user@example.test");
            user.setUserAlias("alias");
            return null;
        });
        tx(() -> service.add(membership("a", "A", "N", 100, 200)));

        HrUser.DTO display = tx(() -> users.get("u1", false));
        HrUser.DTO original = tx(() -> users.get("u1", true));
        assertEquals("u***@example.test", display.getUserEmail());
        assertEquals("test:user@example.test", display.getUserEmailEnc());
        assertEquals("user@example.test", original.getUserEmail());
        assertNull(original.getUserEmailEnc());
        for (boolean origin : List.of(false, true)) {
            SearchParam search = SearchParam.builder().isOrigin(origin).build();
            HrGroupUser.DTO row = tx(() -> service.list(search).getFirst());
            assertEquals("u1", row.getUserName());
            assertEquals("alias", row.getUser().getUserAlias());
            assertEquals(display.getUserEmail(), row.getUser().getUserEmail());
            assertNull(row.getUser().getUserEmailEnc());
            assertNull(row.getGroup());
        }
    }

    /** 연관이 없는 소속과 선택적으로 그룹을 포함하는 변환에서 미설정 필드와 직접 조회 전용 필드를 구분한다. */
    @Test
    void keepsGroupDetailsOutOfNestedProjection() {
        tx(() -> {
            HrGroupEntity stored = em.find(HrGroupEntity.class, "A");
            stored.setFullPath("/A");
            stored.setOwnerOid("owner");
            stored.setNodeDepth(1);
            return null;
        });
        HrGroup.DTO direct = tx(() -> groups.get("A"));
        assertEquals("/A", direct.getFullPath());
        assertEquals("owner", direct.getOwnerOid());
        assertEquals(1, direct.getNodeDepth());

        Projection projection = new Projection();
        HrGroupUserEntity relation = new HrGroupUserEntity();
        assertNull(projection.withGroup(null));
        assertNull(projection.withGroup(relation).getUser());
        assertNull(projection.withGroup(relation).getGroup());
        HrGroupEntity group = new HrGroupEntity();
        group.setOid("A");
        group.setGroupName("부서");
        group.setFullPath("/A");
        group.setOwnerOid("owner");
        group.setNodeDepth(1);
        relation.setHrGroup(group);

        HrGroup.DTO nested = projection.withGroup(relation).getGroup();
        assertEquals("A", nested.getOid());
        assertEquals("부서", nested.getGroupName());
        assertNull(nested.getOwnerOid());
        assertNull(nested.getFullPath());
        assertNull(nested.getNodeDepth());
    }

    /** 저장소 호출 없이 보호된 연관 변환만 확인한다. */
    private static final class Projection extends HrGroupUserJPAdapterRepository {
        Projection() {
            super(null, null, null, null, null);
        }

        HrGroupUser.DTO withGroup(HrGroupUserEntity relation) {
            return convertToDTO(relation, true, true);
        }
    }
}
