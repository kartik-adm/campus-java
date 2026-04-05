package com.example.library.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "job")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Job {
    @Id
    private String id;
    private String companyId; // Added field to link to Company
    private String jobTitle;
    private String description;
    private String domain;
    private String salary;
    private String companyName;
    private Number eligibleMarks;
    private String department;
    private String location;
    private String status = "posted";
}