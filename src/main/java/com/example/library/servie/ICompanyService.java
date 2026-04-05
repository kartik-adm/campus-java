package com.example.library.servie;

import com.example.library.model.Company;
import com.example.library.model.Job;

import java.util.List;

public interface ICompanyService {
    Company addCompany(Company company);
    Company updateCompany(Company company);
    Company getById(String id);
    List<Company> getAll();
    void deleteCompany(String id);
    Company findByEmailAndPassword(String email, String password);
    Company findByEmail(String email);
    List<Job> getAllJobs();
    Company addJob(Company company, Job job);
}
