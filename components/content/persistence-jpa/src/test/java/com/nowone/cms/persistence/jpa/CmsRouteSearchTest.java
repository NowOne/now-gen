package com.nowone.cms.persistence.jpa;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.jpa.entity.CmsBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentBoardEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentPubEventEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.persistence.jpa.repository.CmsRouteJPARepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

class CmsRouteSearchTest {

    /** 공개 글이 두 게시판에 속해도 한 건으로 세며, 페이지와 합산한 건수·본문을 한 번에 조회해야 한다. */
    @Test
    void searchesOnlyPublishedRoutesAndCountsBeforePaging() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(
                CmsRouteEntity.class,
                CmsContentEntity.class,
                CmsContentRevisionEntity.class,
                CmsContentPubEventEntity.class,
                CmsBoardEntity.class,
                CmsContentBoardEntity.class)) {
            support.inTransaction(em -> {
                seed(em);
                CmsRouteJPAdapterRepository repository = new CmsRouteJPAdapterRepository(
                        support.createRepository(em, CmsRouteJPARepository.class),
                        em,
                        new ModelMapper(),
                        () -> "unused");
                CmsRoute.Site site = new CmsRoute.Site("ko", null, List.of("news", "notice"));
                Statistics stats = em.getEntityManagerFactory()
                        .unwrap(SessionFactory.class)
                        .getStatistics();
                stats.setStatisticsEnabled(true);
                stats.clear();
                CmsRoute.Results first = repository.search(site, "Te%_", 0, 1);
                assertEquals(2, first.total());
                assertEquals(List.of(new CmsRoute.Hit("/post", "news", "te%_st", null)), first.items());
                // 검색 한 번과 화면에 표시할 대표 게시판 일괄 조회 한 번만 필요하다.
                assertEquals(2, stats.getPrepareStatementCount());
                assertEquals(
                        List.of(new CmsRoute.Hit("/page", null, "page", "TE%_")),
                        repository.search(site, "Te%_", 1, 1).items());
                assertEquals(new CmsRoute.Results(2, List.of()), repository.search(site, "Te%_", 2, 1));
                assertEquals(
                        1,
                        repository
                                .search(new CmsRoute.Site("ko", null, List.of()), "Te%_", 0, 10)
                                .total());
                assertEquals(0, repository.search(site, "draft", 0, 10).total());
                return null;
            });
        }
    }

    /** 복수 게시판 매핑과 발행 중단을 섞어도 대상 게시판 안의 허용된 공개본만 한 번씩 조회한다. */
    @Test
    void boardListAndDetailSharePublishedScope() {
        try (CmsJpaTestSupport support = CmsJpaTestSupport.create(
                CmsRouteEntity.class,
                CmsContentEntity.class,
                CmsContentRevisionEntity.class,
                CmsContentPubEventEntity.class,
                CmsBoardEntity.class,
                CmsContentBoardEntity.class)) {
            support.inTransaction(em -> {
                seed(em);
                CmsRouteJPAdapterRepository repository = new CmsRouteJPAdapterRepository(
                        support.createRepository(em, CmsRouteJPARepository.class),
                        em,
                        new ModelMapper(),
                        () -> "unused");
                CmsRoute.Site notice = new CmsRoute.Site("ko", "notice", List.of("news", "notice"));
                Statistics stats = em.getEntityManagerFactory()
                        .unwrap(SessionFactory.class)
                        .getStatistics();
                stats.setStatisticsEnabled(true);
                stats.clear();
                assertEquals(
                        List.of("post", "wild"),
                        repository.siteResults(notice, null, 0, 20).stream()
                                .map(row -> row.getContent().getOid())
                                .toList());
                assertEquals(1, stats.getPrepareStatementCount());
                assertEquals(
                        "te%_st",
                        repository
                                .siteResults(notice, "/post", 0, 1)
                                .getFirst()
                                .getContent()
                                .getCntTitle());
                assertEquals(2, stats.getPrepareStatementCount());
                for (String path : List.of("/staff", "/mixed", "/stopped", "/page", "/private")) {
                    assertEquals(List.of(), repository.siteResults(notice, path, 0, 1));
                }
                return null;
            });
        }
    }

    private void seed(EntityManager em) {
        em.createNativeQuery("""
                insert into now_cms_board (oid, board_type, board_name, item_status) values
                  ('notice','NOTICE','notice','ENABLED'), ('news','NEWS','news','ENABLED'),
                  ('outside','NOTICE','outside','ENABLED'), ('staff','STAFF','staff','DISABLED')
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_cnt (oid,cnt_type,cnt_status,cnt_title,owner_user_oid,live_rev_oid,item_status)
                select id, case when id='page' then 'PAGE' else 'POST' end, 'DRAFT','draft','owner',id,'ENABLED'
                from (values ('post'),('page'),('private'),('mixed'),('staff'),('stopped'),('wild')) x(id)
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_cnt_rev (oid,cnt_oid,version_no,cnt_title,cnt_summary,body_format,cnt_body,item_status)
                select oid,oid,1,case oid when 'page' then 'page' when 'wild' then 'test' else 'te%_st' end,
                  case when oid='page' then 'TE%_' end,'HTML','text','ENABLED' from now_cms_cnt
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_route (oid,cnt_locale,cnt_path,cnt_oid,primary_yn,item_status)
                select oid,'ko','/' || oid,oid,'Y','ENABLED' from now_cms_cnt
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_cnt_board (oid,cnt_oid,board_oid,primary_yn,item_status)
                select oid,oid,'notice','Y','ENABLED' from now_cms_cnt where oid not in ('private','page')
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_cnt_board (oid,cnt_oid,board_oid,primary_yn,item_status) values
                  ('second','post','news','N','ENABLED'), ('restricted','mixed','outside','N','ENABLED'),
                  ('internal','staff','staff','N','DISABLED'), ('other','private','outside','Y','ENABLED')
                """).executeUpdate();
        em.createNativeQuery("""
                insert into now_cms_cnt_pub_evt (oid,cnt_oid,rev_oid,pub_status,published_time,sched_key)
                values ('end','stopped','stopped','UNPUBLISHED',2,'end'), ('ok','post','post','PUBLISHED',1,'ok')
                """).executeUpdate();
    }
}
