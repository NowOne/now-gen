-- 관리자 메뉴와 같은 권한으로 누락된 예제 경로만 추가한다.
INSERT INTO now_am_resource
    (oid, client_oid, res_type, res_id, res_name, res_url, perm_hash_oid, sort_order,
     node_depth, full_path, item_status, insert_user, insert_time, update_user, update_time)
SELECT 'demo' || route, client_oid, res_type, 'demo' || route, route, '/adm/' || route,
       perm_hash_oid, sort_order, node_depth, '/demo' || route, item_status, insert_user, insert_time, update_user, update_time
FROM now_am_resource
CROSS JOIN (VALUES ('tree'), ('test1'), ('select-company')) AS pages(route)
WHERE oid='res_menu_0000'
AND NOT EXISTS (SELECT 1 FROM now_am_resource r WHERE r.res_url='/adm/' || pages.route);
