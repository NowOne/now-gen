$(document).ready(function() {
	
    var innerJS = nowJS;
    
    // 익명 화면에서 직접 고른 언어만 로그인까지 유지한다.
    const language = innerJS.getItem('session', 'selectedLangOwner') ? null : innerJS.getItem('session', 'selectedLang');
    innerJS.clearAllStorage();
    if (language === 'ko' || language === 'en') innerJS.setItem('session', 'selectedLang', language);
    
    async function submitWithWebCrypto(event) {
        event.preventDefault(); // 페이지 새로고침 방지
        
        try{
            // prevent multi click
            let $submitBtn = $('button[type="submit"]', this);  
            
            if($submitBtn .length == 0) {
                $submitBtn = $('input[type="submit"]', this);   
            }
            
            $submitBtn.attr('disabled', 'disabled');
            
            setTimeout(function() { $submitBtn.removeAttr('disabled')}, 1000);
        } catch(e) {}
         
        const userId = $('#input-userId').val();
        const pw = $('#input-password').val();
        
        if( innerJS.isEmptyString(userId)) {
            alert('User Id is Empty!');
            $("#input-userId").val('');
            return ;
        }
        
        var tabId = innerJS.newTabId();
        $("#input-tabId").val(tabId);
        
        
        const publicKeyStr = $('#public-key').val();
        
        if( publicKeyStr && publicKeyStr.length > 10) {

            let keyInfo = await innerJS.webCrypto.getKeyInfo(32, 12, true);
            
            if( !innerJS.isEmptyString(userId) ) {
                
                const encUserId = await innerJS.webCrypto.encryptAES(userId, keyInfo, true);
                
                $("#input-userId-enc").val(encUserId);
                $("#input-userId").val('');
            }
            
            if( !innerJS.isEmptyString(pw) ) {
                            
                const encPw = await innerJS.webCrypto.encryptAES(pw, keyInfo, true);
                
                $("#input-password-enc").val(encPw);
                $("#input-password").val('');
            }
            
            // 2차 인증 있으면       
            if( 'Y' == $('#input-tf_bol').val() ) {
                var tfVal = $('#input-tf_val').val();
    
                const encTfVal = await innerJS.webCrypto.encryptAES(tfVal, keyInfo, true);
                
                $("#input-tf_val-enc").val(encTfVal);
                $("#input-tf_val").val('');
            }
            
            let publicKeyStr = $('#public-key').val();
            let rsaPublicKey = await innerJS.webCrypto.toPublicKey(publicKeyStr);
            
            const encsymka = await innerJS.webCrypto.encryptSymKey(keyInfo, rsaPublicKey);
            
            $("#input-encsymka").val(encsymka); 
            
            innerJS.webCrypto.removeKeyInfo(keyInfo);
            keyInfo = null;        
        }
        
        event.target.submit();
        
    }
    
    $('#signin-form').submit(submitWithWebCrypto);
});

