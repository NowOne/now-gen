$(document).ready(function() {
    var innerJS = nowJS;
    
	$('#two-factor-form').submit(function(event) { 
		
		// prevent multi click
		try{
			var $submitBtn = $('button[type="submit"]', this);	
			
			if($submitBtn .length == 0) {
				$submitBtn = $('input[type="submit"]', this);	
			}
			
			$submitBtn.attr('disabled', 'disabled');
			
			setTimeout(function() { $submitBtn.removeAttr('disabled')}, 1000);
		} catch(e) {}
		
		var tfVal = $('#input-tf_val').val();
	     
		if( isEmptyString(tfVal)) {
        	alert('two factor is Empty!');
        	$("#input-tf_val").val('');
        	return false;
        }

		var publicKeyStr = $('#public-key').val();
		
		if( publicKeyStr && publicKeyStr.length > 10) {
			/* 공개키가 있을 경우 처리 */
			innerJS.setPublicKey(publicKeyStr);
            
            var keyInfo = innerJS.genKey(32);
            var encKey = innerJS.encryptJavaPKI(keyInfo.keyStr);
            $("#input-encsymka").val(encKey); 
            
			var encTfVal = innerJS.encryptUtf8AES(tfVal.trim(), keyInfo);
	
	        $("#input-tf_val-enc").val(encTfVal);        
	        $("#input-tf_val").val('');
		}
		
		return true; 
	});
});

