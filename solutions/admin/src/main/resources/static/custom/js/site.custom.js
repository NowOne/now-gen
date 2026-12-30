/* ***********************************************************
 * 로딩 순서대로 실행 
 *********************************************************** */ 
;(function(window, $){
var innerJS = window.nowJS;
// start ================================================================  
innerJS.isDebug = true;

innerJS.web.selectCompany = function() {
    var selCpny = innerJS.getItem('session', '_sel_cpny');
    
    if(selCpny) {
        return JSON.parse(selCpny);
    }
    
};

innerJS.web.getCompOid = function() {
    var selCompInfo = this.selectCompany();
	if(!selCompInfo) {
		alert('회사 정보가 없습니다!');
		
		return null;
	}

	return selCompInfo.oid
    
};

innerJS.web.checkSettingsAndGo = function(isInit) {
    
    var selCompInfo = innerJS.web.selectCompany();
    if(selCompInfo) {
        // 선택된 회사 이름
        
        if(isInit) {
            $('#selected-company').text(selCompInfo.name);
        }
        return true;
    } 
    
    alert('관리할 회사 선택하세요. 페이지로 이동합니다.');
    
    if( !innerJS.web.isEqualUrl('/adm/corp-company')) {
                
        innerJS.web.checkAndPushPage('/adm/corp-company');
    }
    
    return false;
    
}


innerJS.web.pageFilter = function(params) {
    var isValid = innerJS.web.checkSettingsAndGo();
    
    if(!isValid) {
        return false;
    }
    
    return true;
};

/**
 * gql 호출전 마지막 ajax호출시 공통으로 처리해야 하는 부분 처리 
 
innerJS.gql.globalBeforeSend = function(gqlQuery) {  
    let operationName = gqlQuery.operationName;
    
    let variables = gqlQuery.variables;
    
    if(variables && variables.searchParam) {
        // 검색 변경
        variables.searchParam.columnList;
    }
    
    return gqlQuery;
};
*/

// end ================================================================
})(window, jQuery);



/* ***********************************************************
 * DOM 완료후 실행 
 *********************************************************** */ 
$(function() {
var innerJS = window.nowJS;
// start ================================================================    

/* 추후에 삭제 필요 TODO */
innerJS.setItem('session', '_sel_cpny', {"oid":"corpcompany0001","name":"나우원","id":"nowone"});

innerJS.web.checkSettingsAndGo(true);

// end ================================================================      
});

// 기존 레이아웃에서도 이 파일을 공유하므로 Vite 초기화 함수가 있을 때만 실행한다.
if (typeof window.nowJS.web.bootstrap === 'function') {
    window.nowJS.web.bootstrap();
}
