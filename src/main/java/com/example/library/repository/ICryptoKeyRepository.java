package com.example.library.repository;

import com.example.library.model.CryptoKey;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ICryptoKeyRepository extends MongoRepository<CryptoKey, String> {
    List<CryptoKey> findByUserIdAndAlgorithm(String userId, String algorithm);
}