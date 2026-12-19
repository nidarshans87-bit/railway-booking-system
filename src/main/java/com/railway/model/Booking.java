package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "bookings")
public class Booking {

    public enum BookingStatus {
        PROCESSING,
        CONFIRMED,
        FAILED,
        CANCELLED
    }

    public static class BookingPassenger {
        private String passengerId;
        private String fullName;
        private int age;
        private String gender;
        private String berthPreference;
        private String assignedCoachSeat;

        public BookingPassenger() {}

        public BookingPassenger(String passengerId, String fullName, int age, String gender, String berthPreference, String assignedCoachSeat) {
            this.passengerId = passengerId;
            this.fullName = fullName;
            this.age = age;
            this.gender = gender;
            this.berthPreference = berthPreference;
            this.assignedCoachSeat = assignedCoachSeat;
        }

        public String getPassengerId() { return passengerId; }
        public void setPassengerId(String passengerId) { this.passengerId = passengerId; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public int getAge() { return age; }
        public void setAge(int age) { this.age = age; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public String getBerthPreference() { return berthPreference; }
        public void setBerthPreference(String berthPreference) { this.berthPreference = berthPreference; }
        public String getAssignedCoachSeat() { return assignedCoachSeat; }
        public void setAssignedCoachSeat(String assignedCoachSeat) { this.assignedCoachSeat = assignedCoachSeat; }
    }

    public static class ProgressStep {
        private int stepNumber;
        private String label;
        private String status; // PENDING, IN_PROGRESS, COMPLETED, FAILED
        private String detail;
        private Instant timestamp;

        public ProgressStep() {}

        public ProgressStep(int stepNumber, String label, String status, String detail) {
            this.stepNumber = stepNumber;
            this.label = label;
            this.status = status;
            this.detail = detail;
            this.timestamp = Instant.now();
        }

        public int getStepNumber() { return stepNumber; }
        public void setStepNumber(int stepNumber) { this.stepNumber = stepNumber; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
        public Instant getTimestamp() { return timestamp; }
        public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
    }

    @Id
    private String id;

    @Indexed(unique = true)
    private String bookingReference;

    @Indexed
    private String userId;

    private String trainId;
    private String trainNumber;
    private String trainName;
    private String source;
    private String destination;
    private String journeyDate;
    private String travelClass;
    private String quota;
    private List<BookingPassenger> passengers = new ArrayList<>();
    private double totalFare;
    private BookingStatus status;
    private String failureReason;

    @Indexed
    private String idempotencyKey;

    private List<ProgressStep> progressSteps = new ArrayList<>();
    private int currentStepIndex;
    private Instant createdAt;
    private Instant updatedAt;

    public Booking() {
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBookingReference() { return bookingReference; }
    public void setBookingReference(String bookingReference) { this.bookingReference = bookingReference; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTrainId() { return trainId; }
    public void setTrainId(String trainId) { this.trainId = trainId; }

    public String getTrainNumber() { return trainNumber; }
    public void setTrainNumber(String trainNumber) { this.trainNumber = trainNumber; }

    public String getTrainName() { return trainName; }
    public void setTrainName(String trainName) { this.trainName = trainName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getJourneyDate() { return journeyDate; }
    public void setJourneyDate(String journeyDate) { this.journeyDate = journeyDate; }

    public String getTravelClass() { return travelClass; }
    public void setTravelClass(String travelClass) { this.travelClass = travelClass; }

    public String getQuota() { return quota; }
    public void setQuota(String quota) { this.quota = quota; }

    public List<BookingPassenger> getPassengers() { return passengers; }
    public void setPassengers(List<BookingPassenger> passengers) { this.passengers = passengers; }

    public double getTotalFare() { return totalFare; }
    public void setTotalFare(double totalFare) { this.totalFare = totalFare; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

    public List<ProgressStep> getProgressSteps() { return progressSteps; }
    public void setProgressSteps(List<ProgressStep> progressSteps) { this.progressSteps = progressSteps; }

    public int getCurrentStepIndex() { return currentStepIndex; }
    public void setCurrentStepIndex(int currentStepIndex) { this.currentStepIndex = currentStepIndex; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
