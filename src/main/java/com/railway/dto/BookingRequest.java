package com.railway.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

public class BookingRequest {

    private String userId = "demo-user";

    @NotBlank(message = "Source station is required")
    private String source;

    @NotBlank(message = "Destination station is required")
    private String destination;

    @NotBlank(message = "Journey date is required")
    private String journeyDate;

    @NotBlank(message = "Travel class is required")
    private String travelClass;

    @NotBlank(message = "Quota is required")
    private String quota;

    private String preferredTrainId;

    private String idempotencyKey;

    @NotEmpty(message = "At least one passenger must be selected")
    @Valid
    private List<PassengerInput> passengers = new ArrayList<>();

    public static class PassengerInput {
        private String passengerId;

        @NotBlank(message = "Passenger name is required")
        private String fullName;

        @Min(value = 1, message = "Age must be at least 1")
        @Max(value = 120, message = "Age must be at most 120")
        private int age;

        @NotBlank(message = "Gender is required")
        private String gender;

        @NotBlank(message = "Berth preference is required")
        private String berthPreference;

        private boolean saveProfile;
        private String relationship;
        private String contactInfo;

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
        public boolean isSaveProfile() { return saveProfile; }
        public void setSaveProfile(boolean saveProfile) { this.saveProfile = saveProfile; }
        public String getRelationship() { return relationship; }
        public void setRelationship(String relationship) { this.relationship = relationship; }
        public String getContactInfo() { return contactInfo; }
        public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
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
    public String getPreferredTrainId() { return preferredTrainId; }
    public void setPreferredTrainId(String preferredTrainId) { this.preferredTrainId = preferredTrainId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public List<PassengerInput> getPassengers() { return passengers; }
    public void setPassengers(List<PassengerInput> passengers) { this.passengers = passengers; }
}
