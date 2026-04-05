package com.example.library.repository;

import com.example.library.model.Student;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface IStudentRepository extends MongoRepository<Student, String> {
    Student findByEmailAndPassword(String email, String password);
    Student findByEmail(String email);
}