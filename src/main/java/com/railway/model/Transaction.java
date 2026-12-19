package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "transactions")
public class Transaction {

    public enum TransactionType {
        DEBIT,
        REFUND
    }

    public enum TransactionStatus {
        SUCCESS,
        FAILED
    }

    @Id
    private String id;

    @Indexed
    private String bookingId;

    private String userId;
    private TransactionType type;
    private double amount;
    private TransactionStatus status;
    private String description;
    private Instant createdAt;

    public Transaction() {
        this.createdAt = Instant.now();
    }

    public Transaction(String bookingId, String userId, TransactionType type, double amount, TransactionStatus status, String description) {
        this.bookingId = bookingId;
        this.userId = userId;
        this.type = type;
        this.amount = amount;
        this.status = status;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public TransactionStatus getStatus() { return status; }
    public void setStatus(TransactionStatus status) { this.status = status; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
