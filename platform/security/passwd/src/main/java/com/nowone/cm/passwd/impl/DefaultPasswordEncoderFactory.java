package com.nowone.cm.passwd.impl;

import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.abst.AbstractPasswordEncoderFactory;
import java.util.Map;

public class DefaultPasswordEncoderFactory extends AbstractPasswordEncoderFactory {

    public DefaultPasswordEncoderFactory(IPasswordEncoder defalutEncoder) {
        super(defalutEncoder);
    }

    public DefaultPasswordEncoderFactory(Map<String, IPasswordEncoder> encodeMap) {
        super(encodeMap);
    }
}
