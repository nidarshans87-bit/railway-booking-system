package com.railway.repository;

import com.railway.model.NotificationRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<NotificationRecord, String> {
    List<NotificationRecord> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}
