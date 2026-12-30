package com.nowone.cm.passwd.abst;

import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswdConst;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.PwEncodeDTO;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class AbstractPasswordEncoderFactory implements PasswordEncoderFactory {

    private Map<String, IPasswordEncoder> encoderMap;

    public AbstractPasswordEncoderFactory(IPasswordEncoder defalutEncoder) {
        Map<String, IPasswordEncoder> map = new HashMap<>();
        map.put(PasswdConst.DEFAULT_PASSWD_ENCODER, defalutEncoder);

        encoderMap = Collections.unmodifiableMap(map);
    }

    public AbstractPasswordEncoderFactory(Map<String, IPasswordEncoder> encodeMap) {
        encoderMap = Collections.unmodifiableMap(new HashMap<>(encodeMap));
    }

    @Override
    public IPasswordEncoder getPasswordEncoder(PwEncodeDTO dto) {
        Objects.requireNonNull(dto, "PwEncodeDTO must not be null");

        if (encoderMap.size() == 1 && encoderMap.containsKey(PasswdConst.DEFAULT_PASSWD_ENCODER)) {
            // encoder 개수가 하나이고 DEFAULT_PASSWD_ENCODER 이름으로 등록 되어 있으면;
            return encoderMap.get(PasswdConst.DEFAULT_PASSWD_ENCODER);
        }

        IPasswordEncoder encoder = encoderMap.get(dto.getKey());
        if (encoder == null) {
            throw new IllegalArgumentException("No IPasswordEncoder registered for key: " + dto.getKey());
        }
        return encoder;
    }
}
