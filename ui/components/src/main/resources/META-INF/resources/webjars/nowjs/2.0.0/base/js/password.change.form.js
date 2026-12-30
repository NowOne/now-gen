$(document).ready(function() {
    var innerJS = nowJS;
    
	$('#password-change-form').submit(function(event) { 
	
	    if( 'Y' == $('#delay_input').val() ) {
	       return true;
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
        	return false;
        }
		
		var publicKeyStr = $('#public-key').val();
		
		if( publicKeyStr && publicKeyStr.length > 10) {
			/* 공개키가 있을 경우 처리 */
			innerJS.setPublicKey(publicKeyStr);
			
			var keyInfo = innerJS.getKeyInfo(32, 12);
			var encKey = innerJS.encryptSymKey(keyInfo);
			
			var encPw = innerJS.encryptAES(pw.trim(), keyInfo);
			
            var encPw = innerJS.encryptAES(pw.trim(), keyInfo); 
            var encNewPw = innerJS.encryptAES(newPw.trim(), keyInfo);

            $("#input-encsymka").val(encKey);
	        $('#input-password-enc').val(encPw);
	        $('#input-new-password-enc').val(encNewPw);
	        
	        $('#input-password').val('');
	        $('#input-new-password').val('');
	        $('#input-confirm-password').val('');
	        
	        innerJS.removeKeyInfo(keyInfo);
		}
		
		return true; 
	});
});

