package com.nowone.cm.gen;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.data.info.EntityInfo;
import com.nowone.cm.data.info.FieldInfo;
import com.nowone.cm.gen.source.SourceInfo;
import com.nowone.cm.gen.source.generator.abst.AbstractDbmlGenerator;
import com.nowone.cm.gen.source.generator.abst.AbstractRepositoryRsocketControllerGenerator;
import com.nowone.cm.gen.source.generator.abst.AbstractRepositoryRsocketGenerator;
import com.nowone.cm.gen.source.generator.abst.AbstractSqlGenerator;
import com.nowone.cm.gen.source.generator.mvc.DbmlGenerator;
import com.nowone.cm.gen.source.generator.mvc.RepositoryRestControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.RepositoryRestGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceDefaultGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceEventGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceRestControllerGenerator;
import com.nowone.cm.gen.source.generator.mvc.ServiceRestGenerator;
import com.nowone.cm.gen.source.generator.mvc.SqlGenerator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResourceGeneratorTest {

    private final SourceInfo info = new SourceInfo(
            "hr", new EntityInfo("HrUser", "now_hr_user", List.of(new FieldInfo("oid", "String", true))));

    /** SQL과 DBML 문서는 모두 해당 업무의 영속성 모듈로 보낸다. */
    @Test
    void sqlAndDbmlBelongToPersistence() {
        assertThat(new SqlGenerator(info, "sql.txt").getSavePath())
                .isEqualTo("components/organization/persistence-jpa/doc/sql");
        assertThat(new DbmlGenerator(info, "dbml.txt").getSavePath())
                .isEqualTo("components/organization/persistence-jpa/doc/sql");
        assertThat(new AbstractSqlGenerator(info, "sql.txt") {}.getSavePath())
                .isEqualTo("components/organization/persistence-jpa/doc/sql");
        assertThat(new AbstractDbmlGenerator(info, "dbml.txt") {}.getSavePath())
                .isEqualTo("components/organization/persistence-jpa/doc/sql");
    }

    /** 단일 키를 두 REST 계층에서 똑같이 읽되 컨트롤러명과 클라이언트 주입 방식은 유지한다. */
    @Test
    void restNamesAndInputKeyRemainDistinct() {
        assertThat(new RepositoryRestControllerGenerator(info, "repository_rest_controller.txt").generate())
                .contains("class HrUserRestRepositoryController", "String oid = input.getOid();", "return oid;");
        assertThat(new ServiceRestControllerGenerator(info, "service_rest_controller.txt").generate())
                .contains("class HrUserServiceRestController", "String oid = input.getOid();", "return oid;");
        assertThat(new RepositoryRestGenerator(info, "repository_rest.txt").generate())
                .contains("@Qualifier(\"hrRestClient\")");
        assertThat(new ServiceRestGenerator(info, "service_rest.txt").generate())
                .contains("bean.hr.rest.client:hrRestClient");
    }

    /** 구현과 리스너는 저장소 별칭을 공유하더라도 저장할 파일과 패키지를 분리해야 한다. */
    @Test
    void serviceAndEventKeepTheirDestinations() {
        ServiceDefaultGenerator service = new ServiceDefaultGenerator(info, "service_default.txt");
        ServiceEventGenerator event = new ServiceEventGenerator(info, "service_event.txt");
        String bean = "${bean.hr.user.repository:hrUserJPAdapterRepository}";
        assertThat(service.getResourceName("hr", "User", "hrUser")).isEqualTo(bean);
        assertThat(event.getResourceName("hr", "User", "hrUser")).isEqualTo(bean);
        assertThat(service.getSavePath()).endsWith("/service/impl");
        assertThat(event.getSavePath()).endsWith("/service/event");
        assertThat(service.getFileName()).isEqualTo("DefaultHrUserService.java");
        assertThat(event.getFileName()).isEqualTo("HrUserEventListener.java");
    }

    @Test
    void rsocketKeepsTheKeyAndBeanNamesBeforeTemplateExpansion() {
        var repository = new AbstractRepositoryRsocketGenerator(info, "") {
            @Override
            public String getResourceName(String head, String name, String variable) {
                return head + "." + name + "." + variable;
            }

            @Override
            protected String processTemplate(Map<String, String> args) {
                return String.join("|", args.get("resouceName"), args.get("serviceName"), args.get("setterKey"));
            }
        };
        var controller = new AbstractRepositoryRsocketControllerGenerator(info, "") {
            @Override
            public String getControllerName(String variable) {
                return variable + "Controller";
            }

            @Override
            public String getResourceName(String head, String name, String variable) {
                return variable;
            }

            @Override
            protected String processTemplate(Map<String, String> args) {
                return String.join("|", args.get("controllerName"), args.get("inputGetterKey"), args.get("newId"));
            }
        };

        assertThat(repository.generate()).startsWith("hr.User.hrUser|hrUserRsocketFluxRepository|.oid(oid)");
        assertThat(controller.generate()).isEqualTo("hrUserController|String oid = input.getOid();|oid");
        assertThat(repository.getFileName()).isEqualTo("HrUserRsocketFluxRepository.java");
        assertThat(controller.getFileName()).isEqualTo("HrUserRsocketFluxRepositoryController.java");
    }
}
