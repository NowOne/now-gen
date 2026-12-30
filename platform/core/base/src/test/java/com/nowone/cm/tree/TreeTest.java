package com.nowone.cm.tree;

import com.nowone.cm.tree.impl.AdminLTEPathNodeService;
import com.nowone.cm.util.UuidUtil;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class TreeTest {

    @Test
    public void test_renderHtml() {

        PathNodeService treeService = new AdminLTEPathNodeService();

        List<CmPathNode> list = new ArrayList<>();
        CmPathNode node1 = new CmPathNode("1", "Batch", null);
        node1.setI18n("bactc.title");
        CmPathNode node2 = new CmPathNode("2", "실행 목록", "1");
        CmPathNode node3 = new CmPathNode("3", "저장 목록", "1");
        CmPathNode node4 = new CmPathNode("4", "새로운 Batch 입력", "3");
        CmPathNode node5 = new CmPathNode("5", "Job 실행 기록", "3");
        node5.setI18n("job.title");
        node5.setPath("/adm/test1");
        node5.setIcon("bi-speedometer");

        CmPathNode node6 = new CmPathNode("6", "root2", null);
        CmPathNode node7 = new CmPathNode("7", "Job 실행 기록", "6");
        CmPathNode node8 = new CmPathNode("8", "Job 실행 기록", "6");

        list.add(node1);
        list.add(node2);
        list.add(node3);
        list.add(node4);
        list.add(node5);
        list.add(node6);
        list.add(node7);
        list.add(node8);

        String html = treeService.render(list, null, false);

        System.out.println(html);
    }

    @Test
    public void test_uuidV7() {
        System.out.println(UuidUtil.v7ToCBase32());
    }
}
