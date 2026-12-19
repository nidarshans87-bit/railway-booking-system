package com.railway.repository;

import com.railway.model.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}
