package com.railway.repository;

import com.railway.model.Passenger;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PassengerRepository extends MongoRepository<Passenger, String> {
    List<Passenger> findByFullNameContainingIgnoreCase(String name);
    Optional<Passenger> findFirstByFullNameIgnoreCaseAndAge(String fullName, int age);
}
