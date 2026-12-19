package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "notifications")
public class NotificationRecord {

    @Id
    private String id;

    @Indexed
    private String bookingId;

    private String channel; // EMAIL, SLACK
    private String event;   // BOOKING_CONFIRMED, BOOKING_FAILED, BOOKING_CANCELLED
    private String status;  // SENT, SKIPPED, FAILED
    private String message;
    private Instant createdAt;

    public NotificationRecord() {
        this.createdAt = Instant.now();
    }

    public NotificationRecord(String bookingId, String channel, String event, String status, String message) {
        this.bookingId = bookingId;
        this.channel = channel;
        this.event = event;
        this.status = status;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBookingId() { return bookingId; }
    public void setBookingId(String bookingId) { this.bookingId = bookingId; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }

    public String getEvent() { return event; }
    public void setEvent(String event) { this.event = event; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
