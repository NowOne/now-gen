package com.nowone.cm.data.jpa.persistence.abst;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.persistence.CmTreeRepository;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import jakarta.persistence.EntityManager;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

/**
 * JPA 사용시 상속 받는 추상 클래스. 몇 개의 메소드를 자동으로 생성 시켜 준다.
 *
 * @author 		나우원(NowOne)
 * @version 	2.0
 * @param <D>
 * @param <E> JPA Entity
 * @param <ID> JPA Entity ID
 *
 *  [ Modification Information ]
 */
public abstract class AbstractTreeJPAAdapter<D, E, ID extends Serializable> extends AbstractJPAAdapter<D, E, ID>
        implements CmTreeRepository<D, ID> {

    protected final String parentUseYnCountQuery;

    protected final String selfAndChildrenUseYnCountQuery;

    protected final String changeSelfAndChildrenStatusQuery;

    protected final String updateChildrenGroupPath;

    protected AbstractTreeJPAAdapter(
            Class<D> dtoClass,
            Class<E> entityClass,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            @Value("${query.cmm.tree.parent.status.count:}") String parentUseYnCountQuery,
            @Value("${query.cmm.tree.self.children.useyn.count:}") String selfAndChildrenUseYnCountQuery,
            @Value("${query.cmm.tree.change.self.children.status:}") String changeSelfAndChildrenStatusQuery,
            @Value("${query.cmm.tree.children.path.update:}") String updateChildrenGroupPath) {
        super(dtoClass, entityClass, entityManager, modelMapper, idGenerator);

        this.parentUseYnCountQuery = resolveQuery("parentUseYnCountQuery", parentUseYnCountQuery);
        this.selfAndChildrenUseYnCountQuery =
                resolveQuery("selfAndChildrenUseYnCountQuery", selfAndChildrenUseYnCountQuery);
        this.changeSelfAndChildrenStatusQuery =
                resolveQuery("changeSelfAndChildrenStatusQuery", changeSelfAndChildrenStatusQuery);
        this.updateChildrenGroupPath = resolveQuery("updateChildrenGroupPath", updateChildrenGroupPath);
    }

    /**
     * tree table name
     * @return
     */
    protected abstract String getTableName();

    /**
     * ${now_tree_table}를 테이블 이름으로 변경
     * @param query
     * @return
     */
    protected String resolveQuery(String name, String query) {

        if (StringCheck.isEmpty(query)) {
            return "";
        }

        return resolveTemplateQuery(query, "[tree_table_name]", getTableName());
    }

    /**
     * 자식에 useYn 개수
     * @param oid
     * @param useYn
     * @return
     */
    @Override
    @Transactional(readOnly = true)
    public long countSelfAndChildrenUseYn(ID oid, String useYn) {

        String itemStatus = CmConst.ItemStatus.fromUseYn(useYn);

        Map<String, Object> params = Map.of("oid", oid, "itemStatus", itemStatus);

        return this.countNativeQuery(selfAndChildrenUseYnCountQuery, params);
    }

    /**
     * 부모에 useYn 개수
     * @param oid
     * @param useYn
     * @return
     */
    @Override
    @Transactional(readOnly = true)
    public long countParentUseYn(ID oid, String useYn) {

        List<String> itemStatusList = CmConst.ItemStatus.listUseYn(useYn);

        Map<String, Object> params = Map.of("oid", oid, "itemStatus", itemStatusList);

        return this.countNativeQuery(parentUseYnCountQuery, params);
    }

    /**
     * 자식의 모든 useYn변경
     * @param oid
     * @param useYn
     */
    @Override
    @Transactional
    public void changeSelfAndChildrenUseYn(ID oid, String useYn) {

        String itemStatus = CmConst.ItemStatus.fromUseYn(useYn);

        Map<String, Object> params = Map.of("oid", oid, "itemStatus", itemStatus, "updateTime", DateUtil.currentTime());

        this.updateNativeQuery(changeSelfAndChildrenStatusQuery, params);
    }

    /**
     * 자식의 모든 group path를 변경시킨다.
     * @param parentOid
     * @param depthOffset 변경된 depth 차이 (new - old)
     */
    @Override
    @Transactional
    public int updateChildrenPath(ID parentOid, int depthOffset) {

        Map<String, Object> params = Map.of("parentOid", parentOid, "depthOffset", depthOffset);

        return this.updateNativeQuery(updateChildrenGroupPath, params);
    }
}
