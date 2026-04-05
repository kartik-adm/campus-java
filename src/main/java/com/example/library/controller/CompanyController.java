package com.example.library.controller;

import com.example.library.model.*;
import com.example.library.servie.*;
import com.example.library.utils.CryptoUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/company")
public class CompanyController {
    @Autowired
    private ICompanyService companyService;
    @Autowired
    private IJobService jobService;
    @Autowired
    private HttpServletRequest req;
    @Autowired
    private IApplicationService applicationService;
    @Autowired
    private IStudentProfileService profileService;
    @Autowired
    private IInternshipService internshipService;
    @Autowired
    private CryptoUtils cryptoUtils;
    @Autowired
    private ICryptoKeyService cryptoKeyService;

    @PostMapping("/resetPassword")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestParam String email, @RequestParam String password, @RequestParam String confirmPassword) {
        Map<String, Object> response = new HashMap<>();
        try {
            Company company = companyService.findByEmail(email);
            if (company == null) {
                response.put("success", false);
                response.put("error", "Company not found");
                return ResponseEntity.badRequest().body(response);
            }
            if (password.equals(confirmPassword)) {
                company.setPassword(cryptoUtils.hashPassword(password));
                companyService.updateCompany(company);
                response.put("success", true);
                response.put("message", "Password reset successfully");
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

    @PostMapping("/internship")
    public ResponseEntity<Map<String, Object>> addInternship(@RequestParam String subject, @RequestParam String duration, @RequestParam Integer fees) {
        Map<String, Object> response = new HashMap<>();
        try {
            Internship internship = Internship.builder()
                    .subject(subject)
                    .duration(duration)
                    .fees(fees)
                    .build();
            internshipService.addJob(internship);
            response.put("success", true);
            response.put("message", "Internship added successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/viewInternship")
    public ResponseEntity<Map<String, Object>> getAllInternships() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Internship> internships = internshipService.getAll();
            response.put("success", true);
            response.put("internships", internships);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/addCompany")
    public ResponseEntity<Map<String, Object>> addCompany(@RequestParam String name, @RequestParam String email, @RequestParam String password, @RequestParam String address) {
        Map<String, Object> response = new HashMap<>();
        try {
            Company existingCompany = companyService.findByEmail(email);
            if (existingCompany != null) {
                response.put("success", false);
                response.put("error", "Company already exists");
                return ResponseEntity.badRequest().body(response);
            }
            Company company = Company.builder()
                    .name(name)
                    .address(address)
                    .email(email)
                    .password(cryptoUtils.hashPassword(password))
                    .build();
            companyService.addCompany(company);
            response.put("success", true);
            response.put("message", "Company registered successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> companyLogin(@RequestParam String email, @RequestParam String password) {
        Map<String, Object> response = new HashMap<>();
        try {
            if (email.isEmpty() || password.isEmpty()) {
                response.put("success", false);
                response.put("error", "Please fill out all the fields");
                return ResponseEntity.badRequest().body(response);
            }
            Company company = companyService.findByEmail(email);
            if (company != null && cryptoUtils.verifyPassword(password, company.getPassword())) {
                req.getSession().setAttribute("company", company);
                response.put("success", true);
                response.put("message", "Company login successful");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", "Invalid credentials");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/job")
    public ResponseEntity<Map<String, Object>> addJob(@RequestParam String jobTitle, @RequestParam String description, @RequestParam String domain,
                                                      @RequestParam String salary, @RequestParam String companyName, @RequestParam Number eligibleMarks,
                                                      @RequestParam String department, @RequestParam String location) {
        Map<String, Object> response = new HashMap<>();
        try {
            Job job = Job.builder()
                    .jobTitle(jobTitle)
                    .description(description)
                    .domain(domain)
                    .salary(salary)
                    .companyName(companyName)
                    .eligibleMarks(eligibleMarks)
                    .department(department)
                    .location(location)
                    .build();
            jobService.addJob(job);
            List<StudentProfile> profiles = profileService.getAll().stream().filter(i -> i.getStatus().equals("approved")).toList();
            for (StudentProfile profile : profiles) {
                profile.getJobList().add(job);
                profileService.updateById(profile);
            }
            response.put("success", true);
            response.put("message", "Job details added successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/viewJobs")
    public ResponseEntity<Map<String, Object>> viewJobs() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Job> jobs = companyService.getAllJobs();
            if (jobs.isEmpty()) {
                response.put("success", false);
                response.put("error", "No jobs available");
                return ResponseEntity.badRequest().body(response);
            }
            response.put("success", true);
            response.put("jobs", jobs);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/applyForJob/{id}")
    public ResponseEntity<Map<String, Object>> applyForJob(@PathVariable String id, @RequestParam String studentId) {
        Map<String, Object> response = new HashMap<>();
        try {
            Job job = jobService.getById(id);
            if (job == null) {
                response.put("success", false);
                response.put("error", "Job not found");
                return ResponseEntity.badRequest().body(response);
            }
            StudentProfile profile = profileService.getByStudentId(studentId);
            if (profile == null) {
                response.put("success", false);
                response.put("error", "Student profile not found");
                return ResponseEntity.badRequest().body(response);
            }

            String decryptedMarksStr = "0"; // Default if decryption fails
            List<CryptoKey> cryptoKeys = cryptoKeyService.findByUserIdAndAlgorithm(studentId, "RSA");
            if (cryptoKeys != null && !cryptoKeys.isEmpty()) {
                CryptoKey cryptoKey = cryptoKeys.get(0);
                if (cryptoKeys.size() > 1) {
                    System.out.println("Warning: Multiple CryptoKeys found for " + studentId + ". Using first one.");
                }
                PrivateKey privateKey = KeyFactory.getInstance("RSA")
                        .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cryptoKey.getPrivateKey())));
                decryptedMarksStr = cryptoUtils.decryptRSA(profile.getMarks(), privateKey);
            } else {
                response.put("success", false);
                response.put("error", "Crypto key not found for student");
                return ResponseEntity.badRequest().body(response);
            }

            int marks = Integer.parseInt(decryptedMarksStr);
            if (marks >= job.getEligibleMarks().intValue()) {
                Application application = Application.builder()
                        .studentId(studentId)
                        .studentName(profile.getStudentName()) // Assuming StudentProfile has studentName
                        .email(profile.getEmail()) // Assuming StudentProfile has email
                        .jobId(job.getId())
                        .jobTitle(job.getJobTitle())
                        .description(job.getDescription())
                        .domain(job.getDomain())
                        .salary(job.getSalary())
                        .companyName(job.getCompanyName())
                        .eligibleMarks((Integer) job.getEligibleMarks())
                        .department(job.getDepartment())
                        .location(job.getLocation())
                        .status("applied")
                        .dateApplied(new Date()) // Set current date
                        .build();

                if (cryptoKeys != null && !cryptoKeys.isEmpty()) {
                    CryptoKey cryptoKey = cryptoKeys.get(0);
                    PrivateKey privateKey = KeyFactory.getInstance("RSA")
                            .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(cryptoKey.getPrivateKey())));
                    String dataToSign = application.getStudentId() + job.getId() + application.getStatus();
                    Signature signature = Signature.getInstance("SHA256withRSA");
                    signature.initSign(privateKey);
                    signature.update(dataToSign.getBytes(StandardCharsets.UTF_8));
                    application.setSignature(Base64.getEncoder().encodeToString(signature.sign()));
                }

                applicationService.addApplication(application);
                response.put("success", true);
                response.put("message", "Job applied successfully");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("error", "You are not eligible to apply (marks < " + job.getEligibleMarks() + ")");
                return ResponseEntity.badRequest().body(response);
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/applications")
    public ResponseEntity<Map<String, Object>> viewApplications() {
        Map<String, Object> response = new HashMap<>();
        try {
            List<Application> applications = applicationService.getAll();
            response.put("success", true);
            response.put("applications", applications);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}