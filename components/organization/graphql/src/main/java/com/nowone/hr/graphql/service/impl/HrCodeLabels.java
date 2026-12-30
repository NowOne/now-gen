package com.nowone.hr.graphql.service.impl;

import com.nowone.share.inter.ShareModelInterService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** 선택 캐시를 변경하지 않고 목록에 실제로 남은 비활성 코드 이름만 유형별로 보완한다. */
final class HrCodeLabels {
    private HrCodeLabels() {}

    static Map<String, String> resolve(ShareModelInterService model, String type, Stream<String> references) {
        List<String> oids = references.filter(Objects::nonNull).distinct().toList();
        if (oids.isEmpty()) {
            return Map.of();
        }
        Map<String, String> active = model.getCodeMap(type);
        List<String> missing =
                oids.stream().filter(oid -> !active.containsKey(oid)).toList();
        if (missing.isEmpty()) {
            return active;
        }
        Map<String, String> names = new HashMap<>(active);
        model.listShareCode(missing).forEach((oid, code) -> {
            if (type.equals(code.getCodeType())) {
                names.put(oid, code.getCodeName());
            }
        });
        return names;
    }
}
