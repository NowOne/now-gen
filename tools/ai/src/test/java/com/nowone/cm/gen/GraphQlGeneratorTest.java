package com.nowone.cm.gen;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.mvc.GqlControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlMutationControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.GqlQueryControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.GraphQlGenerator;
import com.nowone.cm.gen.source.generator.mvc.GraphQlSchemeGenerator;
import com.nowone.cm.gen.source.generator.mvc.GraphQlTestGenerator;
import graphql.parser.Parser;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import graphql.validation.Validator;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class GraphQlGeneratorTest {
    private final SourceInfo info = new SourceInfo(
            "hr",
            new EntityInfo(
                    "HrGroup",
                    "now_hr_group",
                    List.of(
                            new FieldInfo("groupOid", "String", true),
                            new FieldInfo("active", "Boolean"),
                            new FieldInfo("rank", "Integer", true)),
                    EntityInfo.TREE_TYPE));

    /** 복합 키 사이에 일반 필드를 넣어 두 스키마의 키 순서, 입력 타입과 트리 전용 동작을 확인한다. */
    @Test
    void preservesSchemaVariantsAndCompositeKeyOrder() {
        GraphQlGenerator schema = new GraphQlGenerator(info, "graphql.txt");
        GraphQlSchemeGenerator extension = new GraphQlSchemeGenerator(info, "graphql_scheme.txt");

        assertThat(schema.getSavePath()).isEqualTo("components/organization/graphql/src/main/resources/graphqlall/hr");
        assertThat(schema.getFileName()).isEqualTo("hr.group.graphqls");
        assertThat(schema.generate())
                .contains("groupOid: ID!\n    active: Boolean\n    rank: ID!")
                .contains("groupOid: String\n    active: Boolean\n    rank: Int")
                .contains("get(groupOid: String!, rank: Int!): HrGroup")
                .contains("changeParentOrder(");
        assertThat(extension.getSavePath())
                .isEqualTo("components/organization/graphql/src/main/resources/graphqlall/hr");
        assertThat(extension.getFileName()).isEqualTo("hr.group.scheme.graphqls");
        assertThat(extension.generate()).contains("getHrGroup(groupOid: String!, rank: Int!): HrGroup");
    }

    /** 복합 키가 있는 인사 그룹의 예제마다 GraphQL 문법, 입력 이름과 변수의 숫자·불리언 표현을 확인한다. */
    @Test
    void rendersExecutableExamples() throws IOException {
        String sdl = String.join(
                "\n",
                new ClassPathResource("graphqlall/root.schema.graphqls").getContentAsString(StandardCharsets.UTF_8),
                new ClassPathResource("graphqlall/common.graphqls").getContentAsString(StandardCharsets.UTF_8),
                new GraphQlGenerator(info, "graphql.txt").generate());
        GraphQLSchema schema = UnExecutableSchemaGenerator.makeUnExecutableSchema(new SchemaParser().parse(sdl));
        String examples = new GraphQlTestGenerator(info, "graphql_test.txt").generate();
        String[] operations = examples.split("(?m)(?=^(?:query|mutation) )");
        assertThat(operations).hasSize(10);
        for (String operation : operations) {
            String[] parts = operation.split("\n\n(?=\\{)", 2);
            assertThat(new Validator().validateDocument(schema, Parser.parse(parts[0]), Locale.ROOT))
                    .as(parts[0])
                    .isEmpty();
            if (!parts[0].contains("$")) continue;
            JsonObject variables = JsonParser.parseString(parts[1]).getAsJsonObject();
            if (parts[0].contains("$input")) {
                JsonObject input = variables.getAsJsonObject("input");
                assertThat(input.getAsJsonPrimitive("active").isBoolean()).isTrue();
                assertThat(input.getAsJsonPrimitive("rank").isNumber()).isTrue();
            } else if (parts[0].contains("$rank")) {
                assertThat(variables.keySet()).containsExactlyInAnyOrder("groupOid", "rank");
                assertThat(variables.getAsJsonPrimitive("rank").isNumber()).isTrue();
            } else {
                assertThat(variables.keySet()).containsExactly("searchParam");
            }
        }
    }

    /** 통합 컨트롤러의 복합 키 인자와 분리 컨트롤러의 식별자·파일명·템플릿을 구별한다. */
    @Test
    void keepsControllerIdentities() {
        GqlControllerGenerator combined = new GqlControllerGenerator(info, "gql_controller.txt");
        GqlQueryControllerGenerator query = new GqlQueryControllerGenerator(info, "gql_query_controller.txt");
        GqlMutationControllerGenerator mutation =
                new GqlMutationControllerGenerator(info, "gql_mutation_controller.txt");

        assertThat(combined.generate())
                .contains("@Argument(name = \"groupOid\") String groupOid, @Argument(name = \"rank\") Integer rank");
        assertThat(query.getId()).isEqualTo("QueryGqlController");
        assertThat(query.getFileName()).isEqualTo("HrGroupQueryGqlController.java");
        assertThat(query.generate()).contains("class HrGroupQueryGqlController");
        assertThat(mutation.getId()).isEqualTo("MutationGqlController");
        assertThat(mutation.getFileName()).isEqualTo("HrGroupMutationGqlController.java");
        assertThat(mutation.generate()).contains("class HrGroupMutationGqlController");
        assertThat(query.getSavePath()).isEqualTo(mutation.getSavePath()).isEqualTo(combined.getSavePath());
    }
}
