package com.nowone.cm.graphql.controller;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.LoggedInfoService;
import graphql.GraphQLContext;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.SchemaMapping;

/**
 * mutation 공통 클래스
 * @param <D>
 * @param <I>
 * @param <ID>
 */
public abstract class AbstractBaseMutationGqlController<D extends CmmDTO.DTO, I extends CmmDTO.Input, ID> {

    protected final GqlService<D, ID> service;

    protected final LoggedInfoService loggedInfoService;

    protected AbstractBaseMutationGqlController(GqlService<D, ID> service, LoggedInfoService loggedInfoService) {
        this.service = service;
        this.loggedInfoService = loggedInfoService;
    }

    protected abstract D inputToDTO(I input);

    protected abstract D idToDTO(ID oid);

    /** 호출자가 지정한 작성자와 수정자를 보존하고 비어 있는 필드만 채운다. */
    protected void applyAuditUser(I input) {
        var user = loggedInfoService.loginUser();
        if (user == null) return;

        if (input.getInsertUser() == null) input.setInsertUser(user.getOid());
        if (input.getUpdateUser() == null) input.setUpdateUser(user.getOid());
    }

    protected String loginUserOid() {
        var user = loggedInfoService.loginUser();
        return user == null ? null : user.getOid();
    }

    /**
     * 현재 선택한 회사(tenant) OID를 반환한다.
     *
     */
    protected String currentCompOid() {
        return GqlRequestContext.requireCompOid();
    }

    /**
     * 입력시 compOid 필요 여부
     * @return
     */
    protected boolean isCompOid() {
        return true;
    }

    protected void processInput(I input) {
        if (isCompOid()) {
            String compOid = currentCompOid();
            input.setCompOid(compOid);
        }
    }

    @SchemaMapping(field = "add")
    public D add(@Argument(name = "input") I input, GraphQLContext context) {

        processInput(input);

        D dto = inputToDTO(input);

        return service.add(dto);
    }

    @SchemaMapping(field = "edit")
    public D edit(@Argument(name = "input") I input, GraphQLContext context) {

        processInput(input);

        D dto = inputToDTO(input);

        return service.edit(dto);
    }

    @SchemaMapping(field = "remove")
    public D remove(@Argument(name = "oid") ID oid, GraphQLContext context) {
        D dto = idToDTO(oid);

        return service.remove(dto);
    }
}
