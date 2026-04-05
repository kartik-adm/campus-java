package com.example.library.repository;

import com.example.library.model.Application;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IApplicationRepository extends MongoRepository<Application,String > {
    List<Application> findByStatus(String status);
}
