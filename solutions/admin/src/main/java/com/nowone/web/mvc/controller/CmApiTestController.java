package com.nowone.web.mvc.controller;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tree")
public class CmApiTestController {

    @Autowired
    private Environment env;

    @GetMapping("/root")
    public List<TreeNodeDto> getRootNodes() {
        List<TreeNodeDto> roots = new ArrayList<>();
        roots.add(new TreeNodeDto("1", "#", "부서 A", true));
        roots.add(new TreeNodeDto("2", "#", "부서 B", true));
        return roots;
    }

    @GetMapping("/children")
    public List<TreeNodeDto> getChildren(@RequestParam String id) {
        List<TreeNodeDto> children = new ArrayList<>();
        if ("1".equals(id)) {
            children.add(new TreeNodeDto("1-1", "1", "팀 A-1", false));
            children.add(new TreeNodeDto("1-2", "1", "팀 A-2", false));
        } else if ("2".equals(id)) {
            children.add(new TreeNodeDto("2-1", "2", "팀 B-1", false));
        }
        return children;
    }
}
