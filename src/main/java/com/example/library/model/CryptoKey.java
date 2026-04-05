package com.example.library.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "cryptoKey")
@CompoundIndexes({
        @CompoundIndex(name = "userId_algorithm_idx", def = "{'userId': 1, 'algorithm': 1}", unique = true)
})
public class CryptoKey {
    @Id
    private String id;
    private String userId;
    private String algorithm;
    private String publicKey;
    private String privateKey;

    // Getters, setters, builder
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getAlgorithm() { return algorithm; }
    public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
    public String getPrivateKey() { return privateKey; }
    public void setPrivateKey(String privateKey) { this.privateKey = privateKey; }

    public static CryptoKeyBuilder builder() {
        return new CryptoKeyBuilder();
    }

    public static class CryptoKeyBuilder {
        private String id;
        private String userId;
        private String algorithm;
        private String publicKey;
        private String privateKey;

        public CryptoKeyBuilder id(String id) { this.id = id; return this; }
        public CryptoKeyBuilder userId(String userId) { this.userId = userId; return this; }
        public CryptoKeyBuilder algorithm(String algorithm) { this.algorithm = algorithm; return this; }
        public CryptoKeyBuilder publicKey(String publicKey) { this.publicKey = publicKey; return this; }
        public CryptoKeyBuilder privateKey(String privateKey) { this.privateKey = privateKey; return this; }
        public CryptoKey build() {
            CryptoKey key = new CryptoKey();
            key.setId(id);
            key.setUserId(userId);
            key.setAlgorithm(algorithm);
            key.setPublicKey(publicKey);
            key.setPrivateKey(privateKey);
            return key;
        }
    }
}