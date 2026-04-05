package com.example.library.ai;

import com.example.library.model.Student;
import com.example.library.model.StudentProfile;
import com.example.library.servie.IStudentProfileService;
import com.example.library.servie.IStudentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/placement")
public class PlacementChatbotController {
    private static final Pattern EMAIL = Pattern.compile("\\b[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}\\b");
    private static final Pattern ID_HINT = Pattern.compile("\\b(id|studentid)\\s*[:=]\\s*([A-Za-z0-9_-]{6,})\\b", Pattern.CASE_INSENSITIVE);

    private final IStudentService studentService;
    private final IStudentProfileService studentProfileService;
    private final StudentPdfService studentPdfService;

    @Value("${placement.chatbot.apiKey:placement}")
    private String apiKey;

    public PlacementChatbotController(
            IStudentService studentService,
            IStudentProfileService studentProfileService,
            StudentPdfService studentPdfService
    ) {
        this.studentService = studentService;
        this.studentProfileService = studentProfileService;
        this.studentPdfService = studentPdfService;
    }

    /**
     * Chatbot: send a message like:
     * - "Generate pdf for student id: 65c9f0... "
     * - "pdf for student email: abc@gmail.com"
     *
     * Response includes a downloadUrl you can open to download the PDF.
     */
    @PostMapping("/chat")
    public ResponseEntity<Map<String, Object>> chat(
            @RequestHeader(value = "X-Placement-ApiKey", required = false) String headerKey,
            @RequestBody Map<String, Object> body
    ) {
        Map<String, Object> resp = new HashMap<>();

        if (headerKey == null || !headerKey.equals(apiKey)) {
            resp.put("success", false);
            resp.put("error", "Unauthorized (missing/invalid X-Placement-ApiKey)");
            return ResponseEntity.status(401).body(resp);
        }

        String message = body.get("message") == null ? "" : String.valueOf(body.get("message")).trim();
        if (message.isEmpty()) {
            resp.put("success", false);
            resp.put("error", "message is required");
            return ResponseEntity.badRequest().body(resp);
        }

        // Resolve student by email or by explicit id hint
        Student student = null;
        String studentId = null;

        Matcher email = EMAIL.matcher(message);
        if (email.find()) {
            String foundEmail = email.group();
            student = studentService.findByEmail(foundEmail);
            if (student == null) {
                resp.put("success", false);
                resp.put("reply", "I couldn't find a student with email: " + foundEmail);
                return ResponseEntity.badRequest().body(resp);
            }
            studentId = student.getId();
            resp.put("reply", "Found student " + student.getName() + ". Generating PDF...");
            resp.put("downloadUrl", "/api/placement/students/" + url(studentId) + "/pdf");
            resp.put("success", true);
            return ResponseEntity.ok(resp);
        }

        Matcher idHint = ID_HINT.matcher(message);
        if (idHint.find()) {
            studentId = idHint.group(2);
            student = studentService.getById(studentId);
            if (student == null) {
                resp.put("success", false);
                resp.put("reply", "I couldn't find a student with id: " + studentId);
                return ResponseEntity.badRequest().body(resp);
            }
            resp.put("reply", "Found student " + student.getName() + ". Generating PDF...");
            resp.put("downloadUrl", "/api/placement/students/" + url(studentId) + "/pdf");
            resp.put("success", true);
            return ResponseEntity.ok(resp);
        }

        resp.put("success", true);
        resp.put("reply",
                "Tell me which student you want as PDF. Example:\n" +
                "- pdf for student email: abc@gmail.com\n" +
                "- generate pdf for student id: 65c9f0abcdef123456789012"
        );
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/students/{studentId}/pdf")
    public ResponseEntity<byte[]> downloadStudentPdf(
            @RequestHeader(value = "X-Placement-ApiKey", required = false) String headerKey,
            @PathVariable String studentId
    ) throws Exception {
        if (headerKey == null || !headerKey.equals(apiKey)) {
            return ResponseEntity.status(401).build();
        }

        Student student = studentService.getById(studentId);
        if (student == null) return ResponseEntity.notFound().build();

        StudentProfile profile = studentProfileService.getByStudentId(studentId);
        byte[] pdf = studentPdfService.buildStudentPdf(student, profile);

        String filename = (student.getName() == null ? "student" : student.getName().replaceAll("\\s+", "_"))
                + "_" + studentId + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private String url(String v) {
        return URLEncoder.encode(v, StandardCharsets.UTF_8);
    }
}

