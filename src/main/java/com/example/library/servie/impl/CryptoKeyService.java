package com.example.library.servie.impl;

import com.example.library.model.CryptoKey;
import com.example.library.repository.ICryptoKeyRepository;
import com.example.library.servie.ICryptoKeyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CryptoKeyService implements ICryptoKeyService {
    @Autowired
    private ICryptoKeyRepository cryptoKeyRepository;

    @Override
    public List<CryptoKey> findByUserIdAndAlgorithm(String userId, String algorithm) {
        return cryptoKeyRepository.findByUserIdAndAlgorithm(userId, algorithm);
    }

    @Override
    public CryptoKey save(CryptoKey cryptoKey) {
        return cryptoKeyRepository.save(cryptoKey);
    }
}