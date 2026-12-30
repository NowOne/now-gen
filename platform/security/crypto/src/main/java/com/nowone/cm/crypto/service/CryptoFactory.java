package com.nowone.cm.crypto.service;

import java.security.GeneralSecurityException;

public interface CryptoFactory<T> {
    T create(String alg, String prov) throws GeneralSecurityException;
}
