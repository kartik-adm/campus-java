package com.example.library.servie.impl;

import com.example.library.model.CryptoKey;
import com.example.library.model.StudentProfile;
import com.example.library.repository.IStudentProfileRepository;
import com.example.library.servie.ICryptoKeyService;
import com.example.library.servie.IStudentProfileService;
import com.example.library.utils.CryptoUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
public class StudentProfileService implements IStudentProfileService {
    @Autowired
    private IStudentProfileRepository studentProfileRepository;

    @Autowired
    private ICryptoKeyService cryptoKeyService;

    @Autowired
    private CryptoUtils cryptoUtils;

    @Override
    public StudentProfile addStudentProfile(StudentProfile profile) {
        return studentProfileRepository.save(profile);
    }

    @Override
    public StudentProfile getById(String id) {
        return studentProfileRepository.findById(id).orElse(null);
    }

    @Override
    public StudentProfile updateById(StudentProfile profile) {
        return studentProfileRepository.save(profile);
    }

    @Override
    public List<StudentProfile> getAll() {
        return studentProfileRepository.findAll();
    }

    @Override
    public void deleteStudentProfileById(String id) {
        studentProfileRepository.deleteById(id);
    }

    @Override
    public StudentProfile getByStudentId(String studentId) {
        return studentProfileRepository.findByStudentId(studentId);
    }

    @Override
    public List<StudentProfile> findByStatus(String status) {
        return studentProfileRepository.findByStatus(status);
    }

    public List<StudentProfile> getAllStudentProfiles() {
        List<StudentProfile> students = studentProfileRepository.findAll();
        try{
            for (StudentProfile student : students) {
                if (student.getMarks() != null && !student.getMarks().isEmpty()) {
                    // Fetch the RSA private key for this student
                    List<CryptoKey> keys = cryptoKeyService.findByUserIdAndAlgorithm(student.getStudentId(), "RSA");
                    if (!keys.isEmpty()) {
                        CryptoKey key = keys.get(0);
                        String privateKeyStr = key.getPrivateKey();

                        // Convert Base64-encoded private key to PrivateKey object
                        byte[] privateBytes = Base64.getDecoder().decode(privateKeyStr);
                        KeyFactory keyFactory = KeyFactory.getInstance("RSA");
                        PrivateKey privateKey = keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateBytes));

                        // Decrypt marks
                        String decryptedMarks = cryptoUtils.decryptRSA(student.getMarks(), privateKey);
                        student.setMarks(decryptedMarks); // Overwrite with decrypted value
                    } else {
                        // Handle missing key (e.g., log error or set to "N/A")
                        student.setMarks("N/A (Key Missing)");
                    }
                }
            }
        }
        catch (Exception e){
            e.getMessage();
        }
        return students;
    }
}