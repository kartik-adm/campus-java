package com.example.library.controller;

import com.example.library.model.Student;
import com.example.library.servie.IStudentService;
import com.example.library.utils.CryptoUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@CrossOrigin("*")
@RestController
@RequestMapping("/api/student")
public class StudentController {
    @Autowired
    private IStudentService studentService;
    @Autowired
    private CryptoUtils cryptoUtils;

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> studentLogin(@RequestBody Map<String, String> loginData) {
        Map<String, Object> response = new HashMap<>();
        try {
            String email = loginData.get("email");
            String password = loginData.get("password");

            if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
                response.put("success", false);
                response.put("error", "Please fill out all the fields");
                return ResponseEntity.badRequest().body(response);
            }

            if ("placement@gmail.com".equals(email) && "placement".equals(password)) {
                response.put("success", true);
                response.put("message", "Placement officer login successful");
                return ResponseEntity.ok(response);
            }

            Student student = studentService.findByEmail(email);
            if (student != null && cryptoUtils.verifyPassword(password, student.getPassword())) {
                response.put("success", true);
                response.put("message", "Student login successful");
                response.put("Student",student);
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

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, Object> registerData) {
        Map<String, Object> response = new HashMap<>();
        try {
            String name = (String) registerData.get("name");
            String email = (String) registerData.get("email");
            String password = (String) registerData.get("password");
            Number phoneNumber = (Number) registerData.get("phoneNumber");

            if (name == null || name.isEmpty() || email == null || email.isEmpty() || password == null || password.isEmpty()) {
                response.put("success", false);
                response.put("error", "Please fill out all the fields");
                return ResponseEntity.badRequest().body(response);
            }

            Student existingStudent = studentService.findByEmail(email);
            if (existingStudent != null) {
                response.put("success", false);
                response.put("error", "Email already exists");
                return ResponseEntity.badRequest().body(response);
            }

            Student student = Student.builder()
                    .name(name)
                    .email(email)
                    .password(cryptoUtils.hashPassword(password))
                    .phoneNumber(phoneNumber)
                    .build();
            studentService.addStudent(student);

            response.put("success", true);
            response.put("message", "Student registration completed successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getLocalizedMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}