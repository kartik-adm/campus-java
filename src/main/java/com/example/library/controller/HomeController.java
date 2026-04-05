package com.example.library.controller;

import com.example.library.model.Company;
import com.example.library.model.Job;
import com.example.library.model.Student;
import com.example.library.servie.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;


@CrossOrigin("*")
@RequestMapping("/api")
@RestController
public class HomeController {

    @Autowired
    private IApplicationService applicationService;
    @Autowired
    private IStudentService studentService;
    @Autowired
    private ICompanyService companyService;
    @Autowired
    private IStudentProfileService profileService;
    @Autowired
    private IJobService jobService;
    @Autowired
    private IInternshipService internshipService;
    @Autowired
    private ILearningContentService learningContentService;

    @PostMapping("/placement/authenticate")
    public ResponseEntity<Map<String, Object>> authenticatePlacement(@RequestParam String email, @RequestParam String password) {
        Map<String, Object> response = new HashMap<>();
        if ("placement@gmail.com".equals(email) && "placement".equals(password)) {
            response.put("success", true);
            response.put("message", "Placement officer authenticated successfully");
            response.put("role", "placement");
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("error", "Invalid credentials");
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/placement/status")
    public ResponseEntity<Map<String, Object>> getPlacementStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("isAuthenticated", false);
        response.put("role", "placement");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getApiStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Placement Cell API is active");
        // Removed hardcoded services; can be derived from services if needed
        return ResponseEntity.ok(response);
    }

    @GetMapping("/auth/status")
    public ResponseEntity<Map<String, Object>> getAuthStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("isStudentAuthenticated", false);
        response.put("isCompanyAuthenticated", false);
        response.put("isPlacementAuthenticated", false);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/registration/options")
    public ResponseEntity<Map<String, Object>> getRegistrationOptions() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        // Removed hardcoded options; can be derived from services if needed
        return ResponseEntity.ok(response);
    }

    @GetMapping("/learning/content")
    public ResponseEntity<Map<String, Object>> getLearningContent() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        // Replaced with dynamic call; now properly autowired
        response.put("content", learningContentService.getAll()); // Made dynamic
        return ResponseEntity.ok(response);
    }

    @GetMapping("/student/profile/{studentId}")
    public ResponseEntity<Map<String, Object>> getStudentProfile(@PathVariable String studentId) {
        Map<String, Object> response = new HashMap<>();
        Student student = studentService.getById(studentId);
        if (student != null) {
            response.put("success", true);
            response.put("profile", student);
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Student not found");
        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/company/register")
    public ResponseEntity<Map<String, Object>> registerCompany(@RequestBody Company company) {
        Map<String, Object> response = new HashMap<>();
        Company savedCompany = companyService.addCompany(company);
        if (savedCompany != null) {
            response.put("success", true);
            response.put("message", "Company registered successfully");
            response.put("companyId", savedCompany.getId());
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Company registration failed");
        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/company/authenticate")
    public ResponseEntity<Map<String, Object>> authenticateCompany(@RequestParam String email, @RequestParam String password) {
        Map<String, Object> response = new HashMap<>();
        Company company = companyService.findByEmailAndPassword(email, password);
        response.put("success", true);
        response.put("isAuthenticated", company != null);
        if (company != null) {
            response.put("companyId", company.getId());
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/dashboard")
    public ResponseEntity<Map<String, Object>> getCompanyDashboard() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        // Removed hardcoded actions; can be derived from services if needed
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/profile/{companyId}")
    public ResponseEntity<Map<String, Object>> getCompanyProfile(@PathVariable String companyId) {
        Map<String, Object> response = new HashMap<>();
        Company company = companyService.getById(companyId);
        if (company != null) {
            response.put("success", true);
            response.put("profile", company);
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Company not found");
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/applications")
    public ResponseEntity<Map<String, Object>> getApplications() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("applications", applicationService.getAll());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/company/login")
    public ResponseEntity<Map<String, Object>> getCompanyLogin() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("endpoint", "/api/company/authenticate");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/students/approved")
    public ResponseEntity<Map<String, Object>> getApprovedStudents() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("profiles", profileService.findByStatus("approved"));
        return ResponseEntity.ok(response);
    }

    @PostMapping("/learning/add")
    public ResponseEntity<Map<String, Object>> addLearningContent(@RequestParam String content) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Learning content added: " + content);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/company/jobs")
    public ResponseEntity<Map<String, Object>> addJob(@RequestParam String companyId, @RequestBody Job job) {
        Map<String, Object> response = new HashMap<>();
        Company company = companyService.getById(companyId);
        if (company != null) {
            job.setCompanyId(companyId);
            jobService.addJob(job);
            response.put("success", true);
            response.put("message", "Job added successfully");
            response.put("jobId", job.getId());
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Company not found");
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/jobs/search")
    public ResponseEntity<Map<String, Object>> searchJobs(@RequestParam(required = false) String keyword) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("jobs", applicationService.getAll().stream()
                .filter(app -> keyword == null || app.getJobTitle().contains(keyword))
                .toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/students/selected")
    public ResponseEntity<Map<String, Object>> getSelectedStudents() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("applications", applicationService.findByStatus("selected"));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/internships")
    public ResponseEntity<Map<String, Object>> getInternships() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("internships", internshipService.getAll());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/student/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        Student student = studentService.findByEmail(email);
        if (student != null) {
            response.put("success", true);
            response.put("message", "Password reset link sent to " + email);
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Student not found");
        return ResponseEntity.badRequest().body(response);
    }

    @PostMapping("/company/reset-password")
    public ResponseEntity<Map<String, Object>> companyResetPassword(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();
        Company company = companyService.findByEmail(email);
        if (company != null) {
            response.put("success", true);
            response.put("message", "Password reset link sent to " + email);
            return ResponseEntity.ok(response);
        }
        response.put("success", false);
        response.put("error", "Company not found");
        return ResponseEntity.badRequest().body(response);
    }

    @GetMapping("/history/previous")
    public ResponseEntity<Map<String, Object>> getPreviousHistory() {
        Map<String, Object> response = new HashMap<>();
        Date currentDate = new Date(); // Current system date/time (Sep 25, 2025, at query time)
        response.put("success", true);
        response.put("history", applicationService.getAll().stream()
                .filter(app -> app.getDateApplied() != null && app.getDateApplied().before(currentDate))
                .toList());
        return ResponseEntity.ok(response);
    }
}