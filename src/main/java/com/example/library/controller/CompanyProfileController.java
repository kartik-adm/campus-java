package com.example.library.controller;

import com.example.library.model.Company;
import com.example.library.model.CompanyProfile;
import com.example.library.model.LearningContent;
import com.example.library.servie.ICompanyProfileService;
import com.example.library.servie.ILearningContentService;
import com.example.library.utils.CryptoUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/companyProfile")
public class CompanyProfileController {
    static final Logger logger = LoggerFactory.getLogger(CompanyProfileController.class);

    private final ICompanyProfileService companyProfileService;
    private final ILearningContentService learningService;
    private final CryptoUtils cryptoUtils;
    private final HttpServletRequest request;

    @Value("${file.upload.dir:uploads}")
    private String uploadDir;

    public CompanyProfileController(
            ICompanyProfileService companyProfileService,
            ILearningContentService learningService,
            CryptoUtils cryptoUtils,
            HttpServletRequest request) {
        this.companyProfileService = companyProfileService;
        this.learningService = learningService;
        this.cryptoUtils = cryptoUtils;
        this.request = request;
    }

    @GetMapping("/pdf/{filename:.+}")
    public ResponseEntity<?> downloadPdf(@PathVariable String filename) {
        logger.info("Attempting to download PDF: {}", filename);
        try {
            // Validate filename to prevent path traversal
            if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
                logger.warn("Invalid filename detected: {}", filename);
                return ResponseEntity.badRequest()
                        .body(Collections.singletonMap("error", "Invalid filename"));
            }

            // Resolve the file path
            Path filePath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(filename);
            logger.debug("Resolved file path: {}", filePath);

            if (!Files.exists(filePath)) {
                logger.error("File not found: {}", filePath);
                return ResponseEntity.status(404)
                        .body(Collections.singletonMap("error", "File not found: " + filename));
            }

            // Read the encrypted file
            byte[] encryptedData = Files.readAllBytes(filePath);
            logger.debug("Read {} bytes from encrypted file: {}", encryptedData.length, filename);

            // Decrypt the file using CryptoUtils
            byte[] decryptedData = cryptoUtils.decryptAES(encryptedData);
            logger.debug("Decrypted {} bytes for file: {}", decryptedData.length, filename);

            // Remove the ".enc" extension for the original filename
            String originalFilename = filename.replace(".enc", "");
            logger.info("Serving file as: {}", originalFilename);

            // Create a resource for the decrypted data
            ByteArrayResource resource = new ByteArrayResource(decryptedData);

            // Set headers for file download
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + originalFilename + "\"");
            headers.add(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            headers.add(HttpHeaders.PRAGMA, "no-cache");
            headers.add(HttpHeaders.EXPIRES, "0");

            // Set content type for PDF
            String contentType = MediaType.APPLICATION_PDF_VALUE;

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(decryptedData.length)
                    .contentType(MediaType.parseMediaType(contentType))
                    .body(resource);
        } catch (NoSuchFileException e) {
            logger.error("File not found: {}", filename, e);
            return ResponseEntity.status(404)
                    .body(Collections.singletonMap("error", "File not found: " + filename));
        } catch (IllegalArgumentException e) {
            logger.error("Invalid encrypted data for '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(400)
                    .body(Collections.singletonMap("error", "Invalid encrypted data: " + e.getMessage()));
        } catch (Exception e) {
            logger.error("Error downloading PDF '{}': {}", filename, e.getMessage(), e);
            return ResponseEntity.status(500)
                    .body(Collections.singletonMap("error", "Failed to download PDF: " + e.getMessage()));
        }
    }

    @PostMapping("/addLearning")
    public ResponseEntity<Map<String, Object>> addLearningContent(
            @RequestParam String subject,
            @RequestParam String link,
            @RequestParam(required = false) MultipartFile pdf) {
        Map<String, Object> response = new HashMap<>();
        try {
            logger.info("Adding learning content: subject={}, link={}", subject, link);
            LearningContent content = LearningContent.builder()
                    .subject(subject)
                    .link(link)
                    .build();
            if (pdf != null && !pdf.isEmpty()) {
                String originalFilename = pdf.getOriginalFilename();
                if (originalFilename != null) {
                    originalFilename = originalFilename.replace("‑", "-"); // Normalize en dash
                    String encryptedFilename = originalFilename + ".enc";
                    Path filePath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve(encryptedFilename);
                    Files.createDirectories(filePath.getParent());
                    byte[] fileData = pdf.getBytes();
                    logger.info("Uploading file: {}, size: {} bytes", encryptedFilename, fileData.length);
                    byte[] encryptedData = cryptoUtils.encryptAES(fileData);
                    logger.info("Encrypted file size: {} bytes", encryptedData.length);
                    Files.write(filePath, encryptedData);
                    content.setPdf(encryptedFilename);
                } else {
                    logger.warn("PDF filename is null");
                    response.put("success", false);
                    response.put("error", "Invalid PDF file");
                    return ResponseEntity.badRequest().body(response);
                }
            }
            learningService.addLearningContent(content);
            logger.info("Learning content added successfully");
            response.put("success", true);
            response.put("message", "Learning content added successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error adding learning content: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to add learning content: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> addCompanyProfile(
            @RequestParam String product,
            @RequestParam Number strength,
            @RequestParam String awards,
            @RequestParam Number annualIncome,
            @RequestParam String history,
            @RequestParam String basicSalary) {
        Map<String, Object> response = new HashMap<>();
        try {
            Company company = (Company) request.getSession().getAttribute("company");
            if (company == null) {
                logger.warn("Unauthorized access attempt: company not logged in");
                response.put("success", false);
                response.put("error", "Company not logged in");
                return ResponseEntity.badRequest().body(response);
            }
            CompanyProfile profile = CompanyProfile.builder()
                    .annualIncome(annualIncome)
                    .companyId(company.getId())
                    .awards(awards)
                    .basicSalary(basicSalary)
                    .history(history)
                    .product(product)
                    .strength(strength)
                    .companyName(company.getName())
                    .build();
            companyProfileService.addProfile(profile);
            logger.info("Company profile created successfully for company: {}", company.getName());
            response.put("success", true);
            response.put("message", "Company profile created successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error creating company profile: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to create company profile: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getCompanyDetails() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<CompanyProfile> profiles = companyProfileService.getAll();
            logger.info("Retrieved {} company profiles", profiles.size());
            response.put("success", true);
            response.put("companies", profiles);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving company profiles: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to retrieve company profiles: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/delete/{id}")
    public ResponseEntity<Map<String, Object>> deleteCompany(@PathVariable String id) {
        Map<String, Object> response = new HashMap<>();
        try {
            companyProfileService.deleteCompanyProfile(id);
            logger.info("Company profile deleted successfully: {}", id);
            response.put("success", true);
            response.put("message", "Company profile deleted successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error deleting company profile '{}': {}", id, e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to delete company profile: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/viewLearning")
    public ResponseEntity<Map<String, Object>> viewLearning() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<LearningContent> contents = learningService.getAll();
            logger.info("Retrieved {} learning contents", contents.size());
            response.put("success", true);
            response.put("learning", contents);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error retrieving learning contents: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("error", "Failed to retrieve learning contents: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}