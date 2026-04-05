package com.example.library.controller;

import com.example.library.model.*;
import com.example.library.repository.ICryptoKeyRepository;
import com.example.library.servie.*;
import com.example.library.utils.CryptoUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;

import static com.example.library.controller.CompanyProfileController.logger;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/studentProfile")
public class StudentProfileController {
    @Autowired
    private IInternshipService internshipService;
    @Autowired
    private IStudentProfileService studentProfileService;
    @Autowired
    private HttpServletRequest req;
    @Autowired
    private IJobService jobService;
    @Autowired
    private IApplicationService applicationService;
    @Autowired
    private IStudentService studentService;
    @Autowired
    private CryptoUtils cryptoUtils;
    @Autowired
    private ICryptoKeyService cryptoKeyService;
    @Autowired
    private ICompanyService companyService;
    @Autowired
    private ICryptoKeyRepository cryptoKeyRepository;

    private static final String UPLOAD_DIR = "uploads";

    @Value("${file.upload.dir:Uploads}")
    private String uploadDir;

    @GetMapping("/resume/{filename}")
    public ResponseEntity<Resource> downloadResume(@PathVariable String filename) {
        try {
            // Resolve the file path
            Path filePath = Paths.get(uploadDir).toAbsolutePath().resolve(filename);
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            // Read the encrypted file
            byte[] encryptedData = Files.readAllBytes(filePath);

            // Decrypt the file using CryptoUtils
            byte[] decryptedData = cryptoUtils.decryptAES(encryptedData);

            // Remove the ".enc" extension for the original filename
            String originalFilename = filename.replace(".enc", "");

            // Create a resource for the decrypted data
            ByteArrayResource resource = new ByteArrayResource(decryptedData);

            // Set headers for file download
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + originalFilename);
            headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            headers.add(HttpHeaders.PRAGMA, "no-cache");
            headers.add(HttpHeaders.EXPIRES, "0");

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(decryptedData.length)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);
        } catch (Exception e) {
            // Log the error in production (e.g., use SLF4J)
            System.err.println("Error downloading resume: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllStudents() {
        try {
            List<StudentProfile> students = studentProfileService.getAllStudentProfiles();
            Map<String, Object> response = new HashMap<>();
            response.put("msg", "Student profiles fetched successfully");
            response.put("Students", students);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Handle error (e.g., log it)
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("msg", "Failed to fetch student profiles: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/updatePassword")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestParam String email, @RequestParam String password, @RequestParam String confirmPassword) {
        Map<String, Object> response = new HashMap<>();
        try {
            Student student = studentService.findByEmail(email);
            if (student == null) {
                response.put("success", false);
                response.put("error", "Student not found");
                return ResponseEntity.badRequest().body(response);
            }
            if (password.equals(confirmPassword)) {
                student.setPassword(cryptoUtils.hashPassword(password));
                studentService.updateStudent(student);
                response.put("success", true);
                response.put("message", "Password updated successfully");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", "Password mismatch");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> addStudentProfile(
            @RequestParam MultipartFile resume,
            @RequestParam String doB,
            @RequestParam String branch,
            @RequestParam Integer marks,
            @RequestParam String studentId,
            @RequestParam String studentName,
            @RequestParam String email,
            @RequestParam Long phoneNumber) {
        Map<String, Object> response = new HashMap<>();
        try {
            byte[] encryptedResume = cryptoUtils.encryptAES(resume.getBytes());
            String fileName = resume.getOriginalFilename().replaceAll(" ", "_") + ".enc";
            Path uploadDir = Paths.get(UPLOAD_DIR).toAbsolutePath();
            java.nio.file.Files.createDirectories(uploadDir);
            Path filePath = uploadDir.resolve(fileName);
            java.nio.file.Files.write(filePath, encryptedResume);

            String encryptedMarks;
            List<CryptoKey> existingKeys = cryptoKeyService.findByUserIdAndAlgorithm(studentId, "RSA");
            CryptoKey cryptoKey;
            if (existingKeys == null || existingKeys.isEmpty()) {
                KeyPair rsaKeyPair = cryptoUtils.generateRSAKeyPair();
                encryptedMarks = cryptoUtils.encryptRSA(String.valueOf(marks), rsaKeyPair.getPublic());
                cryptoKey = CryptoKey.builder()
                        .userId(studentId)
                        .algorithm("RSA")
                        .publicKey(Base64.getEncoder().encodeToString(rsaKeyPair.getPublic().getEncoded()))
                        .privateKey(Base64.getEncoder().encodeToString(rsaKeyPair.getPrivate().getEncoded()))
                        .build();
                cryptoKeyService.save(cryptoKey);
            } else {
                cryptoKey = existingKeys.get(0);
                encryptedMarks = cryptoUtils.encryptRSA(String.valueOf(marks), cryptoUtils.getPublicKeyFromString(cryptoKey.getPublicKey()));
            }

            StudentProfile profile = StudentProfile.builder()
                    .studentId(studentId)
                    .studentName(studentName)
                    .email(email)
                    .phoneNumber(phoneNumber)
                    .resume(fileName)
                    .doB(doB)
                    .branch(branch)
                    .marks(encryptedMarks)
                    .build();

            studentProfileService.addStudentProfile(profile);
            response.put("success", true);
            response.put("message", "Student profile added successfully");
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            response.put("success", false);
            response.put("error", "Failed to write file to uploads directory: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/approve/{id}")
    public ResponseEntity<Map<String, Object>> approveStudent(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            StudentProfile student = studentProfileService.getById(id);
            student.setStatus("approved");
            studentProfileService.updateById(student);
            response.put("success", true);
            response.put("message", "Student approved successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/applyJob/{id}")
    public ResponseEntity<Map<String, Object>> applyJob(@PathVariable String id, @RequestParam String studentId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Job job = jobService.getById(id);
            if (job == null) {
                response.put("success", false);
                response.put("error", "Job not found");
                return ResponseEntity.badRequest().body(response);
            }
            Student student = studentService.getById(studentId);
            if (student == null) {
                response.put("success", false);
                response.put("error", "Student not found");
                return ResponseEntity.badRequest().body(response);
            }
            StudentProfile studentProfile = studentProfileService.getByStudentId(studentId);
            if (studentProfile == null) {
                response.put("success", false);
                response.put("error", "Student profile not found");
                return ResponseEntity.badRequest().body(response);
            }
            List<CryptoKey> cryptoKeys = cryptoKeyService.findByUserIdAndAlgorithm(studentId, "RSA");
            if (cryptoKeys == null || cryptoKeys.isEmpty()) {
                response.put("success", false);
                response.put("error", "Crypto key not found for student");
                return ResponseEntity.badRequest().body(response);
            }
            CryptoKey cryptoKey = cryptoKeys.get(0);
            if (cryptoKeys.size() > 1) {
                System.out.println("Warning: Multiple CryptoKeys found for " + studentId + ". Using first one.");
            }
            PrivateKey privateKey = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cryptoKey.getPrivateKey())));
            System.out.println("Encrypted Marks: " + studentProfile.getMarks());
            System.out.println("Private Key Length: " + privateKey.getEncoded().length);
            String decryptedMarksStr = cryptoUtils.decryptRSA(studentProfile.getMarks(), privateKey);
            int marks = Integer.parseInt(decryptedMarksStr);
            if (marks < job.getEligibleMarks().intValue()) {
                response.put("success", false);
                response.put("error", "Not eligible based on marks (required: " + job.getEligibleMarks() + ")");
                return ResponseEntity.badRequest().body(response);
            }

            Application application = Application.builder()
                    .studentId(studentId)
                    .studentName(student.getName())
                    .email(student.getEmail())
                    .jobId(job.getId())
                    .jobTitle(job.getJobTitle())
                    .description(job.getDescription())
                    .domain(job.getDomain())
                    .salary(job.getSalary())
                    .companyName(job.getCompanyName())
                    .eligibleMarks(job.getEligibleMarks().intValue()) // Cast Number to Integer
                    .department(job.getDepartment())
                    .location(job.getLocation())
                    .status("applied")
                    .dateApplied(new Date()) // Dynamic date
                    .build();

            String dataToSign = studentId + job.getId() + application.getStatus();
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(privateKey);
            signature.update(dataToSign.getBytes(StandardCharsets.UTF_8));
            application.setSignature(Base64.getEncoder().encodeToString(signature.sign()));

            applicationService.addApplication(application);
            response.put("success", true);
            response.put("message", "Job applied successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/select/{id}")
    public ResponseEntity<Map<String, Object>> selectStudent(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Application application = applicationService.getById(id);
            application.setStatus("selected");
            applicationService.update(application);
            response.put("success", true);
            response.put("message", "Student selected successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/applyInternship/{id}")
    public ResponseEntity<Map<String, Object>> applyInternship(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            Internship internship = internshipService.getById(id);
            internshipService.updateJob(internship);
            response.put("success", true);
            response.put("message", "Internship applied successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/reject/{id}")
    public ResponseEntity<Map<String, Object>> rejectStudent(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            logger.info("Attempting to reject application with ID: {}", id);
            Application application = applicationService.getById(id);
            if (application == null) {
                logger.warn("No application found for ID: {}", id);
                response.put("success", false);
                response.put("error", "Application not found for ID: " + id);
                return ResponseEntity.badRequest().body(response);
            }
            application.setStatus("rejected");
            applicationService.update(application);
            logger.info("Application {} rejected successfully", id);
            response.put("success", true);
            response.put("message", "Student application rejected successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error rejecting application '{}': {}", id, e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to reject application: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/delete/{id}")
    public ResponseEntity<Map<String, Object>> deleteStudent(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            studentProfileService.deleteStudentProfileById(id);
            response.put("success", true);
            response.put("message", "Student deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/deleteCryptoKey/{userId}")
    public ResponseEntity<Map<String, Object>> deleteCryptoKey(@PathVariable String userId) {
        Map<String, Object> response = new HashMap<>();
        try {
            List<CryptoKey> keys = cryptoKeyService.findByUserIdAndAlgorithm(userId, "RSA");
            for (CryptoKey key : keys) {
                cryptoKeyRepository.deleteById(key.getId());
            }
            response.put("success", true);
            response.put("message", "CryptoKey deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}