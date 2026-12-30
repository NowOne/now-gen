$(document).ready(function() {
	
    var innerJS = nowJS;
    
	$('#signin-form').submit(function(event) { 
		
		// prevent multi click
		try{
			var $submitBtn = $('button[type="submit"]', this);	
			
			if($submitBtn .length == 0) {
				$submitBtn = $('input[type="submit"]', this);	
			}
			
			$submitBtn.attr('disabled', 'disabled');
			
			setTimeout(function() { $submitBtn.removeAttr('disabled')}, 1000);
		} catch(e) {}
		 
		var userId = $('#input-userId').val();
	    var pw = $('#input-password').val();
	    
	    var alkId = $('#input-alk_id').val();
		
		if( innerJS.isEmptyString(userId) && innerJS.isEmptyString(alkId) ) {
            alert('User Id or Alk Id is Empty!');
            $("#input-userId").val('');
            return false;
        }
        
        var publicKeyStr = $('#public-key').val();
		
		if( publicKeyStr && publicKeyStr.length > 10) {
			/* 공개키가 있을 경우 처리 */
			innerJS.setPublicKey(publicKeyStr);
			
            var keyInfo = innerJS.getKeyInfo(32, 12);
            var encKey = innerJS.encryptSymKey(keyInfo);
            $("#input-encsymka").val(encKey); 
            
            if( !innerJS.isEmptyString(pw) ) {
                var encPw = innerJS.encryptAES(pw.trim(), keyInfo);
                $("#input-password-enc").val(encPw);
                $("#input-password").val('');
            }
                  
            if( !innerJS.isEmptyString(alkId) ) {
                var encAlkId = innerJS.encryptAES(alkId.trim(), keyInfo);
                $("#input-alk_id-enc").val(encAlkId);
                $('#input-alk_id').val('');
            }
            
            innerJS.removeKeyInfo(keyInfo);
	       
		}
		
		return true; 
	});
});

