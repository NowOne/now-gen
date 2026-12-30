package com.nowone.am.persistence.jpa;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.criteria.JoinType;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AmPermissionJoinTest {

    private final AmRolePermJPAdapterRepository roles = new AmRolePermJPAdapterRepository(null, null, null, null);
    private final AmPermHashListJPAdapterRepository hashes =
            new AmPermHashListJPAdapterRepository(null, null, null, null);

    @Test
    void mapsPermissionLabelsWithoutChangingNestedPaths() {
        for (String column : new String[] {"permName", "permCode"}) {
            assertThat(roles.getJoinName(column)).isEqualTo("amPerm");
            assertThat(hashes.getJoinName(column)).isEqualTo("amPerm");
        }
        assertThat(roles.getJoinName(null)).isEqualTo("root");
        assertThat(hashes.getJoinName("permOid")).isEqualTo("root");
        assertThat(roles.getJoinName("other.name")).isEqualTo("other");
        assertThat(hashes.getJoinName("parent.owner.name")).isEqualTo("parent.owner");
    }

    @Test
    void isolatesFetchPlansBetweenQueries() {
        var expected = Map.of("amPerm", JoinType.INNER);
        var first = roles.getFetchJoin(null);
        assertThat(first).isEqualTo(expected);
        first.clear();
        assertThat(roles.getFetchJoin(null)).isEqualTo(expected);
        assertThat(hashes.getFetchJoin(null)).isEqualTo(expected);
    }
}
