package com.example.library.utils;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;

@Component
public class CryptoUtils {
    private static final Logger logger = LoggerFactory.getLogger(CryptoUtils.class);
    private static final String AES_KEY = "0123456789ABCDEF0123456789ABCDEF"; // 32-byte key for AES-256
    private static final String ALGORITHM = "AES/CBC/PKCS5Padding";
    private final BCryptPasswordEncoder passwordEncoder;

    static {
        Security.addProvider(new BouncyCastleProvider());
    }

    public CryptoUtils() {
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public String hashPassword(String password) {
        return passwordEncoder.encode(password);
    }

    public boolean verifyPassword(String rawPassword, String hashedPassword) {
        return passwordEncoder.matches(rawPassword, hashedPassword);
    }

    public byte[] encryptAES(byte[] data, String secretKey) throws Exception {
        try {
            logger.info("Encrypting data of length: {} bytes with key: {}", data.length, secretKey);
            SecretKeySpec key = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
            byte[] iv = SecureRandom.getInstanceStrong().generateSeed(16);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM, "BC");
            cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);
            byte[] encryptedData = cipher.doFinal(data);
            // Prepend IV to encrypted data
            ByteBuffer buffer = ByteBuffer.allocate(16 + encryptedData.length).put(iv).put(encryptedData);
            byte[] result = buffer.array();
            logger.info("Encrypted data length: {} bytes (including 16-byte IV)", result.length);
            return result;
        } catch (Exception e) {
            logger.error("Encryption failed: {}", e.getMessage(), e);
            throw new Exception("Encryption failed: " + e.getMessage(), e);
        }
    }

    public byte[] decryptAES(byte[] encryptedData, String secretKey) throws Exception {
        try {
            logger.info("Decrypting data of length: {} bytes with key: {}", encryptedData.length, secretKey);
            if (encryptedData.length < 16) {
                logger.error("Encrypted data too short: {} bytes (must be at least 16 bytes for IV)", encryptedData.length);
                throw new IllegalArgumentException("Encrypted data too short to contain IV");
            }
            ByteBuffer buffer = ByteBuffer.wrap(encryptedData);
            byte[] iv = new byte[16];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);
            if (ciphertext.length % 16 != 0) {
                logger.error("Ciphertext length {} is not a multiple of 16", ciphertext.length);
                throw new IllegalArgumentException("Input length must be multiple of 16 when decrypting with padded cipher");
            }
            SecretKeySpec key = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM, "BC");
            cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);
            byte[] decryptedData = cipher.doFinal(ciphertext);
            logger.info("Decrypted data length: {} bytes", decryptedData.length);
            return decryptedData;
        } catch (javax.crypto.BadPaddingException e) {
            logger.error("Bad padding during decryption: {}", e.getMessage(), e);
            throw new Exception("Given final block not properly padded. Such issues can arise if a bad key is used during decryption.", e);
        } catch (Exception e) {
            logger.error("Decryption failed: {}", e.getMessage(), e);
            throw new Exception("Decryption failed: " + e.getMessage(), e);
        }
    }

    public byte[] encryptAES(byte[] data) throws Exception {
        return encryptAES(data, AES_KEY);
    }

    public byte[] decryptAES(byte[] encryptedData) throws Exception {
        return decryptAES(encryptedData, AES_KEY);
    }

    public KeyPair generateRSAKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA", "BC");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    public String encryptRSA(String plainText, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding", "BC");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }

    public String decryptRSA(String encryptedText, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding", "BC");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedText));
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    public KeyPair generateECCKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC", "BC");
        generator.initialize(256);
        return generator.generateKeyPair();
    }

    public String encryptECC(String data, PublicKey publicKey) throws Exception {
        Cipher cipher = Cipher.getInstance("ECIES", "BC");
        cipher.init(Cipher.ENCRYPT_MODE, publicKey);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    public String decryptECC(String encryptedData, PrivateKey privateKey) throws Exception {
        Cipher cipher = Cipher.getInstance("ECIES", "BC");
        cipher.init(Cipher.DECRYPT_MODE, privateKey);
        byte[] decoded = Base64.getDecoder().decode(encryptedData);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted, StandardCharsets.UTF_8);
    }

    public PublicKey getPublicKeyFromString(String publicKeyStr) throws Exception {
        byte[] publicBytes = Base64.getDecoder().decode(publicKeyStr);
        KeyFactory keyFactory = KeyFactory.getInstance("RSA", "BC");
        return keyFactory.generatePublic(new java.security.spec.X509EncodedKeySpec(publicBytes));
    }
}