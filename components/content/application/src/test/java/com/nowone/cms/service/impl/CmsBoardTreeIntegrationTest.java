package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cms.cmm.dto.CmsBoard;
import com.nowone.cms.service.CmsBoardService;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * 동일 게시판 이동의 row lock과 선언적 트랜잭션 원자성을 단일 H2 스키마에서 검증한다.
 * H2의 잠금 동작이 운영 DB와 동일하다고 단정하지 않는다.
 * 기본이 없는 회사의 서로 다른 대상 동시 setDefault는 자기 조정의 가시성 한계가 남으며 이 테스트의 보장 대상이 아니다.
 */
class CmsBoardTreeIntegrationTest {
    @Test
    void 동일대상_동시이동은_순차화되어_자손경로까지_일관된다() throws Exception {
        try (BoardTestSupport support = new BoardTestSupport()) {
            CmsBoardService cmsBoardService = support.service();
            cmsBoardService.add(BoardTestSupport.command("root", null));
            cmsBoardService.add(BoardTestSupport.command("left", null));
            cmsBoardService.add(BoardTestSupport.command("right", null));
            cmsBoardService.add(BoardTestSupport.command("target", "root"));
            cmsBoardService.add(BoardTestSupport.command("child", "target"));
            cmsBoardService.add(BoardTestSupport.command("grand", "child"));
            Long order = cmsBoardService.get("target").getSortOrder();
            CyclicBarrier barrier = new CyclicBarrier(2);
            ExecutorService executorService = Executors.newFixedThreadPool(2);
            try {
                // 시작만 맞춘다. 잠금 획득 뒤 장벽을 기다리면 테스트 자체가 교착된다.
                Future<CmsBoard.DTO> first = executorService.submit(() -> {
                    barrier.await(30, TimeUnit.SECONDS);
                    return cmsBoardService.move("target", "left");
                });
                Future<CmsBoard.DTO> second = executorService.submit(() -> {
                    barrier.await(30, TimeUnit.SECONDS);
                    return cmsBoardService.move("target", "right");
                });
                assertEquals("/left/target", first.get(30, TimeUnit.SECONDS).getFullPath());
                assertEquals("/right/target", second.get(30, TimeUnit.SECONDS).getFullPath());
            } finally {
                executorService.shutdownNow();
            }
            CmsBoard.DTO target = cmsBoardService.get("target");
            assertTrue(List.of("left", "right").contains(target.getParentOid()));
            assertEquals("/" + target.getParentOid() + "/target", target.getFullPath());
            assertEquals(1, target.getNodeDepth());
            assertEquals(order, target.getSortOrder());
            CmsBoard.DTO child = cmsBoardService.get("child");
            CmsBoard.DTO grand = cmsBoardService.get("grand");
            assertEquals(target.getFullPath() + "/child", child.getFullPath());
            assertEquals(target.getFullPath() + "/child/grand", grand.getFullPath());
            assertEquals(2, child.getNodeDepth());
            assertEquals(3, grand.getNodeDepth());
        }
    }
}
