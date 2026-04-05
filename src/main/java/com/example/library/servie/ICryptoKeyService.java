package com.example.library.servie;

import com.example.library.model.CryptoKey;

import java.util.List;

public interface ICryptoKeyService {
    List<CryptoKey> findByUserIdAndAlgorithm(String userId, String algorithm);
    CryptoKey save(CryptoKey cryptoKey);
}
