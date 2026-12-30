;(function(window){
    "use strict";
    
let innerJS = window.nowJS;
if(!innerJS) {
    innerJS = {};
    window.nowJS = innerJS;
}
// start ================================================================

/**
 * window.crypto는 https 에서만 지원, http에서는 지원되지 않는다.
 */
function isWindowCrypto() {
    return window.crypto && window.crypto.subtle;
}

function initBwsToken(url, successCallback, errorCallback) {
    
    if(!isWindowCrypto()) {
        
        if(successCallback) {
            successCallback();
        }
        
        return;
    }
    
    var source = 'now_' + innerJS.generateRandom(16);
    innerJS.cmIndexDb.encrypt(source, function(encValue, value){
        
        console.log('initBwsToken');
        
        innerJS.ajaxPost(url+"api/bws/init", {bwsEncValue:encValue}, successCallback, errorCallback);
        
    });
}


function checkBwsToken(url, bwsEncValue, successCallback, errorCallback) {
    
    if(!isWindowCrypto()) {
            
        if(successCallback) {
            successCallback();
        }
        
        return;
    }
    
    innerJS.cmIndexDb.decrypt(
        bwsEncValue, 
        function(decValue){
           // 성공        
           console.log('checkBwsToken success');
           if(successCallback) {
               successCallback();
           }
        },
        function(err){
            
            // 실패 
            console.log('checkBwsToken failed');
            console.log(err);
            innerJS.ajaxPost(url +'api/bws/invalid',
                {},
                function() {
                    if(errorCallback) {
                        errorCallback(err);
                    } else {
                        location.href= url + 'error?error_description=invalid';
                    }
                },
                function() {
                    if(errorCallback) {
                        errorCallback(err);
                    } else {
                        location.href= url + 'error?error_description=invalid';
                    }
                },
            );
            
            
        }
    );
}

function checkOrInitBws(url, bwsEncValue, successCallback, errorCallback) {
    
    if(bwsEncValue && bwsEncValue !== '') {
        checkBwsToken(url, bwsEncValue, successCallback, errorCallback);
    } else {
        initBwsToken(url, successCallback, errorCallback);
    }
}

innerJS.initBwsToken = initBwsToken;
innerJS.checkBwsToken = checkBwsToken;
innerJS.checkOrInitBws = checkOrInitBws;

/*[[@{/}]]*/
// end =====================================================
})(window);
