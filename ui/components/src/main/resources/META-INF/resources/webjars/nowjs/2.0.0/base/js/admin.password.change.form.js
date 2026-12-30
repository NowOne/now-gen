$(document).ready(function() {
    var innerJS = nowJS;
    
    async function submitWithWebCrypto(event) {
        event.preventDefault(); // 페이지 새로고침 방지
        
        if( 'Y' == $('#delay_input').val() ) {
           event.target.submit();
           return;
        }
        
        // prevent multi click
        try{
            var $submitBtn = $('button[type="submit"]', this);  
            
            if($submitBtn.length == 0) {
                $submitBtn = $('input[type="submit"]', this);   
            }
            
            $submitBtn.attr('disabled', 'disabled');
            
            setTimeout(function() { $submitBtn.removeAttr('disabled')}, 1000);
        } catch(e) {}
        
        var pw = $('#input-password').val();
        var newPw = $('#input-new-password').val();
        var confirmPw = $('#input-confirm-password').val();
        
        if( newPw !== confirmPw ) {
            alert('Passwords not Match!')
            return;
        }
        
        var publicKeyStr = $('#public-key').val();
        
        if( publicKeyStr && publicKeyStr.length > 10) {
            /* 공개키가 있을 경우 처리 */
            let keyInfo = await innerJS.webCrypto.getKeyInfo(32, 12, true);
            
            const encPw = await innerJS.webCrypto.encryptAES(pw, keyInfo);
            
            $("#input-password-enc").val(encPw);
            $("#input-password").val('');

            const encNewPw = await innerJS.webCrypto.encryptAES(newPw, keyInfo, true);
            
            $("#input-new-password-enc").val(encNewPw);
            $("#input-new-password").val('');
            $('#input-confirm-password').val('');
            
            let publicKeyStr = $('#public-key').val();
            let rsaPublicKey = await innerJS.webCrypto.toPublicKey(publicKeyStr);
                        
            const encsymka = await innerJS.webCrypto.encryptSymKey(keyInfo, rsaPublicKey);
            
            $("#input-encsymka").val(encsymka); 
                        
            innerJS.webCrypto.removeKeyInfo(keyInfo);
            keyInfo = null;           
        }
        
        event.target.submit();
    }
    
    $('#password-change-form').submit(submitWithWebCrypto);
});

