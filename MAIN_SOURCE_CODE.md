# Automated Railway Booking System — Main Source Code


---
## src\main\java\com\railway\controller\BookingController.java
```java
package com.railway.controller;

import com.railway.dto.BookingRequest;
import com.railway.model.Booking;
import com.railway.service.BookingEngineService;
import com.railway.service.PdfTicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingEngineService bookingEngineService;
    private final PdfTicketService pdfTicketService;

    public BookingController(BookingEngineService bookingEngineService,
                             PdfTicketService pdfTicketService) {
        this.bookingEngineService = bookingEngineService;
        this.pdfTicketService = pdfTicketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Booking createBooking(@Valid @RequestBody BookingRequest request) {
        return bookingEngineService.initiateBooking(request);
    }

    @GetMapping("/{id}")
    public Booking getBooking(@PathVariable String id) {
        return bookingEngineService.getBookingById(id);
    }

    @GetMapping("/user/{userId}")
    public List<Booking> getUserBookings(@PathVariable String userId) {
        return bookingEngineService.getBookingsByUserId(userId);
    }

    @PostMapping("/{id}/cancel")
    public Booking cancelBooking(@PathVariable String id) {
        return bookingEngineService.cancelBooking(id);
    }

    @GetMapping("/{id}/progress")
    public Map<String, Object> getProgress(@PathVariable String id) {
        Booking b = bookingEngineService.getBookingById(id);
        return Map.of(
                "bookingId", b.getId(),
                "bookingReference", b.getBookingReference(),
                "status", b.getStatus(),
                "currentStepIndex", b.getCurrentStepIndex(),
                "failureReason", b.getFailureReason() != null ? b.getFailureReason() : "",
                "steps", b.getProgressSteps()
        );
    }

    @GetMapping("/{id}/ticket")
    public ResponseEntity<byte[]> downloadTicket(@PathVariable String id) {
        Booking booking = bookingEngineService.getBookingById(id);
        byte[] pdf = pdfTicketService.generateTicketPdf(booking);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + booking.getBookingReference() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}

```

---
## src\main\java\com\railway\controller\PassengerController.java
```java
package com.railway.controller;

import com.railway.model.Passenger;
import com.railway.service.PassengerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/passengers")
public class PassengerController {

    private final PassengerService passengerService;

    public PassengerController(PassengerService passengerService) {
        this.passengerService = passengerService;
    }

    @GetMapping
    public List<Passenger> getAll(@RequestParam(required = false) String search) {
        return passengerService.getAllPassengers(search);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Passenger create(@Valid @RequestBody Passenger passenger) {
        return passengerService.createPassenger(passenger);
    }

    @GetMapping("/{id}")
    public Passenger getById(@PathVariable String id) {
        return passengerService.getPassengerById(id);
    }

    @PutMapping("/{id}")
    public Passenger update(@PathVariable String id, @Valid @RequestBody Passenger passenger) {
        return passengerService.updatePassenger(id, passenger);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        passengerService.deletePassenger(id);
    }
}

```

---
## src\main\java\com\railway\controller\TerminalBookingSessionController.java
```java
package com.railway.controller;

import com.railway.dto.BookingRequest;
import com.railway.model.Booking;
import com.railway.service.TerminalBookingSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/terminal-sessions")
public class TerminalBookingSessionController {

    private final TerminalBookingSessionService sessionService;

    public TerminalBookingSessionController(TerminalBookingSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TerminalBookingSessionService.TerminalBookingSession create(@Valid @RequestBody BookingRequest request) {
        return sessionService.createSession(request);
    }

    @GetMapping("/latest")
    public TerminalBookingSessionService.TerminalBookingSession getLatest() {
        return sessionService.getLatestSession().orElse(null);
    }

    @GetMapping("/{sessionId}")
    public TerminalBookingSessionService.TerminalBookingSession getSession(@PathVariable String sessionId) {
        return sessionService.getSession(sessionId);
    }

    @PostMapping("/{sessionId}/start")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Booking startBooking(@PathVariable String sessionId) {
        return sessionService.startSessionBooking(sessionId);
    }
}

```

---
## src\main\java\com\railway\controller\TerminalPassengerController.java
```java
package com.railway.controller;

import com.railway.dto.BookingRequest;
import com.railway.service.TerminalPassengerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/terminal-passengers")
public class TerminalPassengerController {

    private final TerminalPassengerService terminalPassengerService;

    public TerminalPassengerController(TerminalPassengerService terminalPassengerService) {
        this.terminalPassengerService = terminalPassengerService;
    }

    @PostMapping("/request")
    public TerminalPassengerService.TerminalEntryState requestTerminalEntry() {
        return terminalPassengerService.createPendingRequest();
    }

    @GetMapping("/status/{requestId}")
    public TerminalPassengerService.TerminalEntryState getStatus(@PathVariable String requestId) {
        return terminalPassengerService.getStatus(requestId);
    }

    @PostMapping("/submit/{requestId}")
    public TerminalPassengerService.TerminalEntryState submitFallback(
            @PathVariable String requestId,
            @Valid @RequestBody BookingRequest.PassengerInput input) {
        return terminalPassengerService.submitFromFallback(requestId, input);
    }
}

```

---
## src\main\java\com\railway\controller\TrainController.java
```java
package com.railway.controller;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import com.railway.service.TrainService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trains")
public class TrainController {

    private final TrainService trainService;

    public TrainController(TrainService trainService) {
        this.trainService = trainService;
    }

    @GetMapping
    public List<Train> getAll() {
        return trainService.getAllTrains();
    }

    @PostMapping("/search")
    public List<Train> search(@Valid @RequestBody TrainSearchRequest request) {
        return trainService.searchTrains(request);
    }
}

```

---
## src\main\java\com\railway\controller\TransactionAndNotificationController.java
```java
package com.railway.controller;

import com.railway.model.NotificationRecord;
import com.railway.model.Transaction;
import com.railway.service.NotificationService;
import com.railway.service.WalletService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TransactionAndNotificationController {

    private final WalletService walletService;
    private final NotificationService notificationService;

    public TransactionAndNotificationController(WalletService walletService,
                                                NotificationService notificationService) {
        this.walletService = walletService;
        this.notificationService = notificationService;
    }

    @GetMapping("/transactions/{bookingId}")
    public List<Transaction> getTransactions(@PathVariable String bookingId) {
        return walletService.getTransactionsByBookingId(bookingId);
    }

    @GetMapping("/notifications/{bookingId}")
    public List<NotificationRecord> getNotifications(@PathVariable String bookingId) {
        return notificationService.getNotificationsByBookingId(bookingId);
    }
}

```

---
## src\main\java\com\railway\controller\WalletController.java
```java
package com.railway.controller;

import com.railway.model.Wallet;
import com.railway.service.WalletService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/{userId}")
    public Wallet getWallet(@PathVariable String userId) {
        return walletService.getOrCreateWallet(userId);
    }
}

```

---
## src\main\java\com\railway\dto\BookingRequest.java
```java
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

```

---
## src\main\java\com\railway\dto\TrainSearchRequest.java
```java
package com.railway.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class TrainSearchRequest {
    @NotBlank(message = "Source station is required")
    private String source;

    @NotBlank(message = "Destination station is required")
    private String destination;

    @NotBlank(message = "Journey date is required")
    private String journeyDate;

    @NotBlank(message = "Class is required")
    private String travelClass;

    @NotBlank(message = "Quota is required")
    private String quota;

    @Min(value = 1, message = "At least 1 passenger is required")
    private int passengerCount = 1;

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

    public int getPassengerCount() { return passengerCount; }
    public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }
}

```

---
## src\main\java\com\railway\exception\BusinessException.java
```java
package com.railway.exception;

public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}

```

---
## src\main\java\com\railway\exception\GlobalExceptionHandler.java
```java
package com.railway.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(ResourceNotFoundException ex) {
        return buildError(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusiness(BusinessException ex) {
        return buildError(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "Validation Failed");
        body.put("details", fieldErrors);
        body.put("message", "Invalid request data");
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error: " + ex.getMessage());
    }

    private ResponseEntity<Map<String, Object>> buildError(HttpStatus status, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}

```

---
## src\main\java\com\railway\exception\ResourceNotFoundException.java
```java
package com.railway.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

```

---
## src\main\java\com\railway\model\Booking.java
```java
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

```

---
## src\main\java\com\railway\model\NotificationRecord.java
```java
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

```

---
## src\main\java\com\railway\model\Passenger.java
```java
package com.railway.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "passengers")
public class Passenger {

    @Id
    private String id;

    @NotBlank(message = "Full name is required")
    private String fullName;

    @Min(value = 1, message = "Age must be at least 1")
    @Max(value = 120, message = "Age must be at most 120")
    private int age;

    @NotBlank(message = "Gender is required")
    private String gender;

    @NotBlank(message = "Berth preference is required")
    private String berthPreference;

    private String contactInfo;

    private String relationship;

    private Instant createdDate;

    public Passenger() {
        this.createdDate = Instant.now();
    }

    public Passenger(String fullName, int age, String gender, String berthPreference, String contactInfo, String relationship) {
        this.fullName = fullName;
        this.age = age;
        this.gender = gender;
        this.berthPreference = berthPreference;
        this.contactInfo = contactInfo;
        this.relationship = relationship;
        this.createdDate = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getBerthPreference() { return berthPreference; }
    public void setBerthPreference(String berthPreference) { this.berthPreference = berthPreference; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }

    public Instant getCreatedDate() { return createdDate; }
    public void setCreatedDate(Instant createdDate) { this.createdDate = createdDate; }

    @Override
    public String toString() {
        return "Passenger{id='" + id + "', fullName='" + fullName + "', age=" + age + ", relationship='" + relationship + "'}";
    }
}

```

---
## src\main\java\com\railway\model\Train.java
```java
package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "trains")
public class Train {

    @Id
    private String id;

    @Indexed(unique = true)
    private String trainNumber;

    private String trainName;
    private String source;
    private String destination;
    private String departureTime;
    private String arrivalTime;
    private String duration;

    private Map<String, Double> fareByClass = new HashMap<>();
    private Map<String, Integer> seatsByClass = new HashMap<>();
    private List<String> quotas = new ArrayList<>();

    public Train() {}

    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, String duration,
                 Map<String, Double> fareByClass, Map<String, Integer> seatsByClass, List<String> quotas) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.duration = duration;
        this.fareByClass = fareByClass;
        this.seatsByClass = seatsByClass;
        this.quotas = quotas;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTrainNumber() { return trainNumber; }
    public void setTrainNumber(String trainNumber) { this.trainNumber = trainNumber; }

    public String getTrainName() { return trainName; }
    public void setTrainName(String trainName) { this.trainName = trainName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getDepartureTime() { return departureTime; }
    public void setDepartureTime(String departureTime) { this.departureTime = departureTime; }

    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Map<String, Double> getFareByClass() { return fareByClass; }
    public void setFareByClass(Map<String, Double> fareByClass) { this.fareByClass = fareByClass; }

    public Map<String, Integer> getSeatsByClass() { return seatsByClass; }
    public void setSeatsByClass(Map<String, Integer> seatsByClass) { this.seatsByClass = seatsByClass; }

    public List<String> getQuotas() { return quotas; }
    public void setQuotas(List<String> quotas) { this.quotas = quotas; }
}

```

---
## src\main\java\com\railway\model\Transaction.java
```java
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

```

---
## src\main\java\com\railway\model\Wallet.java
```java
package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "wallets")
public class Wallet {

    @Id
    private String id;

    @Indexed(unique = true)
    private String userId;

    private double balance;
    private String currency = "INR";
    private Instant updatedAt;

    public Wallet() {
        this.updatedAt = Instant.now();
    }

    public Wallet(String userId, double balance) {
        this.userId = userId;
        this.balance = balance;
        this.currency = "INR";
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

```

---
## src\main\java\com\railway\RailwayBookingApplication.java
```java
package com.railway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class RailwayBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(RailwayBookingApplication.class, args);
    }
}

```

---
## src\main\java\com\railway\repository\BookingRepository.java
```java
package com.railway.repository;

import com.railway.model.Booking;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends MongoRepository<Booking, String> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);
    Optional<Booking> findByBookingReference(String bookingReference);
}

```

---
## src\main\java\com\railway\repository\NotificationRepository.java
```java
package com.railway.repository;

import com.railway.model.NotificationRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<NotificationRecord, String> {
    List<NotificationRecord> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}

```

---
## src\main\java\com\railway\repository\PassengerRepository.java
```java
package com.railway.repository;

import com.railway.model.Passenger;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PassengerRepository extends MongoRepository<Passenger, String> {
    List<Passenger> findByFullNameContainingIgnoreCase(String name);
    Optional<Passenger> findFirstByFullNameIgnoreCaseAndAge(String fullName, int age);
}

```

---
## src\main\java\com\railway\repository\TrainRepository.java
```java
package com.railway.repository;

import com.railway.model.Train;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TrainRepository extends MongoRepository<Train, String> {
    Optional<Train> findByTrainNumber(String trainNumber);
    List<Train> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
}

```

---
## src\main\java\com\railway\repository\TransactionRepository.java
```java
package com.railway.repository;

import com.railway.model.Transaction;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface TransactionRepository extends MongoRepository<Transaction, String> {
    List<Transaction> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}

```

---
## src\main\java\com\railway\repository\WalletRepository.java
```java
package com.railway.repository;

import com.railway.model.Wallet;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface WalletRepository extends MongoRepository<Wallet, String> {
    Optional<Wallet> findByUserId(String userId);
}

```

---
## src\main\java\com\railway\service\BookingEngineService.java
```java
package com.railway.service;

import com.railway.dto.BookingRequest;
import com.railway.exception.BusinessException;
import com.railway.exception.ResourceNotFoundException;
import com.railway.model.Booking;
import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BookingEngineService {

    private static final Logger log = LoggerFactory.getLogger(BookingEngineService.class);

    private static final List<String> STEP_LABELS = List.of(
            "Booking request received",
            "Searching available trains",
            "Checking seat availability",
            "Selecting suitable train",
            "Confirming passenger details",
            "Calculating fare",
            "Processing demo payment",
            "Saving booking to MongoDB",
            "Generating ticket",
            "Sending notification"
    );

    private final BookingRepository bookingRepository;
    private final TrainService trainService;
    private final PassengerService passengerService;
    private final WalletService walletService;
    private final PdfTicketService pdfTicketService;
    private final NotificationService notificationService;
    private final MongoTemplate mongoTemplate;

    public BookingEngineService(BookingRepository bookingRepository,
                                TrainService trainService,
                                PassengerService passengerService,
                                WalletService walletService,
                                PdfTicketService pdfTicketService,
                                NotificationService notificationService,
                                MongoTemplate mongoTemplate) {
        this.bookingRepository = bookingRepository;
        this.trainService = trainService;
        this.passengerService = passengerService;
        this.walletService = walletService;
        this.pdfTicketService = pdfTicketService;
        this.notificationService = notificationService;
        this.mongoTemplate = mongoTemplate;
    }

    public Booking initiateBooking(BookingRequest request) {
        if (StringUtils.hasText(request.getIdempotencyKey())) {
            Optional<Booking> existing = bookingRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        Booking booking = createInitialBooking(request);
        Booking saved = bookingRepository.save(booking);
        executeBookingAsync(saved.getId(), request);
        return saved;
    }

    public Booking executeBookingSync(BookingRequest request) {
        if (StringUtils.hasText(request.getIdempotencyKey())) {
            Optional<Booking> existing = bookingRepository.findByIdempotencyKey(request.getIdempotencyKey());
            if (existing.isPresent()) {
                return existing.get();
            }
        }
        Booking saved = bookingRepository.save(createInitialBooking(request));
        return processBooking(saved.getId(), request, 0L);
    }

    @Async
    public void executeBookingAsync(String bookingId, BookingRequest request) {
        processBooking(bookingId, request, 1200L);
    }

    public Booking processBooking(String bookingId, BookingRequest request, long stepDelayMs) {
        Booking booking = getBookingById(bookingId);
        String travelClass = request.getTravelClass().trim().toUpperCase();
        String quota = request.getQuota().trim().toUpperCase();
        int paxCount = request.getPassengers().size();

        try {
            // Step 1: Booking request received
            markStepInProgress(booking, 0, "Receiving booking request from terminal/API");
            pause(stepDelayMs);
            markStepCompleted(booking, 0, "Request received: " + request.getSource() + " -> " + request.getDestination() + " (" + paxCount + " pax)");

            // Step 2: Searching available trains
            markStepInProgress(booking, 1, "Searching available trains on " + request.getSource() + " -> " + request.getDestination());
            pause(stepDelayMs);
            var searchReq = new com.railway.dto.TrainSearchRequest();
            searchReq.setSource(request.getSource());
            searchReq.setDestination(request.getDestination());
            searchReq.setJourneyDate(request.getJourneyDate());
            searchReq.setTravelClass(travelClass);
            searchReq.setQuota(quota);
            searchReq.setPassengerCount(paxCount);
            List<Train> candidates = trainService.searchTrains(searchReq);
            if (candidates.isEmpty()) {
                return failBooking(booking, 1, "No trains operate on route " + request.getSource() + " -> " + request.getDestination() + " for class " + travelClass);
            }
            markStepCompleted(booking, 1, "Found " + candidates.size() + " available train(s)");

            // Step 3: Checking seat availability
            markStepInProgress(booking, 2, "Checking seat availability for " + paxCount + " passenger(s) in " + travelClass);
            pause(stepDelayMs);
            Optional<Train> suitableOpt = trainService.findBestSuitableTrain(
                    request.getSource(), request.getDestination(), travelClass, quota, paxCount, request.getPreferredTrainId());
            if (suitableOpt.isEmpty()) {
                return failBooking(booking, 2, "Insufficient seats in " + travelClass + " for " + paxCount + " passenger(s)");
            }
            markStepCompleted(booking, 2, "Sufficient seats verified in " + travelClass);

            // Step 4: Selecting suitable train
            Train selectedTrain = suitableOpt.get();
            markStepInProgress(booking, 3, "Selecting suitable train");
            pause(stepDelayMs);
            booking.setTrainId(selectedTrain.getId());
            booking.setTrainNumber(selectedTrain.getTrainNumber());
            booking.setTrainName(selectedTrain.getTrainName());
            markStepCompleted(booking, 3, "Selected " + selectedTrain.getTrainNumber() + " - " + selectedTrain.getTrainName());

            // Step 5: Confirming passenger details
            markStepInProgress(booking, 4, "Confirming passenger profiles from MongoDB");
            pause(stepDelayMs);
            List<Booking.BookingPassenger> confirmedPassengers = resolvePassengers(request.getPassengers(), travelClass);
            booking.setPassengers(confirmedPassengers);
            markStepCompleted(booking, 4, confirmedPassengers.size() + " passenger(s) confirmed");

            // Step 6: Calculating fare
            markStepInProgress(booking, 5, "Calculating demo fare for " + travelClass + " (" + quota + ")");
            pause(stepDelayMs);
            double totalFare = trainService.calculateTotalFare(selectedTrain, travelClass, quota, paxCount);
            booking.setTotalFare(totalFare);
            markStepCompleted(booking, 5, String.format("Total demo fare: INR %.2f", totalFare));

            // Step 7: Processing demo payment
            markStepInProgress(booking, 6, "Debiting demo wallet (" + booking.getUserId() + ")");
            pause(stepDelayMs);
            boolean paid = walletService.debitAtomically(
                    booking.getUserId(), totalFare, booking.getId(),
                    "Demo booking " + booking.getBookingReference() + " (" + selectedTrain.getTrainNumber() + ")");
            if (!paid) {
                return failBooking(booking, 6, String.format("Insufficient demo wallet balance for INR %.2f", totalFare));
            }
            markStepCompleted(booking, 6, String.format("Demo payment of INR %.2f successful", totalFare));

            // Step 8: Saving booking to MongoDB
            markStepInProgress(booking, 7, "Reserving seats & saving booking in MongoDB");
            pause(stepDelayMs);
            boolean seatsReserved = trainService.reserveSeatsAtomically(selectedTrain.getId(), travelClass, paxCount);
            if (!seatsReserved) {
                walletService.refundAtomically(booking.getUserId(), totalFare, booking.getId(),
                        "Auto-refund: seats became unavailable for " + booking.getBookingReference());
                return failBooking(booking, 7, "Seats became unavailable during reservation; demo payment refunded");
            }
            booking.setStatus(Booking.BookingStatus.CONFIRMED);
            booking.setUpdatedAt(Instant.now());
            bookingRepository.save(booking);
            markStepCompleted(booking, 7, "Booking confirmed in MongoDB (Ref: " + booking.getBookingReference() + ")");

            // Step 9: Generating ticket
            markStepInProgress(booking, 8, "Generating PDF demo ticket");
            pause(stepDelayMs);
            pdfTicketService.generateTicketPdf(booking);
            markStepCompleted(booking, 8, "PDF demo ticket ready for download");

            // Step 10: Sending notification
            markStepInProgress(booking, 9, "Dispatching configured Email & Slack notifications");
            pause(stepDelayMs);
            notificationService.notifyBookingEvent(booking, "BOOKING_CONFIRMED");
            markStepCompleted(booking, 9, "Notification workflow completed");

            log.info("Automated demo booking CONFIRMED ref={}", booking.getBookingReference());
            return booking;
        } catch (Exception ex) {
            log.error("Automated booking failed ref={}: {}", booking.getBookingReference(), ex.getMessage());
            int idx = Math.max(0, Math.min(booking.getCurrentStepIndex(), STEP_LABELS.size() - 1));
            return failBooking(booking, idx, "Booking error: " + ex.getMessage());
        }
    }

    public Booking cancelBooking(String bookingId) {
        Query query = new Query(Criteria.where("_id").is(bookingId).and("status").is(Booking.BookingStatus.CONFIRMED));
        Update update = new Update()
                .set("status", Booking.BookingStatus.CANCELLED)
                .set("updatedAt", Instant.now());

        Booking cancelled = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Booking.class);

        if (cancelled == null) {
            Booking existing = getBookingById(bookingId);
            if (existing.getStatus() == Booking.BookingStatus.CANCELLED) {
                throw new BusinessException("Booking is already cancelled. Duplicate refunds are not permitted.");
            }
            throw new BusinessException("Only CONFIRMED bookings can be cancelled. Current status: " + existing.getStatus());
        }

        if (cancelled.getTrainId() != null && cancelled.getPassengers() != null && !cancelled.getPassengers().isEmpty()) {
            trainService.restoreSeatsAtomically(cancelled.getTrainId(), cancelled.getTravelClass(), cancelled.getPassengers().size());
        }
        if (cancelled.getTotalFare() > 0) {
            walletService.refundAtomically(cancelled.getUserId(), cancelled.getTotalFare(), cancelled.getId(),
                    "Demo refund for cancelled booking " + cancelled.getBookingReference());
        }
        notificationService.notifyBookingEvent(cancelled, "BOOKING_CANCELLED");
        log.info("Cancelled demo booking ref={}", cancelled.getBookingReference());
        return cancelled;
    }

    public Booking getBookingById(String id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }

    public List<Booking> getBookingsByUserId(String userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    private Booking createInitialBooking(BookingRequest request) {
        Booking booking = new Booking();
        booking.setBookingReference("DEMO-PNR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setUserId(StringUtils.hasText(request.getUserId()) ? request.getUserId() : "demo-user");
        booking.setSource(request.getSource());
        booking.setDestination(request.getDestination());
        booking.setJourneyDate(request.getJourneyDate());
        booking.setTravelClass(request.getTravelClass().toUpperCase());
        booking.setQuota(request.getQuota().toUpperCase());
        booking.setIdempotencyKey(request.getIdempotencyKey());
        booking.setStatus(Booking.BookingStatus.PROCESSING);
        booking.setCurrentStepIndex(0);

        List<Booking.ProgressStep> steps = new ArrayList<>();
        for (int i = 0; i < STEP_LABELS.size(); i++) {
            steps.add(new Booking.ProgressStep(i + 1, STEP_LABELS.get(i), "PENDING", "Waiting"));
        }
        booking.setProgressSteps(steps);
        return booking;
    }

    private List<Booking.BookingPassenger> resolvePassengers(List<BookingRequest.PassengerInput> inputs, String travelClass) {
        List<Booking.BookingPassenger> result = new ArrayList<>();
        String coachPrefix = switch (travelClass) {
            case "1A" -> "H1";
            case "2A" -> "A1";
            case "3A" -> "B1";
            case "CC" -> "C1";
            default -> "S1";
        };
        int seatNum = 11;
        for (BookingRequest.PassengerInput input : inputs) {
            String paxId = input.getPassengerId();
            if (StringUtils.hasText(paxId)) {
                Passenger stored = passengerService.getPassengerById(paxId);
                result.add(new Booking.BookingPassenger(
                        stored.getId(), stored.getFullName(), stored.getAge(),
                        stored.getGender(), stored.getBerthPreference(), coachPrefix + "-" + (seatNum++)));
            } else {
                if (input.isSaveProfile()) {
                    Passenger saved = passengerService.saveOrReuseProfile(new Passenger(
                            input.getFullName(), input.getAge(), input.getGender(),
                            input.getBerthPreference(), input.getContactInfo(),
                            StringUtils.hasText(input.getRelationship()) ? input.getRelationship() : "Guest"));
                    paxId = saved.getId();
                }
                result.add(new Booking.BookingPassenger(
                        paxId, input.getFullName(), input.getAge(),
                        input.getGender().toUpperCase(), input.getBerthPreference().toUpperCase(),
                        coachPrefix + "-" + (seatNum++)));
            }
        }
        return result;
    }

    private void markStepInProgress(Booking booking, int index, String detail) {
        booking.setCurrentStepIndex(index);
        Booking.ProgressStep step = booking.getProgressSteps().get(index);
        step.setStatus("IN_PROGRESS");
        step.setDetail(detail);
        step.setTimestamp(Instant.now());
        booking.setUpdatedAt(Instant.now());
        bookingRepository.save(booking);
    }

    private void markStepCompleted(Booking booking, int index, String detail) {
        Booking.ProgressStep step = booking.getProgressSteps().get(index);
        step.setStatus("COMPLETED");
        step.setDetail(detail);
        step.setTimestamp(Instant.now());
        booking.setUpdatedAt(Instant.now());
        bookingRepository.save(booking);
    }

    private Booking failBooking(Booking booking, int failedStepIndex, String reason) {
        Booking.ProgressStep step = booking.getProgressSteps().get(failedStepIndex);
        step.setStatus("FAILED");
        step.setDetail(reason);
        step.setTimestamp(Instant.now());
        booking.setStatus(Booking.BookingStatus.FAILED);
        booking.setFailureReason(reason);
        booking.setUpdatedAt(Instant.now());
        Booking saved = bookingRepository.save(booking);
        notificationService.notifyBookingEvent(saved, "BOOKING_FAILED");
        return saved;
    }

    private void pause(long ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

```

---
## src\main\java\com\railway\service\DataSeeder.java
```java
package com.railway.service;

import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.model.Wallet;
import com.railway.repository.PassengerRepository;
import com.railway.repository.TrainRepository;
import com.railway.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final TrainRepository trainRepository;
    private final WalletRepository walletRepository;
    private final PassengerRepository passengerRepository;
    private final RailwayInfoService railwayInfoService;

    @Value("${app.demo.default-user-id:demo-user}")
    private String defaultUserId;

    @Value("${app.demo.initial-wallet-balance:5000.0}")
    private double initialBalance;

    public DataSeeder(TrainRepository trainRepository,
                      WalletRepository walletRepository,
                      PassengerRepository passengerRepository,
                      RailwayInfoService railwayInfoService) {
        this.trainRepository = trainRepository;
        this.walletRepository = walletRepository;
        this.passengerRepository = passengerRepository;
        this.railwayInfoService = railwayInfoService;
    }

    @Override
    public void run(String... args) {
        seedTrainsIfEmpty();
        seedDemoWalletIfMissing();
        seedPassengersIfEmpty();
    }

    private void seedTrainsIfEmpty() {
        List<String> allQuotas = List.of("GENERAL", "TATKAL", "LADIES", "SENIOR_CITIZEN");

        List<Train> sampleTrains = List.of(
                new Train("12952", "Mumbai Rajdhani Express", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "16:55", "08:35", "15h 40m",
                        Map.of("3A", 1450.0, "2A", 2150.0, "1A", 3650.0),
                        Map.of("3A", 42, "2A", 24, "1A", 10),
                        allQuotas),
                new Train("12951", "New Delhi Rajdhani Express", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "17:00", "08:32", "15h 32m",
                        Map.of("3A", 1450.0, "2A", 2150.0, "1A", 3650.0),
                        Map.of("3A", 40, "2A", 22, "1A", 8),
                        allQuotas),
                new Train("12954", "August Kranti Rajdhani", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "17:15", "10:05", "16h 50m",
                        Map.of("3A", 1320.0, "2A", 1980.0, "1A", 3450.0),
                        Map.of("3A", 36, "2A", 18, "1A", 8),
                        allQuotas),
                new Train("12138", "Punjab Mail Express", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "05:10", "07:35", "26h 25m",
                        Map.of("SL", 620.0, "3A", 1180.0, "2A", 1740.0),
                        Map.of("SL", 72, "3A", 30, "2A", 14),
                        allQuotas),
                new Train("12008", "Shatabdi Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "06:00", "10:55", "04h 55m",
                        Map.of("CC", 780.0, "1A", 1520.0),
                        Map.of("CC", 65, "1A", 12),
                        allQuotas),
                new Train("12007", "Mysuru Shatabdi Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "15:15", "20:05", "04h 50m",
                        Map.of("CC", 780.0, "1A", 1520.0),
                        Map.of("CC", 60, "1A", 10),
                        allQuotas),
                new Train("12657", "Bengaluru Mail", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "22:50", "04:35", "05h 45m",
                        Map.of("SL", 290.0, "3A", 690.0, "2A", 1050.0, "1A", 1750.0),
                        Map.of("SL", 95, "3A", 44, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12658", "Chennai Mail", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "22:40", "04:30", "05h 50m",
                        Map.of("SL", 290.0, "3A", 690.0, "2A", 1050.0, "1A", 1750.0),
                        Map.of("SL", 88, "3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12627", "Karnataka Express", "Bengaluru City (SBC)", "New Delhi (NDLS)",
                        "19:20", "09:00", "37h 40m",
                        Map.of("SL", 840.0, "3A", 1890.0, "2A", 2780.0, "1A", 4620.0),
                        Map.of("SL", 80, "3A", 38, "2A", 16, "1A", 6),
                        allQuotas),
                new Train("22691", "Bengaluru Rajdhani", "Bengaluru City (SBC)", "New Delhi (NDLS)",
                        "20:00", "05:30", "33h 30m",
                        Map.of("3A", 2150.0, "2A", 3120.0, "1A", 5100.0),
                        Map.of("3A", 28, "2A", 14, "1A", 5),
                        allQuotas),
                new Train("12302", "Howrah Rajdhani Express", "New Delhi (NDLS)", "Howrah Jn (HWH)",
                        "16:50", "09:55", "17h 05m",
                        Map.of("3A", 1580.0, "2A", 2320.0, "1A", 3980.0),
                        Map.of("3A", 40, "2A", 22, "1A", 8),
                        allQuotas),
                new Train("12760", "Charminar Express", "Chennai Central (MAS)", "Hyderabad Deccan (HYB)",
                        "18:10", "06:40", "12h 30m",
                        Map.of("SL", 420.0, "3A", 990.0, "2A", 1480.0),
                        Map.of("SL", 85, "3A", 48, "2A", 18),
                        allQuotas),
                new Train("12759", "Charminar Express", "Hyderabad Deccan (HYB)", "Chennai Central (MAS)",
                        "18:00", "06:35", "12h 35m",
                        Map.of("SL", 420.0, "3A", 990.0, "2A", 1480.0),
                        Map.of("SL", 82, "3A", 44, "2A", 16),
                        allQuotas),
                new Train("12301", "New Delhi Rajdhani Express", "Howrah Jn (HWH)", "New Delhi (NDLS)",
                        "16:50", "10:05", "17h 15m",
                        Map.of("3A", 1580.0, "2A", 2320.0, "1A", 3980.0),
                        Map.of("3A", 38, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12958", "Swarna Jayanti Rajdhani", "Ahmedabad Jn (ADI)", "New Delhi (NDLS)",
                        "17:45", "07:30", "13h 45m",
                        Map.of("3A", 1290.0, "2A", 1890.0, "1A", 3220.0),
                        Map.of("3A", 45, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12957", "Ahmedabad Rajdhani Express", "New Delhi (NDLS)", "Ahmedabad Jn (ADI)",
                        "19:55", "09:40", "13h 45m",
                        Map.of("3A", 1290.0, "2A", 1890.0, "1A", 3220.0),
                        Map.of("3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12015", "Ajmer Shatabdi Express", "New Delhi (NDLS)", "Jaipur Jn (JP)",
                        "06:05", "10:40", "04h 35m",
                        Map.of("CC", 710.0, "1A", 1420.0),
                        Map.of("CC", 60, "1A", 10),
                        allQuotas),
                new Train("12016", "New Delhi Shatabdi Express", "Jaipur Jn (JP)", "New Delhi (NDLS)",
                        "17:50", "22:30", "04h 40m",
                        Map.of("CC", 710.0, "1A", 1420.0),
                        Map.of("CC", 58, "1A", 10),
                        allQuotas),
                new Train("12124", "Deccan Queen Express", "Pune Jn (PUNE)", "Mumbai CSMT (CSMT)",
                        "07:15", "10:25", "03h 10m",
                        Map.of("CC", 360.0, "2A", 720.0),
                        Map.of("CC", 75, "2A", 22),
                        allQuotas),
                new Train("12123", "Deccan Queen Express", "Mumbai CSMT (CSMT)", "Pune Jn (PUNE)",
                        "17:10", "20:25", "03h 15m",
                        Map.of("CC", 360.0, "2A", 720.0),
                        Map.of("CC", 70, "2A", 20),
                        allQuotas),
                new Train("12296", "Sanghamitra Express", "Bengaluru City (SBC)", "Patna Jn (PNBE)",
                        "09:00", "06:20", "45h 20m",
                        Map.of("SL", 940.0, "3A", 2210.0, "2A", 3190.0),
                        Map.of("SL", 90, "3A", 36, "2A", 14),
                        allQuotas),
                new Train("12420", "Gomti Express", "New Delhi (NDLS)", "Lucknow Charbagh (LKO)",
                        "12:20", "21:30", "09h 10m",
                        Map.of("CC", 640.0, "2A", 1210.0),
                        Map.of("CC", 64, "2A", 18),
                        allQuotas),
                new Train("12002", "Bhopal Shatabdi Express", "New Delhi (NDLS)", "Bhopal Jn (BPL)",
                        "06:00", "14:25", "08h 25m",
                        Map.of("CC", 1120.0, "1A", 2250.0),
                        Map.of("CC", 55, "1A", 10),
                        allQuotas),
                new Train("12678", "Ernakulam Intercity Express", "Bengaluru City (SBC)", "Ernakulam Jn (ERS)",
                        "06:10", "16:55", "10h 45m",
                        Map.of("CC", 580.0, "SL", 340.0),
                        Map.of("CC", 68, "SL", 90),
                        allQuotas),
                new Train("12675", "Kovai Express", "Chennai Central (MAS)", "Coimbatore Jn (CBE)",
                        "06:10", "14:05", "07h 55m",
                        Map.of("CC", 520.0, "SL", 310.0),
                        Map.of("CC", 72, "SL", 85),
                        allQuotas),
                new Train("12840", "Howrah Mail", "Chennai Central (MAS)", "Howrah Jn (HWH)",
                        "19:15", "22:55", "27h 40m",
                        Map.of("SL", 680.0, "3A", 1640.0, "2A", 2380.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12014", "Amritsar Shatabdi Express", "New Delhi (NDLS)", "Amritsar Jn (ASR)",
                        "16:30", "22:35", "06h 05m",
                        Map.of("CC", 890.0, "1A", 1740.0),
                        Map.of("CC", 62, "1A", 10),
                        allQuotas),
                new Train("22436", "Vande Bharat Express", "New Delhi (NDLS)", "Varanasi Jn (BSB)",
                        "06:00", "14:00", "08h 00m",
                        Map.of("CC", 1750.0, "1A", 3310.0),
                        Map.of("CC", 70, "1A", 12),
                        allQuotas),
                new Train("12424", "Dibrugarh Rajdhani Express", "New Delhi (NDLS)", "Guwahati (GHY)",
                        "16:20", "17:50", "25h 30m",
                        Map.of("3A", 2180.0, "2A", 3140.0, "1A", 5280.0),
                        Map.of("3A", 36, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("22823", "Bhubaneswar Rajdhani", "Bhubaneswar (BBS)", "New Delhi (NDLS)",
                        "09:30", "09:55", "24h 25m",
                        Map.of("3A", 1980.0, "2A", 2890.0, "1A", 4820.0),
                        Map.of("3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12724", "Telangana Express", "New Delhi (NDLS)", "Hyderabad Deccan (HYB)",
                        "16:00", "17:10", "25h 10m",
                        Map.of("SL", 690.0, "3A", 1720.0, "2A", 2490.0, "1A", 4190.0),
                        Map.of("SL", 80, "3A", 38, "2A", 16, "1A", 6),
                        allQuotas),
                new Train("12723", "Telangana Express", "Hyderabad Deccan (HYB)", "New Delhi (NDLS)",
                        "06:25", "07:40", "25h 15m",
                        Map.of("SL", 690.0, "3A", 1720.0, "2A", 2490.0, "1A", 4190.0),
                        Map.of("SL", 78, "3A", 36, "2A", 14, "1A", 6),
                        allQuotas),
                new Train("12610", "Mysuru Express", "Chennai Central (MAS)", "Mysuru Jn (MYS)",
                        "13:35", "22:30", "08h 55m",
                        Map.of("CC", 590.0, "SL", 320.0),
                        Map.of("CC", 66, "SL", 92),
                        allQuotas),
                new Train("12864", "Yesvantpur Howrah Express", "Bengaluru City (SBC)", "Howrah Jn (HWH)",
                        "19:35", "06:25", "34h 50m",
                        Map.of("SL", 760.0, "3A", 1890.0, "2A", 2740.0),
                        Map.of("SL", 84, "3A", 42, "2A", 16),
                        allQuotas),
                new Train("12613", "Tippu Superfast Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "11:30", "14:00", "02h 30m",
                        Map.of("CC", 340.0, "SL", 165.0, "3A", 510.0, "2A", 760.0),
                        Map.of("CC", 72, "SL", 90, "3A", 36, "2A", 16),
                        allQuotas),
                new Train("12614", "Tippu Superfast Express", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "14:15", "16:45", "02h 30m",
                        Map.of("CC", 340.0, "SL", 165.0, "3A", 510.0, "2A", 760.0),
                        Map.of("CC", 70, "SL", 88, "3A", 34, "2A", 16),
                        allQuotas),
                new Train("16216", "Chamundi Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "06:45", "09:40", "02h 55m",
                        Map.of("CC", 290.0, "SL", 145.0, "3A", 480.0),
                        Map.of("CC", 65, "SL", 95, "3A", 30),
                        allQuotas),
                new Train("16215", "Chamundi Express", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "18:15", "21:10", "02h 55m",
                        Map.of("CC", 290.0, "SL", 145.0, "3A", 480.0),
                        Map.of("CC", 62, "SL", 92, "3A", 28),
                        allQuotas),
                new Train("20607", "Mysuru Vande Bharat Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "13:05", "14:50", "01h 45m",
                        Map.of("CC", 595.0, "1A", 1150.0),
                        Map.of("CC", 78, "1A", 14),
                        allQuotas),
                new Train("20608", "Bengaluru-Mysuru Vande Bharat", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "10:20", "12:15", "01h 55m",
                        Map.of("CC", 595.0, "1A", 1150.0),
                        Map.of("CC", 74, "1A", 14),
                        allQuotas),
                new Train("16589", "Rani Chennamma Express", "Bengaluru City (SBC)", "Pune Jn (PUNE)",
                        "23:00", "16:20", "17h 20m",
                        Map.of("SL", 470.0, "3A", 1240.0, "2A", 1790.0, "1A", 3010.0),
                        Map.of("SL", 86, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("16590", "Rani Chennamma Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "14:10", "06:45", "16h 35m",
                        Map.of("SL", 470.0, "3A", 1240.0, "2A", 1790.0, "1A", 3010.0),
                        Map.of("SL", 84, "3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("11013", "LTT Coimbatore Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "01:55", "21:50", "19h 55m",
                        Map.of("SL", 450.0, "3A", 1190.0, "2A", 1720.0),
                        Map.of("SL", 90, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("11301", "Udyan Express", "Mumbai CSMT (CSMT)", "Bengaluru City (SBC)",
                        "08:10", "05:50", "21h 40m",
                        Map.of("SL", 520.0, "3A", 1360.0, "2A", 1960.0, "1A", 3290.0),
                        Map.of("SL", 88, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("11302", "Udyan Express", "Bengaluru City (SBC)", "Mumbai CSMT (CSMT)",
                        "20:40", "20:15", "23h 35m",
                        Map.of("SL", 520.0, "3A", 1360.0, "2A", 1960.0, "1A", 3290.0),
                        Map.of("SL", 86, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12785", "Kacheguda Bengaluru SF", "Hyderabad Deccan (HYB)", "Bengaluru City (SBC)",
                        "19:05", "06:25", "11h 20m",
                        Map.of("SL", 380.0, "3A", 990.0, "2A", 1430.0, "1A", 2390.0),
                        Map.of("SL", 92, "3A", 46, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12786", "Bengaluru Kacheguda SF", "Bengaluru City (SBC)", "Hyderabad Deccan (HYB)",
                        "18:20", "05:40", "11h 20m",
                        Map.of("SL", 380.0, "3A", 990.0, "2A", 1430.0, "1A", 2390.0),
                        Map.of("SL", 90, "3A", 44, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12009", "Mumbai Ahmedabad Shatabdi", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "06:20", "12:45", "06h 25m",
                        Map.of("CC", 980.0, "1A", 1940.0),
                        Map.of("CC", 70, "1A", 12),
                        allQuotas),
                new Train("12010", "Ahmedabad Mumbai Shatabdi", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "15:10", "21:35", "06h 25m",
                        Map.of("CC", 980.0, "1A", 1940.0),
                        Map.of("CC", 68, "1A", 12),
                        allQuotas),
                new Train("12779", "Goa Express", "Pune Jn (PUNE)", "New Delhi (NDLS)",
                        "04:30", "06:25", "25h 55m",
                        Map.of("SL", 640.0, "3A", 1680.0, "2A", 2420.0),
                        Map.of("SL", 84, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12780", "Goa Express", "New Delhi (NDLS)", "Pune Jn (PUNE)",
                        "15:15", "16:30", "25h 15m",
                        Map.of("SL", 640.0, "3A", 1680.0, "2A", 2420.0),
                        Map.of("SL", 82, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("12623", "Chennai Trivandrum Mail", "Chennai Central (MAS)", "Thiruvananthapuram (TVC)",
                        "19:45", "11:45", "16h 00m",
                        Map.of("SL", 480.0, "3A", 1260.0, "2A", 1820.0, "1A", 3080.0),
                        Map.of("SL", 88, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("16021", "Kaveri Express", "Chennai Central (MAS)", "Mysuru Jn (MYS)",
                        "21:15", "06:45", "09h 30m",
                        Map.of("SL", 340.0, "3A", 890.0, "2A", 1290.0),
                        Map.of("SL", 92, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("16022", "Kaveri Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "21:00", "23:45", "02h 45m",
                        Map.of("SL", 150.0, "3A", 490.0, "2A", 720.0),
                        Map.of("SL", 94, "3A", 42, "2A", 18),
                        allQuotas),
                new Train("16535", "Gol Gumbaz Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "15:45", "18:35", "02h 50m",
                        Map.of("SL", 155.0, "3A", 495.0, "2A", 740.0),
                        Map.of("SL", 88, "3A", 36, "2A", 14),
                        allQuotas),
                new Train("11005", "Chalukya Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "00:50", "19:30", "18h 40m",
                        Map.of("SL", 460.0, "3A", 1210.0, "2A", 1750.0),
                        Map.of("SL", 86, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("16505", "Gandhidham SBC Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "07:20", "03:45", "20h 25m",
                        Map.of("SL", 455.0, "3A", 1200.0, "2A", 1740.0),
                        Map.of("SL", 84, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("11014", "Coimbatore LTT Express", "Bengaluru City (SBC)", "Pune Jn (PUNE)",
                        "16:00", "10:45", "18h 45m",
                        Map.of("SL", 450.0, "3A", 1190.0, "2A", 1720.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12639", "Brindavan Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "07:40", "13:40", "06h 00m",
                        Map.of("CC", 530.0, "SL", 260.0),
                        Map.of("CC", 75, "SL", 90),
                        allQuotas),
                new Train("12640", "Brindavan Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "15:10", "21:05", "05h 55m",
                        Map.of("CC", 530.0, "SL", 260.0),
                        Map.of("CC", 74, "SL", 88),
                        allQuotas),
                new Train("12607", "Lalbagh Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "15:30", "21:35", "06h 05m",
                        Map.of("CC", 520.0, "SL", 255.0),
                        Map.of("CC", 72, "SL", 85),
                        allQuotas),
                new Train("12608", "Lalbagh Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "06:20", "12:15", "05h 55m",
                        Map.of("CC", 520.0, "SL", 255.0),
                        Map.of("CC", 70, "SL", 84),
                        allQuotas),
                new Train("22209", "Mumbai New Delhi Duronto", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "23:00", "15:55", "16h 55m",
                        Map.of("3A", 1490.0, "2A", 2190.0, "1A", 3690.0),
                        Map.of("3A", 42, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12925", "Paschim Express", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "11:30", "10:40", "23h 10m",
                        Map.of("SL", 610.0, "3A", 1190.0, "2A", 1740.0),
                        Map.of("SL", 85, "3A", 40, "2A", 18),
                        allQuotas),
                new Train("12841", "Coromandel Express", "Howrah Jn (HWH)", "Chennai Central (MAS)",
                        "15:20", "16:50", "25h 30m",
                        Map.of("SL", 670.0, "3A", 1620.0, "2A", 2360.0, "1A", 3980.0),
                        Map.of("SL", 90, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12842", "Coromandel Express", "Chennai Central (MAS)", "Howrah Jn (HWH)",
                        "07:00", "10:30", "27h 30m",
                        Map.of("SL", 670.0, "3A", 1620.0, "2A", 2360.0, "1A", 3980.0),
                        Map.of("SL", 88, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12309", "Rajendra Nagar Tejas Rajdhani", "Patna Jn (PNBE)", "New Delhi (NDLS)",
                        "19:10", "07:40", "12h 30m",
                        Map.of("3A", 1620.0, "2A", 2340.0, "1A", 3890.0),
                        Map.of("3A", 44, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12310", "New Delhi Patna Tejas Rajdhani", "New Delhi (NDLS)", "Patna Jn (PNBE)",
                        "17:10", "04:40", "11h 30m",
                        Map.of("3A", 1620.0, "2A", 2340.0, "1A", 3890.0),
                        Map.of("3A", 42, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("17013", "Pune Hyderabad Express", "Pune Jn (PUNE)", "Hyderabad Deccan (HYB)",
                        "14:20", "03:40", "13h 20m",
                        Map.of("SL", 390.0, "3A", 990.0, "2A", 1450.0),
                        Map.of("SL", 86, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("17014", "Hyderabad Pune Express", "Hyderabad Deccan (HYB)", "Pune Jn (PUNE)",
                        "22:45", "11:20", "12h 35m",
                        Map.of("SL", 390.0, "3A", 990.0, "2A", 1450.0),
                        Map.of("SL", 84, "3A", 36, "2A", 16),
                        allQuotas),
                new Train("12901", "Gujarat Mail", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "21:40", "05:50", "08h 10m",
                        Map.of("SL", 320.0, "3A", 840.0, "2A", 1210.0, "1A", 2040.0),
                        Map.of("SL", 92, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12902", "Gujarat Mail", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "22:50", "06:15", "07h 25m",
                        Map.of("SL", 320.0, "3A", 840.0, "2A", 1210.0, "1A", 2040.0),
                        Map.of("SL", 90, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12934", "Karnavati Express", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "05:00", "12:35", "07h 35m",
                        Map.of("CC", 670.0, "SL", 290.0),
                        Map.of("CC", 76, "SL", 90),
                        allQuotas),
                new Train("12933", "Karnavati Express", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "13:40", "21:20", "07h 40m",
                        Map.of("CC", 670.0, "SL", 290.0),
                        Map.of("CC", 74, "SL", 88),
                        allQuotas),
                new Train("22954", "Gujarat SF Express", "Ahmedabad Jn (ADI)", "Mumbai CSMT (CSMT)",
                        "07:10", "15:25", "08h 15m",
                        Map.of("SL", 310.0, "3A", 820.0, "2A", 1190.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("22953", "Gujarat SF Express", "Mumbai CSMT (CSMT)", "Ahmedabad Jn (ADI)",
                        "05:40", "14:15", "08h 35m",
                        Map.of("SL", 310.0, "3A", 820.0, "2A", 1190.0),
                        Map.of("SL", 86, "3A", 38, "2A", 16),
                        allQuotas)
        );

        List<Train> allTrains = new java.util.ArrayList<>(sampleTrains);
        // Add bidirectional intercity/express connections across remaining major Indian hubs
        addCorridorPair(allTrains, "12113", "12114", "Pune Nagpur Garib Rath", "Pune Jn (PUNE)", "Nagpur Jn (NGP)", "17:40", "09:10", "15h 30m", 410.0, 980.0, 1420.0, allQuotas);
        addCorridorPair(allTrains, "12289", "12290", "Mumbai Nagpur Duronto", "Mumbai CSMT (CSMT)", "Nagpur Jn (NGP)", "20:15", "07:20", "11h 05m", 390.0, 960.0, 1390.0, allQuotas);
        addCorridorPair(allTrains, "12859", "12860", "Gitanjali Express", "Mumbai CSMT (CSMT)", "Howrah Jn (HWH)", "06:00", "12:30", "30h 30m", 720.0, 1840.0, 2680.0, allQuotas);
        addCorridorPair(allTrains, "12101", "12102", "Jnaneswari Express", "Mumbai CSMT (CSMT)", "Howrah Jn (HWH)", "20:35", "03:45", "31h 10m", 710.0, 1810.0, 2640.0, allQuotas);
        addCorridorPair(allTrains, "12163", "12164", "Chennai Express", "Mumbai CSMT (CSMT)", "Chennai Central (MAS)", "18:45", "19:45", "25h 00m", 580.0, 1490.0, 2180.0, allQuotas);
        addCorridorPair(allTrains, "22159", "22160", "Mumbai Chennai SF Express", "Mumbai CSMT (CSMT)", "Chennai Central (MAS)", "12:45", "10:55", "22h 10m", 560.0, 1450.0, 2120.0, allQuotas);
        addCorridorPair(allTrains, "12701", "12702", "Hussainsagar Express", "Mumbai CSMT (CSMT)", "Hyderabad Deccan (HYB)", "21:50", "12:05", "14h 15m", 410.0, 1080.0, 1560.0, allQuotas);
        addCorridorPair(allTrains, "12955", "12956", "Jaipur Superfast Express", "Mumbai Central (MMCT)", "Jaipur Jn (JP)", "19:05", "12:15", "17h 10m", 510.0, 1340.0, 1950.0, allQuotas);
        addCorridorPair(allTrains, "12979", "12980", "Bandra Jaipur SF Express", "Mumbai Central (MMCT)", "Jaipur Jn (JP)", "17:05", "10:05", "17h 00m", 520.0, 1360.0, 1980.0, allQuotas);
        addCorridorPair(allTrains, "12921", "12922", "Flying Ranee Express", "Mumbai Central (MMCT)", "Surat (ST)", "17:55", "22:35", "04h 40m", 210.0, 560.0, 840.0, allQuotas);
        addCorridorPair(allTrains, "12935", "12936", "Bandra Surat Intercity", "Mumbai Central (MMCT)", "Surat (ST)", "06:50", "11:25", "04h 35m", 205.0, 540.0, 810.0, allQuotas);
        addCorridorPair(allTrains, "19011", "19012", "Gujarat Express", "Surat (ST)", "Ahmedabad Jn (ADI)", "10:25", "14:20", "03h 55m", 190.0, 510.0, 760.0, allQuotas);
        addCorridorPair(allTrains, "12676", "12675B", "Kovai Return Express", "Coimbatore Jn (CBE)", "Chennai Central (MAS)", "15:15", "22:50", "07h 35m", 310.0, 820.0, 1210.0, allQuotas);
        addCorridorPair(allTrains, "12677", "12678B", "Ernakulam Bengaluru SF", "Ernakulam Jn (ERS)", "Bengaluru City (SBC)", "09:10", "19:50", "10h 40m", 340.0, 890.0, 1290.0, allQuotas);
        addCorridorPair(allTrains, "12624", "12623B", "Trivandrum Chennai Mail", "Thiruvananthapuram (TVC)", "Chennai Central (MAS)", "15:00", "07:40", "16h 40m", 480.0, 1260.0, 1820.0, allQuotas);
        addCorridorPair(allTrains, "12625", "12626", "Kerala Express", "Thiruvananthapuram (TVC)", "New Delhi (NDLS)", "12:30", "13:10", "48h 40m", 980.0, 2490.0, 3590.0, allQuotas);
        addCorridorPair(allTrains, "12739", "12740", "Garib Rath Express", "Visakhapatnam (VSKP)", "Secunderabad Jn (SC)", "20:40", "07:50", "11h 10m", 390.0, 890.0, 1340.0, allQuotas);
        addCorridorPair(allTrains, "12805", "12806", "Janmabhoomi Express", "Visakhapatnam (VSKP)", "Secunderabad Jn (SC)", "06:20", "19:40", "13h 20m", 370.0, 940.0, 1380.0, allQuotas);
        addCorridorPair(allTrains, "12711", "12712", "Pinakini Express", "Vijayawada Jn (BZA)", "Chennai Central (MAS)", "06:00", "13:05", "07h 05m", 280.0, 740.0, 1120.0, allQuotas);
        addCorridorPair(allTrains, "12795", "12796", "Vijayawada Lingampalli SF", "Vijayawada Jn (BZA)", "Hyderabad Deccan (HYB)", "17:30", "22:45", "05h 15m", 240.0, 640.0, 960.0, allQuotas);
        addCorridorPair(allTrains, "12005", "12006", "Kalka Shatabdi Express", "New Delhi (NDLS)", "Chandigarh Jn (CDG)", "17:15", "20:30", "03h 15m", 260.0, 680.0, 1020.0, allQuotas);
        addCorridorPair(allTrains, "12011", "12012", "Chandigarh Shatabdi", "New Delhi (NDLS)", "Chandigarh Jn (CDG)", "07:40", "11:05", "03h 25m", 260.0, 680.0, 1020.0, allQuotas);
        addCorridorPair(allTrains, "12013", "12014B", "Amritsar New Delhi Shatabdi", "Amritsar Jn (ASR)", "New Delhi (NDLS)", "04:55", "11:05", "06h 10m", 320.0, 840.0, 1240.0, allQuotas);
        addCorridorPair(allTrains, "22435", "22436B", "Varanasi New Delhi Vande Bharat", "Varanasi Jn (BSB)", "New Delhi (NDLS)", "15:00", "23:00", "08h 00m", 440.0, 1180.0, 1740.0, allQuotas);
        addCorridorPair(allTrains, "12423", "12424B", "Guwahati New Delhi Rajdhani", "Guwahati (GHY)", "New Delhi (NDLS)", "06:45", "10:30", "27h 45m", 820.0, 2180.0, 3140.0, allQuotas);
        addCorridorPair(allTrains, "22824", "22823B", "New Delhi Bhubaneswar Rajdhani", "New Delhi (NDLS)", "Bhubaneswar (BBS)", "17:05", "17:25", "24h 20m", 780.0, 1980.0, 2890.0, allQuotas);
        addCorridorPair(allTrains, "12843", "12844", "Puri Ahmedabad Express", "Bhubaneswar (BBS)", "Ahmedabad Jn (ADI)", "18:30", "06:15", "35h 45m", 740.0, 1890.0, 2720.0, allQuotas);
        addCorridorPair(allTrains, "12967", "12968", "Jaipur Chennai SF Express", "Jaipur Jn (JP)", "Chennai Central (MAS)", "19:35", "08:15", "36h 40m", 780.0, 1990.0, 2860.0, allQuotas);
        addCorridorPair(allTrains, "12975", "12976", "Mysuru Jaipur SF Express", "Mysuru Jn (MYS)", "Jaipur Jn (JP)", "10:30", "06:45", "44h 15m", 860.0, 2180.0, 3140.0, allQuotas);
        addCorridorPair(allTrains, "12649", "12650", "Karnataka Sampark Kranti", "Bengaluru City (SBC)", "New Delhi (NDLS)", "13:50", "08:10", "42h 20m", 820.0, 1860.0, 2740.0, allQuotas);
        addCorridorPair(allTrains, "12193", "12194", "Bhopal Pune SF Express", "Bhopal Jn (BPL)", "Pune Jn (PUNE)", "19:40", "11:15", "15h 35m", 440.0, 1140.0, 1650.0, allQuotas);
        addCorridorPair(allTrains, "12103", "12104", "Pune Lucknow SF Express", "Pune Jn (PUNE)", "Lucknow Charbagh (LKO)", "16:15", "18:50", "26h 35m", 620.0, 1610.0, 2320.0, allQuotas);

        ensureAllStationPairsCovered(allTrains, allQuotas);

        if (trainRepository.count() == 0) {
            trainRepository.saveAll(allTrains);
            log.info("Seeded {} demo trains into railway_db.trains", allTrains.size());
        } else {
            java.util.Set<String> existingNumbers = trainRepository.findAll().stream()
                    .map(Train::getTrainNumber)
                    .collect(java.util.stream.Collectors.toSet());
            List<Train> toInsert = allTrains.stream()
                    .filter(t -> !existingNumbers.contains(t.getTrainNumber()))
                    .toList();
            if (!toInsert.isEmpty()) {
                trainRepository.saveAll(toInsert);
                log.info("Added {} demo trains into railway_db.trains", toInsert.size());
            }
        }
    }

    private void ensureAllStationPairsCovered(List<Train> allTrains, List<String> quotas) {
        List<RailwayInfoService.StationInfo> stations = railwayInfoService.getAllStations();
        Map<String, Integer> pairCounts = new java.util.HashMap<>();
        for (Train t : allTrains) {
            pairCounts.merge(t.getSource() + "->" + t.getDestination(), 1, Integer::sum);
        }
        int seq = 30001;
        for (RailwayInfoService.StationInfo src : stations) {
            for (RailwayInfoService.StationInfo dst : stations) {
                if (src.code().equals(dst.code())) continue;
                String key = src.displayName() + "->" + dst.displayName();
                int count = pairCounts.getOrDefault(key, 0);
                String shortRoute = src.name().split(" ")[0] + " - " + dst.name().split(" ")[0];
                if (count < 1) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Superfast Express",
                            src.displayName(), dst.displayName(), "06:30", "18:45", "12h 15m",
                            Map.of("SL", 420.0, "3A", 1090.0, "2A", 1580.0, "1A", 2680.0, "CC", 740.0),
                            Map.of("SL", 85, "3A", 40, "2A", 18, "1A", 6, "CC", 60), quotas));
                    count++;
                }
                if (count < 2) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Overnight Mail",
                            src.displayName(), dst.displayName(), "21:15", "09:40", "12h 25m",
                            Map.of("SL", 390.0, "3A", 1020.0, "2A", 1490.0, "1A", 2520.0),
                            Map.of("SL", 90, "3A", 42, "2A", 16, "1A", 6), quotas));
                    count++;
                }
                if (count < 3) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Intercity Express",
                            src.displayName(), dst.displayName(), "13:10", "23:55", "10h 45m",
                            Map.of("SL", 450.0, "3A", 1150.0, "2A", 1660.0, "CC", 790.0),
                            Map.of("SL", 82, "3A", 38, "2A", 16, "CC", 65), quotas));
                }
            }
        }
    }

    private void addCorridorPair(List<Train> list, String upNum, String downNum, String name,
                                 String stationA, String stationB, String depTime, String arrTime, String duration,
                                 double slFare, double threeAFare, double twoAFare, List<String> quotas) {
        list.add(new Train(upNum, name, stationA, stationB, depTime, arrTime, duration,
                Map.of("SL", slFare, "3A", threeAFare, "2A", twoAFare),
                Map.of("SL", 88, "3A", 40, "2A", 16), quotas));
        list.add(new Train(downNum, name, stationB, stationA, depTime, arrTime, duration,
                Map.of("SL", slFare, "3A", threeAFare, "2A", twoAFare),
                Map.of("SL", 86, "3A", 38, "2A", 16), quotas));
    }

    private void seedDemoWalletIfMissing() {
        if (walletRepository.findByUserId(defaultUserId).isEmpty()) {
            walletRepository.save(new Wallet(defaultUserId, initialBalance));
            log.info("Created demo wallet for user '{}' with initial balance INR {}", defaultUserId, initialBalance);
        }
    }

    private void seedPassengersIfEmpty() {
        if (passengerRepository.count() > 0) {
            return;
        }
        List<Passenger> samplePassengers = List.of(
                new Passenger("Rajesh Kumar", 54, "MALE", "LOWER", "protected-father@demo.local", "Father"),
                new Passenger("Sunita Devi", 50, "FEMALE", "LOWER", "protected-mother@demo.local", "Mother"),
                new Passenger("Arjun Mehta", 24, "MALE", "SIDE_LOWER", "protected-friend1@demo.local", "Friend 1"),
                new Passenger("Priya Sharma", 23, "FEMALE", "UPPER", "protected-friend2@demo.local", "Friend 2"),
                new Passenger("Vijay Kumar", 22, "MALE", "SIDE_UPPER", "protected-self@demo.local", "Self")
        );
        passengerRepository.saveAll(samplePassengers);
        log.info("Seeded {} sample passenger profiles into railway_db.passengers", samplePassengers.size());
    }
}

```

---
## src\main\java\com\railway\service\NotificationService.java
```java
package com.railway.service;

import com.railway.model.Booking;
import com.railway.model.NotificationRecord;
import com.railway.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final RestClient restClient;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${app.notifications.slack.webhook-url:}")
    private String slackWebhookUrl;

    @Value("${app.notifications.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${app.notifications.email.from:noreply@railway-demo.local}")
    private String emailFrom;

    @Value("${app.notifications.email.to:}")
    private String emailTo;

    @Value("${spring.mail.host:}")
    private String mailHost;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
        this.restClient = RestClient.create();
    }

    public void notifyBookingEvent(Booking booking, String event) {
        String summary = buildSummary(booking, event);
        sendSlackNotification(booking.getId(), event, summary);
        sendEmailNotification(booking.getId(), event, summary);
    }

    public List<NotificationRecord> getNotificationsByBookingId(String bookingId) {
        return notificationRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }

    private void sendSlackNotification(String bookingId, String event, String summary) {
        if (!StringUtils.hasText(slackWebhookUrl)) {
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "SKIPPED",
                    "Slack webhook not configured (set SLACK_WEBHOOK_URL to enable)"));
            return;
        }
        try {
            restClient.post()
                    .uri(slackWebhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", summary))
                    .retrieve()
                    .toBodilessEntity();
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "SENT", "Slack notification delivered"));
        } catch (Exception ex) {
            log.warn("Slack notification failed for booking {}: {}", bookingId, ex.getMessage());
            notificationRepository.save(new NotificationRecord(
                    bookingId, "SLACK", event, "FAILED", "Slack delivery failed: " + ex.getMessage()));
        }
    }

    private void sendEmailNotification(String bookingId, String event, String summary) {
        if (!emailEnabled || mailSender == null || !StringUtils.hasText(mailHost) || !StringUtils.hasText(emailTo)) {
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "SKIPPED",
                    "Email notification not configured (set EMAIL_NOTIFICATIONS_ENABLED=true and SMTP env vars)"));
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(emailFrom);
            msg.setTo(emailTo);
            msg.setSubject("[DEMO RAILWAY] " + event + " - " + bookingId);
            msg.setText(summary);
            mailSender.send(msg);
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "SENT", "Email notification delivered"));
        } catch (Exception ex) {
            log.warn("Email notification failed for booking {}: {}", bookingId, ex.getMessage());
            notificationRepository.save(new NotificationRecord(
                    bookingId, "EMAIL", event, "FAILED", "Email delivery failed: " + ex.getMessage()));
        }
    }

    private String buildSummary(Booking booking, String event) {
        return String.format(
                "[DEMO RESERVATION] Event: %s | Ref: %s | Train: %s %s | Route: %s -> %s | Date: %s | Class: %s | Passengers: %d | Fare: INR %.2f | Status: %s",
                event,
                booking.getBookingReference(),
                booking.getTrainNumber() != null ? booking.getTrainNumber() : "-",
                booking.getTrainName() != null ? booking.getTrainName() : "-",
                booking.getSource(),
                booking.getDestination(),
                booking.getJourneyDate(),
                booking.getTravelClass(),
                booking.getPassengers().size(),
                booking.getTotalFare(),
                booking.getStatus());
    }
}

```

---
## src\main\java\com\railway\service\PassengerService.java
```java
package com.railway.service;

import com.railway.exception.BusinessException;
import com.railway.exception.ResourceNotFoundException;
import com.railway.model.Passenger;
import com.railway.repository.PassengerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class PassengerService {

    private static final Logger log = LoggerFactory.getLogger(PassengerService.class);

    private final PassengerRepository passengerRepository;

    public PassengerService(PassengerRepository passengerRepository) {
        this.passengerRepository = passengerRepository;
    }

    public List<Passenger> getAllPassengers(String search) {
        if (StringUtils.hasText(search)) {
            return passengerRepository.findByFullNameContainingIgnoreCase(search.trim());
        }
        return passengerRepository.findAll();
    }

    public Passenger getPassengerById(String id) {
        return passengerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found with id: " + id));
    }

    public Passenger createPassenger(Passenger passenger) {
        String normalizedName = passenger.getFullName().trim();
        Optional<Passenger> existing = passengerRepository
                .findFirstByFullNameIgnoreCaseAndAge(normalizedName, passenger.getAge());
        if (existing.isPresent()) {
            throw new BusinessException("A passenger profile with the same name and age already exists.");
        }
        passenger.setId(null);
        passenger.setFullName(normalizedName);
        if (passenger.getCreatedDate() == null) {
            passenger.setCreatedDate(Instant.now());
        }
        Passenger saved = passengerRepository.save(passenger);
        log.info("Created passenger profile id={} relationship={}", saved.getId(), saved.getRelationship());
        return saved;
    }

    public Passenger saveOrReuseProfile(Passenger passenger) {
        String normalizedName = passenger.getFullName().trim();
        Optional<Passenger> existing = passengerRepository
                .findFirstByFullNameIgnoreCaseAndAge(normalizedName, passenger.getAge());
        if (existing.isPresent()) {
            return existing.get();
        }
        passenger.setId(null);
        passenger.setFullName(normalizedName);
        passenger.setCreatedDate(Instant.now());
        Passenger saved = passengerRepository.save(passenger);
        log.info("Saved new passenger profile id={} relationship={}", saved.getId(), saved.getRelationship());
        return saved;
    }

    public Passenger updatePassenger(String id, Passenger updated) {
        Passenger existing = getPassengerById(id);
        existing.setFullName(updated.getFullName().trim());
        existing.setAge(updated.getAge());
        existing.setGender(updated.getGender());
        existing.setBerthPreference(updated.getBerthPreference());
        existing.setContactInfo(updated.getContactInfo());
        existing.setRelationship(updated.getRelationship());
        Passenger saved = passengerRepository.save(existing);
        log.info("Updated passenger profile id={}", saved.getId());
        return saved;
    }

    public void deletePassenger(String id) {
        Passenger existing = getPassengerById(id);
        passengerRepository.delete(existing);
        log.info("Deleted passenger profile id={}", id);
    }
}

```

---
## src\main\java\com\railway\service\PdfTicketService.java
```java
package com.railway.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.railway.model.Booking;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class PdfTicketService {

    public byte[] generateTicketPdf(Booking booking) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font warningFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Color.WHITE);
            PdfPTable banner = new PdfPTable(1);
            banner.setWidthPercentage(100);
            PdfPCell bannerCell = new PdfPCell(new Phrase("DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.", warningFont));
            bannerCell.setBackgroundColor(new Color(192, 57, 43));
            bannerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            bannerCell.setPadding(10);
            banner.addCell(bannerCell);
            document.add(banner);

            document.add(new Paragraph(" "));

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(15, 44, 89));
            Paragraph title = new Paragraph("RailConnect Demo E-Ticket", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
            Paragraph sub = new Paragraph("Automated Demo Railway Reservation System", subFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            document.add(sub);
            document.add(new Paragraph(" "));

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font boldCellFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            PdfPTable detailsTable = new PdfPTable(2);
            detailsTable.setWidthPercentage(100);
            detailsTable.setWidths(new float[]{1.2f, 2.5f});

            addDetailRow(detailsTable, "Booking Reference", booking.getBookingReference(), boldCellFont, boldCellFont);
            addDetailRow(detailsTable, "Booking Status", String.valueOf(booking.getStatus()), boldCellFont, boldCellFont);
            addDetailRow(detailsTable, "Train Number & Name",
                    (booking.getTrainNumber() != null ? booking.getTrainNumber() : "-") + " - "
                            + (booking.getTrainName() != null ? booking.getTrainName() : "-"),
                    boldCellFont, cellFont);
            addDetailRow(detailsTable, "Route", booking.getSource() + " -> " + booking.getDestination(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Journey Date", booking.getJourneyDate(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Class & Quota", booking.getTravelClass() + " / " + booking.getQuota(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Total Fare Paid (Demo)", String.format("INR %.2f", booking.getTotalFare()), boldCellFont, boldCellFont);
            document.add(detailsTable);

            document.add(new Paragraph(" "));
            Paragraph paxHeading = new Paragraph("Passenger Details", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(15, 44, 89)));
            document.add(paxHeading);
            document.add(new Paragraph(" "));

            PdfPTable paxTable = new PdfPTable(5);
            paxTable.setWidthPercentage(100);
            paxTable.setWidths(new float[]{0.6f, 2.2f, 0.8f, 1.0f, 1.4f});

            String[] headers = {"#", "Passenger Name", "Age", "Gender", "Berth / Seat"};
            for (String h : headers) {
                PdfPCell hc = new PdfPCell(new Phrase(h, headerFont));
                hc.setBackgroundColor(new Color(15, 44, 89));
                hc.setPadding(7);
                paxTable.addCell(hc);
            }

            int idx = 1;
            for (Booking.BookingPassenger p : booking.getPassengers()) {
                paxTable.addCell(createCell(String.valueOf(idx++), cellFont));
                paxTable.addCell(createCell(p.getFullName(), boldCellFont));
                paxTable.addCell(createCell(String.valueOf(p.getAge()), cellFont));
                paxTable.addCell(createCell(p.getGender(), cellFont));
                String seatInfo = p.getAssignedCoachSeat() != null
                        ? p.getAssignedCoachSeat() + " (" + p.getBerthPreference() + ")"
                        : p.getBerthPreference();
                paxTable.addCell(createCell(seatInfo, cellFont));
            }
            document.add(paxTable);

            document.add(new Paragraph(" "));
            Paragraph footer = new Paragraph(
                    "Note: This is an automated demo reservation ticket generated for academic/DevOps demonstration. "
                            + "DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.",
                    subFont);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF ticket: " + ex.getMessage(), ex);
        }
    }

    private void addDetailRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell lCell = createCell(label, labelFont);
        lCell.setBackgroundColor(new Color(241, 245, 249));
        table.addCell(lCell);
        table.addCell(createCell(value != null ? value : "-", valueFont));
    }

    private PdfPCell createCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7);
        return cell;
    }
}

```

---
## src\main\java\com\railway\service\RailwayInfoService.java
```java
package com.railway.service;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class RailwayInfoService {

    private static final Logger log = LoggerFactory.getLogger(RailwayInfoService.class);

    public record StationInfo(String name, String code, String displayName, String source) {}

    public record TrainLookupResult(Train train, String dataSource, List<String> availableClasses) {}

    public record TrainSearchOutcome(List<TrainLookupResult> results, boolean liveApiUsed, String notice) {}

    private static final Map<String, StationInfo> STATION_DIRECTORY = Map.ofEntries(
            Map.entry("NDLS", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("NEW DELHI", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("DELHI", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("MMCT", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI CENTRAL", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("BCT", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("CSMT", new StationInfo("Chhatrapati Shivaji Maharaj Terminus", "CSMT", "Mumbai CSMT (CSMT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI CSMT", new StationInfo("Chhatrapati Shivaji Maharaj Terminus", "CSMT", "Mumbai CSMT (CSMT)", "VERIFIED_DIRECTORY")),
            Map.entry("MAS", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("CHENNAI CENTRAL", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("CHENNAI", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("SBC", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BENGALURU CITY", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BENGALURU", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BANGALORE", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("MYS", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("MYSURU", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("MYSORE", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("HWH", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("HOWRAH", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("KOLKATA", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("HYB", new StationInfo("Hyderabad Deccan", "HYB", "Hyderabad Deccan (HYB)", "VERIFIED_DIRECTORY")),
            Map.entry("HYDERABAD", new StationInfo("Hyderabad Deccan", "HYB", "Hyderabad Deccan (HYB)", "VERIFIED_DIRECTORY")),
            Map.entry("SC", new StationInfo("Secunderabad Jn", "SC", "Secunderabad Jn (SC)", "VERIFIED_DIRECTORY")),
            Map.entry("SECUNDERABAD", new StationInfo("Secunderabad Jn", "SC", "Secunderabad Jn (SC)", "VERIFIED_DIRECTORY")),
            Map.entry("PUNE", new StationInfo("Pune Jn", "PUNE", "Pune Jn (PUNE)", "VERIFIED_DIRECTORY")),
            Map.entry("ADI", new StationInfo("Ahmedabad Jn", "ADI", "Ahmedabad Jn (ADI)", "VERIFIED_DIRECTORY")),
            Map.entry("AHMEDABAD", new StationInfo("Ahmedabad Jn", "ADI", "Ahmedabad Jn (ADI)", "VERIFIED_DIRECTORY")),
            Map.entry("JP", new StationInfo("Jaipur Jn", "JP", "Jaipur Jn (JP)", "VERIFIED_DIRECTORY")),
            Map.entry("JAIPUR", new StationInfo("Jaipur Jn", "JP", "Jaipur Jn (JP)", "VERIFIED_DIRECTORY")),
            Map.entry("LKO", new StationInfo("Lucknow Charbagh", "LKO", "Lucknow Charbagh (LKO)", "VERIFIED_DIRECTORY")),
            Map.entry("LUCKNOW", new StationInfo("Lucknow Charbagh", "LKO", "Lucknow Charbagh (LKO)", "VERIFIED_DIRECTORY")),
            Map.entry("PNBE", new StationInfo("Patna Jn", "PNBE", "Patna Jn (PNBE)", "VERIFIED_DIRECTORY")),
            Map.entry("PATNA", new StationInfo("Patna Jn", "PNBE", "Patna Jn (PNBE)", "VERIFIED_DIRECTORY")),
            Map.entry("BPL", new StationInfo("Bhopal Jn", "BPL", "Bhopal Jn (BPL)", "VERIFIED_DIRECTORY")),
            Map.entry("BHOPAL", new StationInfo("Bhopal Jn", "BPL", "Bhopal Jn (BPL)", "VERIFIED_DIRECTORY")),
            Map.entry("BBS", new StationInfo("Bhubaneswar", "BBS", "Bhubaneswar (BBS)", "VERIFIED_DIRECTORY")),
            Map.entry("BHUBANESWAR", new StationInfo("Bhubaneswar", "BBS", "Bhubaneswar (BBS)", "VERIFIED_DIRECTORY")),
            Map.entry("NGP", new StationInfo("Nagpur Jn", "NGP", "Nagpur Jn (NGP)", "VERIFIED_DIRECTORY")),
            Map.entry("NAGPUR", new StationInfo("Nagpur Jn", "NGP", "Nagpur Jn (NGP)", "VERIFIED_DIRECTORY")),
            Map.entry("CBE", new StationInfo("Coimbatore Jn", "CBE", "Coimbatore Jn (CBE)", "VERIFIED_DIRECTORY")),
            Map.entry("COIMBATORE", new StationInfo("Coimbatore Jn", "CBE", "Coimbatore Jn (CBE)", "VERIFIED_DIRECTORY")),
            Map.entry("ERS", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("ERNAKULAM", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("KOCHI", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("TVC", new StationInfo("Thiruvananthapuram Central", "TVC", "Thiruvananthapuram (TVC)", "VERIFIED_DIRECTORY")),
            Map.entry("TRIVANDRUM", new StationInfo("Thiruvananthapuram Central", "TVC", "Thiruvananthapuram (TVC)", "VERIFIED_DIRECTORY")),
            Map.entry("VSKP", new StationInfo("Visakhapatnam Jn", "VSKP", "Visakhapatnam (VSKP)", "VERIFIED_DIRECTORY")),
            Map.entry("VISAKHAPATNAM", new StationInfo("Visakhapatnam Jn", "VSKP", "Visakhapatnam (VSKP)", "VERIFIED_DIRECTORY")),
            Map.entry("BZA", new StationInfo("Vijayawada Jn", "BZA", "Vijayawada Jn (BZA)", "VERIFIED_DIRECTORY")),
            Map.entry("VIJAYAWADA", new StationInfo("Vijayawada Jn", "BZA", "Vijayawada Jn (BZA)", "VERIFIED_DIRECTORY")),
            Map.entry("CDG", new StationInfo("Chandigarh Jn", "CDG", "Chandigarh Jn (CDG)", "VERIFIED_DIRECTORY")),
            Map.entry("CHANDIGARH", new StationInfo("Chandigarh Jn", "CDG", "Chandigarh Jn (CDG)", "VERIFIED_DIRECTORY")),
            Map.entry("ASR", new StationInfo("Amritsar Jn", "ASR", "Amritsar Jn (ASR)", "VERIFIED_DIRECTORY")),
            Map.entry("AMRITSAR", new StationInfo("Amritsar Jn", "ASR", "Amritsar Jn (ASR)", "VERIFIED_DIRECTORY")),
            Map.entry("BSB", new StationInfo("Varanasi Jn", "BSB", "Varanasi Jn (BSB)", "VERIFIED_DIRECTORY")),
            Map.entry("VARANASI", new StationInfo("Varanasi Jn", "BSB", "Varanasi Jn (BSB)", "VERIFIED_DIRECTORY")),
            Map.entry("GHY", new StationInfo("Guwahati", "GHY", "Guwahati (GHY)", "VERIFIED_DIRECTORY")),
            Map.entry("GUWAHATI", new StationInfo("Guwahati", "GHY", "Guwahati (GHY)", "VERIFIED_DIRECTORY")),
            Map.entry("ST", new StationInfo("Surat", "ST", "Surat (ST)", "VERIFIED_DIRECTORY")),
            Map.entry("SURAT", new StationInfo("Surat", "ST", "Surat (ST)", "VERIFIED_DIRECTORY"))
    );

    private final TrainService trainService;
    private final com.railway.repository.TrainRepository trainRepository;
    private final RestClient restClient;

    @Value("${app.railway-api.base-url:}")
    private String apiBaseUrl;

    @Value("${app.railway-api.api-key:}")
    private String apiKey;

    @Value("${app.railway-api.api-host:}")
    private String apiHost;

    public RailwayInfoService(TrainService trainService,
                              com.railway.repository.TrainRepository trainRepository) {
        this.trainService = trainService;
        this.trainRepository = trainRepository;
        this.restClient = RestClient.create();
    }

    public boolean isLiveApiConfigured() {
        return StringUtils.hasText(apiBaseUrl) && StringUtils.hasText(apiKey);
    }

    public List<StationInfo> getAllStations() {
        return STATION_DIRECTORY.values().stream()
                .distinct()
                .sorted(Comparator.comparing(StationInfo::name))
                .toList();
    }

    /**
     * Resolves a station name or code strictly. Returns empty if not found â€” never silently replaces an invalid station.
     */
    public Optional<StationInfo> resolveStation(String input) {
        if (!StringUtils.hasText(input)) {
            return Optional.empty();
        }
        String normalized = input.trim().toUpperCase();

        // Check if user passed "Name (CODE)" format
        int openParen = normalized.lastIndexOf('(');
        int closeParen = normalized.lastIndexOf(')');
        if (openParen >= 0 && closeParen > openParen) {
            String codeInside = normalized.substring(openParen + 1, closeParen).trim();
            if (STATION_DIRECTORY.containsKey(codeInside)) {
                return Optional.of(STATION_DIRECTORY.get(codeInside));
            }
        }

        if (STATION_DIRECTORY.containsKey(normalized)) {
            return Optional.of(STATION_DIRECTORY.get(normalized));
        }

        // Partial match on station name only if unique and unambiguous
        List<StationInfo> matches = STATION_DIRECTORY.values().stream()
                .distinct()
                .filter(s -> s.name().toUpperCase().contains(normalized) || s.code().equals(normalized))
                .toList();
        if (matches.size() == 1) {
            return Optional.of(matches.get(0));
        }

        // If live API is configured, attempt authorized station lookup
        if (isLiveApiConfigured()) {
            try {
                var spec = restClient.get()
                        .uri(apiBaseUrl + "/stations?query=" + normalized)
                        .header("X-API-Key", apiKey);
                if (StringUtils.hasText(apiHost)) {
                    spec = spec.header("X-API-Host", apiHost);
                }
                Map<?, ?> body = spec.retrieve().body(Map.class);
                if (body != null && body.get("code") != null && body.get("name") != null) {
                    String code = String.valueOf(body.get("code"));
                    String name = String.valueOf(body.get("name"));
                    return Optional.of(new StationInfo(name, code, name + " (" + code + ")", "LIVE_API"));
                }
            } catch (Exception ex) {
                log.warn("Authorized railway station API lookup failed: {}", ex.getMessage());
            }
        }

        return Optional.empty();
    }

    public TrainSearchOutcome fetchTrains(StationInfo boarding, StationInfo destination, String journeyDate,
                                          String travelClass, String quota, int passengerCount) {
        if (isLiveApiConfigured()) {
            try {
                // Supports RapidAPI / authorized trainBetweenStations endpoints
                String dateForApi = journeyDate;
                if (journeyDate != null && journeyDate.matches("\\d{2}-\\d{2}-\\d{4}")) {
                    String[] p = journeyDate.split("-");
                    dateForApi = p[2] + "-" + p[1] + "-" + p[0];
                }
                String url = apiBaseUrl + "/trainBetweenStations?fromStationCode=" + boarding.code()
                        + "&toStationCode=" + destination.code() + "&dateOfJourney=" + dateForApi;

                var spec = restClient.get()
                        .uri(url)
                        .header("X-RapidAPI-Key", apiKey)
                        .header("X-API-Key", apiKey);
                if (StringUtils.hasText(apiHost)) {
                    spec = spec.header("X-RapidAPI-Host", apiHost).header("X-API-Host", apiHost);
                }

                Map<?, ?> body = spec.retrieve().body(Map.class);
                List<TrainLookupResult> liveResults = parseLiveApiTrains(body, boarding, destination);
                if (!liveResults.isEmpty()) {
                    return new TrainSearchOutcome(liveResults, true, "Live train schedule retrieved from Authorized Railway API.");
                }
            } catch (Exception ex) {
                log.warn("Authorized railway train API unavailable ({}); falling back to explicitly labelled MongoDB sample data.", ex.getMessage());
            }
        }

        String srcCode = boarding.code().toLowerCase();
        String destCode = destination.code().toLowerCase();
        String targetCls = travelClass.trim().toUpperCase();

        // Match exact station code or same-city Mumbai/Hyderabad terminal equivalents
        List<Train> routeTrains = trainRepository.findAll().stream()
                .filter(t -> matchesStationOrCity(t.getSource(), srcCode)
                        && matchesStationOrCity(t.getDestination(), destCode))
                .sorted(Comparator
                        .comparing((Train t) -> t.getFareByClass() != null && t.getFareByClass().containsKey(targetCls) ? 0 : 1)
                        .thenComparingDouble(t -> t.getFareByClass() != null
                                ? t.getFareByClass().getOrDefault(targetCls, Double.MAX_VALUE)
                                : Double.MAX_VALUE))
                .toList();

        String sourceLabel = isLiveApiConfigured()
                ? "SAMPLE_DATA (Live API unavailable â€” MongoDB Demo Inventory)"
                : "SAMPLE_DATA (Live API not configured â€” MongoDB Demo Inventory)";

        List<TrainLookupResult> results = routeTrains.stream()
                .map(t -> new TrainLookupResult(
                        t,
                        sourceLabel,
                        t.getFareByClass() != null ? List.copyOf(t.getFareByClass().keySet()) : List.of()))
                .toList();

        String notice = isLiveApiConfigured()
                ? "Authorized Railway API unavailable. Showing explicitly labelled sample data from MongoDB."
                : "Authorized Railway API not configured (set RAILWAY_API_BASE_URL and RAILWAY_API_KEY). Showing explicitly labelled sample data from MongoDB.";

        return new TrainSearchOutcome(results, false, notice);
    }

    @SuppressWarnings("unchecked")
    private List<TrainLookupResult> parseLiveApiTrains(Map<?, ?> body, StationInfo boarding, StationInfo destination) {
        List<TrainLookupResult> list = new ArrayList<>();
        if (body == null || !(body.get("data") instanceof List<?> rawList)) {
            return list;
        }
        for (Object item : rawList) {
            if (!(item instanceof Map<?, ?> row)) continue;
            String num = stringVal(row, "train_number", "trainNumber");
            String name = stringVal(row, "train_name", "trainName");
            if (!StringUtils.hasText(num) || !StringUtils.hasText(name)) continue;

            String dep = stringVal(row, "from_std", "departureTime");
            String arr = stringVal(row, "to_sta", "arrivalTime");
            String dur = stringVal(row, "duration", "travelTime");

            List<String> classes = new ArrayList<>();
            if (row.get("class_type") instanceof List<?> clsList) {
                for (Object c : clsList) {
                    classes.add(String.valueOf(c).toUpperCase());
                }
            }
            if (classes.isEmpty()) {
                classes = List.of("SL", "3A", "2A", "CC");
            }

            Map<String, Double> fares = new LinkedHashMap<>();
            Map<String, Integer> seats = new LinkedHashMap<>();
            for (String c : classes) {
                fares.put(c, switch (c) {
                    case "1A" -> 2200.0;
                    case "2A" -> 1450.0;
                    case "3A" -> 980.0;
                    case "CC" -> 650.0;
                    default -> 380.0;
                });
                seats.put(c, 25);
            }

            Train train = trainRepository.findByTrainNumber(num).orElseGet(() ->
                    trainRepository.save(new Train(
                            num, name, boarding.displayName(), destination.displayName(),
                            StringUtils.hasText(dep) ? dep : "06:00",
                            StringUtils.hasText(arr) ? arr : "12:00",
                            StringUtils.hasText(dur) ? dur : "06h 00m",
                            fares, seats, List.of("GENERAL", "TATKAL", "LADIES", "SENIOR_CITIZEN")
                    ))
            );
            list.add(new TrainLookupResult(train, "LIVE_API (Authorized Railway API)", classes));
        }
        return list;
    }

    private boolean matchesStationOrCity(String stationField, String codeLower) {
        if (stationField == null) return false;
        String lower = stationField.toLowerCase();
        if (lower.contains(codeLower)) return true;
        if ("mmct".equals(codeLower) || "csmt".equals(codeLower)) {
            return lower.contains("mumbai") || lower.contains("mmct") || lower.contains("csmt");
        }
        if ("hyb".equals(codeLower) || "sc".equals(codeLower)) {
            return lower.contains("hyb") || lower.contains("sc") || lower.contains("hyderabad") || lower.contains("secunderabad");
        }
        return false;
    }

    private String stringVal(Map<?, ?> map, String primaryKey, String fallbackKey) {
        Object val = map.get(primaryKey);
        if (val == null) val = map.get(fallbackKey);
        return val != null ? String.valueOf(val) : "";
    }
}

```

---
## src\main\java\com\railway\service\TerminalBookingSessionService.java
```java
package com.railway.service;

import com.railway.dto.BookingRequest;
import com.railway.exception.ResourceNotFoundException;
import com.railway.model.Booking;
import com.railway.model.Passenger;
import com.railway.model.Train;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TerminalBookingSessionService {

    private static final Logger log = LoggerFactory.getLogger(TerminalBookingSessionService.class);

    public static class TerminalBookingSession {
        private String sessionId;
        private BookingRequest bookingRequest;
        private String bookingId;
        private String status; // READY, STARTED
        private String selectedTrainNumber;
        private String selectedTrainName;
        private String departureTime;
        private String arrivalTime;
        private String duration;
        private String dataSource;

        public TerminalBookingSession() {}

        public TerminalBookingSession(String sessionId, BookingRequest bookingRequest) {
            this.sessionId = sessionId;
            this.bookingRequest = bookingRequest;
            this.status = "READY";
        }

        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public BookingRequest getBookingRequest() { return bookingRequest; }
        public void setBookingRequest(BookingRequest bookingRequest) { this.bookingRequest = bookingRequest; }
        public String getBookingId() { return bookingId; }
        public void setBookingId(String bookingId) { this.bookingId = bookingId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getSelectedTrainNumber() { return selectedTrainNumber; }
        public void setSelectedTrainNumber(String selectedTrainNumber) { this.selectedTrainNumber = selectedTrainNumber; }
        public String getSelectedTrainName() { return selectedTrainName; }
        public void setSelectedTrainName(String selectedTrainName) { this.selectedTrainName = selectedTrainName; }
        public String getDepartureTime() { return departureTime; }
        public void setDepartureTime(String departureTime) { this.departureTime = departureTime; }
        public String getArrivalTime() { return arrivalTime; }
        public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }
        public String getDuration() { return duration; }
        public void setDuration(String duration) { this.duration = duration; }
        public String getDataSource() { return dataSource; }
        public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    }

    private static final List<String> TRAVEL_CLASSES = List.of("SL", "3A", "2A", "1A", "CC");
    private static final List<String> QUOTAS = List.of("GENERAL", "TATKAL", "LADIES", "SENIOR_CITIZEN");
    private static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final PassengerService passengerService;
    private final TrainService trainService;
    private final BookingEngineService bookingEngineService;
    private final RailwayInfoService railwayInfoService;
    private final Map<String, TerminalBookingSession> sessions = new ConcurrentHashMap<>();
    private volatile String latestSessionId;

    @Value("${app.terminal.enabled:true}")
    private boolean terminalEnabled;

    @Value("${server.port:8082}")
    private int serverPort;

    public TerminalBookingSessionService(PassengerService passengerService,
                                         TrainService trainService,
                                         BookingEngineService bookingEngineService,
                                         RailwayInfoService railwayInfoService) {
        this.passengerService = passengerService;
        this.trainService = trainService;
        this.bookingEngineService = bookingEngineService;
        this.railwayInfoService = railwayInfoService;
    }

    public TerminalBookingSession createSession(BookingRequest request) {
        String sessionId = "TERM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        if (request.getIdempotencyKey() == null || request.getIdempotencyKey().isBlank()) {
            request.setIdempotencyKey(sessionId);
        }
        if (request.getUserId() == null || request.getUserId().isBlank()) {
            request.setUserId("demo-user");
        }
        TerminalBookingSession session = new TerminalBookingSession(sessionId, request);
        sessions.put(sessionId, session);
        this.latestSessionId = sessionId;
        return session;
    }

    public Optional<TerminalBookingSession> getLatestSession() {
        return latestSessionId != null ? Optional.ofNullable(sessions.get(latestSessionId)) : Optional.empty();
    }

    public TerminalBookingSession getSession(String sessionId) {
        TerminalBookingSession session = sessions.get(sessionId);
        if (session == null) {
            throw new ResourceNotFoundException("Terminal booking session not found: " + sessionId);
        }
        return session;
    }

    public synchronized Booking startSessionBooking(String sessionId) {
        TerminalBookingSession session = getSession(sessionId);
        if (session.getBookingId() != null) {
            return bookingEngineService.getBookingById(session.getBookingId());
        }
        Booking booking = bookingEngineService.initiateBooking(session.getBookingRequest());
        session.setBookingId(booking.getId());
        session.setStatus("STARTED");
        return booking;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (!terminalEnabled) {
            return;
        }
        Thread wizardThread = new Thread(this::runTerminalMenuLoop, "terminal-booking-wizard");
        wizardThread.setDaemon(true);
        wizardThread.start();
    }

    private void runTerminalMenuLoop() {
        try {
            Thread.sleep(500);
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            while (!Thread.currentThread().isInterrupted()) {
                System.out.println("\n============================================================");
                System.out.println("  AUTOMATED RAILWAY RESERVATION SYSTEM");
                System.out.println("============================================================");
                System.out.println("  1. Search Trains and Book Ticket");
                System.out.println("  2. Manage Passengers");
                System.out.println("  3. View Booking History");
                System.out.println("  4. Exit");
                System.out.print("Select option (1-4): ");
                String choice = reader.readLine();
                if (choice == null) {
                    break;
                }
                switch (choice.trim()) {
                    case "1" -> handleSearchAndBook(reader);
                    case "2" -> handleManagePassengers(reader);
                    case "3" -> handleViewBookingHistory();
                    case "4" -> {
                        System.out.println("Exiting terminal menu. Web server remains available until stopped with Ctrl+C.");
                        return;
                    }
                    default -> System.out.println("Invalid option. Please enter 1, 2, 3, or 4.");
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.debug("Terminal menu stopped: {}", e.getMessage());
        }
    }

    private void handleSearchAndBook(BufferedReader reader) throws Exception {
        // STEP 1: Boarding, Destination & Date
        List<RailwayInfoService.StationInfo> allStations = railwayInfoService.getAllStations();
        RailwayInfoService.StationInfo boarding;
        RailwayInfoService.StationInfo destination;
        while (true) {
            System.out.println("\n[Step 1/5] Journey Route & Date â€” Available Stations:");
            for (int i = 0; i < allStations.size(); i++) {
                System.out.printf("  %2d. %-30s", i + 1, allStations.get(i).displayName());
                if ((i + 1) % 2 == 0 || i == allStations.size() - 1) {
                    System.out.println();
                }
            }
            boarding = promptVerifiedStation(reader, "  Enter Boarding station (number 1-" + allStations.size() + " or full name): ", allStations);
            if (boarding == null) return;
            destination = promptVerifiedStation(reader, "  Enter Destination station (number 1-" + allStations.size() + " or full name): ", allStations);
            if (destination == null) return;
            if (boarding.code().equalsIgnoreCase(destination.code())) {
                System.out.println("  Error: Boarding and destination stations cannot be the same.");
                continue;
            }
            System.out.println("  Verified Route: " + boarding.displayName() + " -> " + destination.displayName());
            break;
        }

        String defaultDateDdMm = LocalDate.now().plusDays(1).format(DateTimeFormatter.ofPattern("dd-MM"));
        String journeyDate = promptDateDdMmAutoYear(reader, defaultDateDdMm);
        if (journeyDate == null) return;

        // STEP 2: Class & Passenger Count (Quota defaults to GENERAL, or optional e.g. '2,TATKAL')
        System.out.println("\n[Step 2/5] Class & Passengers (1=SL, 2=3A, 3=2A, 4=1A, 5=CC)");
        String travelClass = promptNumberedChoice(reader, "  Travel class (1-5) [2=3A]: ", TRAVEL_CLASSES, 1);
        if (travelClass == null) return;

        String quota = "GENERAL";
        System.out.print("  Number of passengers (1-6, or e.g. '2,TATKAL') [1]: ");
        String countInput = reader.readLine();
        if (countInput == null) return;
        int paxCount = 1;
        if (!countInput.isBlank()) {
            String[] parts = countInput.trim().split(",");
            try {
                paxCount = Math.max(1, Math.min(6, Integer.parseInt(parts[0].trim())));
            } catch (NumberFormatException ignored) {}
            if (parts.length > 1 && QUOTAS.contains(parts[1].trim().toUpperCase())) {
                quota = parts[1].trim().toUpperCase();
            }
        }

        // STEP 3: Fetch & Select Train
        RailwayInfoService.TrainSearchOutcome outcome = railwayInfoService.fetchTrains(
                boarding, destination, journeyDate, travelClass, quota, paxCount);

        System.out.println("\n[Step 3/5] TRAIN SEARCH RESULTS (" + outcome.results().size() + " found)");
        if (outcome.notice() != null && !outcome.notice().isBlank()) {
            System.out.println("  Notice: " + outcome.notice());
        }
        if (outcome.results().isEmpty()) {
            System.out.println("  No suitable trains found between " + boarding.displayName() + " and " + destination.displayName() + " for class " + travelClass + ".");
            return;
        }

        RailwayInfoService.TrainLookupResult chosenResult = selectTrainWithPagination(reader, outcome.results(), travelClass, quota, paxCount);
        if (chosenResult == null) return;
        Train selectedTrain = chosenResult.train();
        if (selectedTrain.getFareByClass() != null && !selectedTrain.getFareByClass().containsKey(travelClass)
                && !chosenResult.availableClasses().isEmpty()) {
            travelClass = chosenResult.availableClasses().get(0);
            System.out.println("  Note: Selected train operates in " + travelClass + "; travel class adjusted to " + travelClass + ".");
        }

        // STEP 4: Select Passengers from MongoDB (or add new)
        System.out.println("\n[Step 4/5] Select Passengers");
        List<BookingRequest.PassengerInput> selectedPassengers = selectPassengersFromMongoOrTerminal(reader, paxCount);
        if (selectedPassengers == null) return;

        // STEP 5: Backend Verification & Final Confirmation
        System.out.println("\n[Step 5/5] Verifying & Confirming Booking...");
        if (railwayInfoService.resolveStation(boarding.code()).isEmpty()) {
            System.out.println("Verification failed: Boarding station invalid.");
            return;
        }
        pause(350);
        System.out.println("[1/6] Boarding station verified (" + boarding.displayName() + ")");

        if (railwayInfoService.resolveStation(destination.code()).isEmpty()) {
            System.out.println("Verification failed: Destination station invalid.");
            return;
        }
        pause(350);
        System.out.println("[2/6] Destination station verified (" + destination.displayName() + ")");

        LocalDate.parse(journeyDate, DD_MM_YYYY);
        pause(350);
        System.out.println("[3/6] Journey date verified (" + journeyDate + ")");

        int availableSeats = selectedTrain.getSeatsByClass().getOrDefault(travelClass, 0);
        pause(350);
        System.out.println("[4/6] Train selection verified (" + selectedTrain.getTrainNumber() + " - " + selectedTrain.getTrainName() + ", Demo seats: " + availableSeats + ")");

        if (selectedPassengers.size() != paxCount) {
            System.out.println("Verification failed: Passenger count mismatch.");
            return;
        }
        pause(350);
        System.out.println("[5/6] Passenger profiles retrieved (" + selectedPassengers.size() + " passenger(s))");

        BookingRequest request = new BookingRequest();
        request.setUserId("demo-user");
        request.setSource(selectedTrain.getSource());
        request.setDestination(selectedTrain.getDestination());
        request.setJourneyDate(journeyDate);
        request.setTravelClass(travelClass);
        request.setQuota(quota);
        request.setPreferredTrainId(selectedTrain.getId());
        request.setPassengers(selectedPassengers);

        TerminalBookingSession session = createSession(request);
        session.setSelectedTrainNumber(selectedTrain.getTrainNumber());
        session.setSelectedTrainName(selectedTrain.getTrainName());
        session.setDepartureTime(selectedTrain.getDepartureTime());
        session.setArrivalTime(selectedTrain.getArrivalTime());
        session.setDuration(selectedTrain.getDuration());
        session.setDataSource(chosenResult.dataSource());
        pause(350);
        System.out.println("[6/6] Booking request prepared (Request ID: " + session.getSessionId() + ")");

        double estimatedFare = trainService.calculateTotalFare(selectedTrain, travelClass, quota, paxCount);
        System.out.println("\n------------------------------------------------------------");
        System.out.println("COMPLETE JOURNEY SUMMARY (DEMO)");
        System.out.println("------------------------------------------------------------");
        System.out.println("  Request ID  : " + session.getSessionId());
        System.out.println("  Route       : " + boarding.displayName() + " -> " + destination.displayName());
        System.out.println("  Journey Date: " + journeyDate);
        System.out.println("  Train       : " + selectedTrain.getTrainNumber() + " - " + selectedTrain.getTrainName());
        System.out.println("  Timings     : " + selectedTrain.getDepartureTime() + " -> " + selectedTrain.getArrivalTime() + " (" + selectedTrain.getDuration() + ")");
        System.out.println("  Class/Quota : " + travelClass + " / " + quota);
        System.out.println("  Demo Fare   : INR " + String.format("%.2f", estimatedFare));
        System.out.println("  Passengers  : " + selectedPassengers.size());
        for (int i = 0; i < selectedPassengers.size(); i++) {
            BookingRequest.PassengerInput p = selectedPassengers.get(i);
            System.out.printf("    %d. %s (%d yrs, %s, %s)%n", i + 1, p.getFullName(), p.getAge(), p.getGender(), p.getBerthPreference());
        }
        System.out.print("\nConfirm and start automatic demo booking in browser? (yes/no) [yes]: ");
        String finalConfirm = reader.readLine();
        if (finalConfirm == null) return;
        if (!finalConfirm.isBlank() && !finalConfirm.trim().equalsIgnoreCase("yes") && !finalConfirm.trim().equalsIgnoreCase("y")) {
            System.out.println("Booking cancelled in terminal.");
            return;
        }

        String url = "http://localhost:" + serverPort + "/?sessionId=" + session.getSessionId();
        System.out.println("\nOpening browser automatically: " + url);
        openBrowser(url);
    }

    private RailwayInfoService.StationInfo promptVerifiedStation(
            BufferedReader reader, String prompt, List<RailwayInfoService.StationInfo> allStations) throws Exception {
        while (true) {
            System.out.print(prompt);
            String input = reader.readLine();
            if (input == null) return null;
            String trimmed = input.trim();
            try {
                int idx = Integer.parseInt(trimmed) - 1;
                if (idx >= 0 && idx < allStations.size()) {
                    return allStations.get(idx);
                }
            } catch (NumberFormatException ignored) {}
            Optional<RailwayInfoService.StationInfo> resolved = railwayInfoService.resolveStation(trimmed);
            if (resolved.isPresent()) {
                return resolved.get();
            }
            System.out.println("Error: Station '" + trimmed + "' could not be found. Please enter a valid number (1-" + allStations.size() + ") or station name.");
        }
    }

    private RailwayInfoService.TrainLookupResult selectTrainWithPagination(
            BufferedReader reader, List<RailwayInfoService.TrainLookupResult> results,
            String travelClass, String quota, int paxCount) throws Exception {
        int pageSize = 5;
        int page = 0;
        int totalPages = (int) Math.ceil(results.size() / (double) pageSize);

        while (true) {
            int start = page * pageSize;
            int end = Math.min(results.size(), start + pageSize);
            for (int i = start; i < end; i++) {
                RailwayInfoService.TrainLookupResult r = results.get(i);
                Train t = r.train();
                int seats = t.getSeatsByClass().getOrDefault(travelClass, 0);
                double fare = trainService.calculateTotalFare(t, travelClass, quota, paxCount);
                System.out.printf("%n%d. Train name: %s%n", i + 1, t.getTrainName());
                System.out.printf("   Train number: %s%n", t.getTrainNumber());
                System.out.printf("   Boarding time: %s%n", t.getDepartureTime());
                System.out.printf("   Destination arrival: %s%n", t.getArrivalTime());
                System.out.printf("   Journey duration: %s%n", t.getDuration());
                System.out.printf("   Available classes: %s (Selected %s: %d demo seats, Total Demo Fare: INR %.2f)%n",
                        String.join(", ", r.availableClasses()), travelClass, seats, fare);
                System.out.printf("   Data source: %s%n", r.dataSource());
            }

            if (totalPages > 1) {
                System.out.printf("%nPage %d/%d â€” Enter train number (e.g. %s) or list # (1-%d), or 'n' for next page: ",
                        page + 1, totalPages, results.get(0).train().getTrainNumber(), results.size());
            } else {
                System.out.printf("%nSelect train number (e.g. %s) or list # (1-%d): ",
                        results.get(0).train().getTrainNumber(), results.size());
            }

            String input = reader.readLine();
            if (input == null) return null;
            String trimmed = input.trim();
            if (totalPages > 1 && trimmed.equalsIgnoreCase("n")) {
                page = (page + 1) % totalPages;
                continue;
            }
            for (RailwayInfoService.TrainLookupResult r : results) {
                if (r.train().getTrainNumber().equalsIgnoreCase(trimmed)) {
                    return r;
                }
            }
            try {
                int idx = Integer.parseInt(trimmed) - 1;
                if (idx >= 0 && idx < results.size()) {
                    return results.get(idx);
                }
            } catch (NumberFormatException ignored) {}
            System.out.println("Invalid train selection. Please enter a valid train number or list index from the results above.");
        }
    }

    private List<BookingRequest.PassengerInput> selectPassengersFromMongoOrTerminal(BufferedReader reader, int paxCount) throws Exception {
        List<BookingRequest.PassengerInput> selectedPassengers = new ArrayList<>();
        List<Passenger> savedPassengers = passengerService.getAllPassengers(null);

        if (!savedPassengers.isEmpty()) {
            System.out.println("\nSaved Passenger Profiles in MongoDB:");
            for (int i = 0; i < savedPassengers.size(); i++) {
                Passenger p = savedPassengers.get(i);
                System.out.printf("  %d. %s (%d yrs, %s, %s) [%s]%n",
                        i + 1, p.getFullName(), p.getAge(), p.getGender(), p.getBerthPreference(),
                        p.getRelationship() != null ? p.getRelationship() : "Profile");
            }
            System.out.print("Select saved passenger numbers (comma-separated, e.g. 1,2 or 'none'): ");
            String selInput = reader.readLine();
            if (selInput == null) return null;

            if (!selInput.isBlank() && !selInput.trim().equalsIgnoreCase("none")) {
                Set<Integer> chosenIndices = new LinkedHashSet<>();
                for (String token : selInput.split(",")) {
                    try {
                        int idx = Integer.parseInt(token.trim()) - 1;
                        if (idx >= 0 && idx < savedPassengers.size()) {
                            chosenIndices.add(idx);
                        }
                    } catch (NumberFormatException ignored) {}
                }
                for (int idx : chosenIndices) {
                    if (selectedPassengers.size() >= paxCount) break;
                    Passenger p = savedPassengers.get(idx);
                    BookingRequest.PassengerInput pi = new BookingRequest.PassengerInput();
                    pi.setPassengerId(p.getId());
                    pi.setFullName(p.getFullName());
                    pi.setAge(p.getAge());
                    pi.setGender(p.getGender());
                    pi.setBerthPreference(p.getBerthPreference());
                    pi.setRelationship(p.getRelationship());
                    pi.setSaveProfile(false);
                    selectedPassengers.add(pi);
                }
            }
        }

        while (selectedPassengers.size() < paxCount) {
            int num = selectedPassengers.size() + 1;
            System.out.println("\nEnter New Passenger #" + num + " Details:");
            System.out.print("  Full Name: ");
            String name = reader.readLine();
            if (name == null) return null;
            if (name.isBlank()) {
                System.out.println("  Name cannot be blank.");
                continue;
            }

            System.out.print("  Age [25]: ");
            String ageStr = reader.readLine();
            if (ageStr == null) return null;
            int age = 25;
            if (!ageStr.isBlank()) {
                try {
                    age = Math.max(1, Math.min(120, Integer.parseInt(ageStr.trim())));
                } catch (NumberFormatException ignored) {}
            }

            System.out.print("  Gender (MALE/FEMALE/OTHER) [MALE]: ");
            String gender = reader.readLine();
            if (gender == null) return null;
            gender = gender.isBlank() ? "MALE" : gender.trim().toUpperCase();

            System.out.print("  Berth Preference (LOWER/MIDDLE/UPPER/SIDE_LOWER/SIDE_UPPER) [LOWER]: ");
            String berth = reader.readLine();
            if (berth == null) return null;
            berth = berth.isBlank() ? "LOWER" : berth.trim().toUpperCase();

            System.out.print("  Save this passenger profile to MongoDB? (yes/no) [yes]: ");
            String saveAns = reader.readLine();
            if (saveAns == null) return null;
            boolean saveProfile = saveAns.isBlank() || saveAns.trim().equalsIgnoreCase("yes") || saveAns.trim().equalsIgnoreCase("y");

            String relationship = "Guest";
            if (saveProfile) {
                System.out.print("  Relationship/Label (e.g. Father, Mother, Friend, Self) [Guest]: ");
                String rel = reader.readLine();
                if (rel == null) return null;
                if (!rel.isBlank()) relationship = rel.trim();
            }

            BookingRequest.PassengerInput pi = new BookingRequest.PassengerInput();
            pi.setFullName(name.trim());
            pi.setAge(age);
            pi.setGender(gender);
            pi.setBerthPreference(berth);
            pi.setSaveProfile(saveProfile);
            pi.setRelationship(relationship);
            if (saveProfile) {
                Passenger saved = passengerService.saveOrReuseProfile(new Passenger(
                        pi.getFullName(), pi.getAge(), pi.getGender(), pi.getBerthPreference(), null, relationship));
                pi.setPassengerId(saved.getId());
            }
            selectedPassengers.add(pi);
        }
        return selectedPassengers;
    }

    private void handleManagePassengers(BufferedReader reader) throws Exception {
        while (true) {
            List<Passenger> list = passengerService.getAllPassengers(null);
            System.out.println("\n--- Saved Passenger Profiles (MongoDB) ---");
            if (list.isEmpty()) {
                System.out.println("  No saved passengers.");
            } else {
                for (int i = 0; i < list.size(); i++) {
                    Passenger p = list.get(i);
                    System.out.printf("  %d. %s (%d yrs, %s, %s) [%s]%n",
                            i + 1, p.getFullName(), p.getAge(), p.getGender(), p.getBerthPreference(), p.getRelationship());
                }
            }
            System.out.print("Options: [A]dd, [D]elete #, [B]ack: ");
            String cmd = reader.readLine();
            if (cmd == null || cmd.trim().equalsIgnoreCase("B")) return;
            if (cmd.trim().equalsIgnoreCase("A")) {
                System.out.print("Full Name: ");
                String name = reader.readLine();
                if (name == null || name.isBlank()) continue;
                System.out.print("Age: ");
                int age = Integer.parseInt(reader.readLine().trim());
                System.out.print("Gender (MALE/FEMALE/OTHER): ");
                String gender = reader.readLine().trim().toUpperCase();
                System.out.print("Berth (LOWER/MIDDLE/UPPER/SIDE_LOWER/SIDE_UPPER): ");
                String berth = reader.readLine().trim().toUpperCase();
                System.out.print("Relationship (e.g. Father, Mother, Self): ");
                String rel = reader.readLine().trim();
                passengerService.saveOrReuseProfile(new Passenger(name, age, gender, berth, null, rel.isEmpty() ? "Other" : rel));
                System.out.println("Saved passenger profile to MongoDB.");
            } else if (cmd.trim().toUpperCase().startsWith("D")) {
                System.out.print("Enter passenger number to delete: ");
                String numStr = reader.readLine();
                try {
                    int idx = Integer.parseInt(numStr.trim()) - 1;
                    if (idx >= 0 && idx < list.size()) {
                        passengerService.deletePassenger(list.get(idx).getId());
                        System.out.println("Deleted passenger profile.");
                    }
                } catch (Exception e) {
                    System.out.println("Invalid selection.");
                }
            }
        }
    }

    private void handleViewBookingHistory() {
        List<Booking> bookings = bookingEngineService.getBookingsByUserId("demo-user");
        System.out.println("\n--- Demo Booking History (MongoDB) ---");
        if (bookings.isEmpty()) {
            System.out.println("  No bookings found.");
            return;
        }
        for (int i = 0; i < bookings.size(); i++) {
            Booking b = bookings.get(i);
            System.out.printf("  %d. [%s] %s %s | %s -> %s | %s | %s | INR %.2f | %s%n",
                    i + 1, b.getBookingReference(),
                    b.getTrainNumber() != null ? b.getTrainNumber() : "-",
                    b.getTrainName() != null ? b.getTrainName() : "-",
                    b.getSource(), b.getDestination(), b.getJourneyDate(),
                    b.getTravelClass(), b.getTotalFare(), b.getStatus());
        }
    }

    private String promptDateDdMmAutoYear(BufferedReader reader, String defaultDdMm) throws Exception {
        int currentYear = LocalDate.now().getYear();
        while (true) {
            System.out.print("  Journey date (DD-MM, year auto-set to " + currentYear + ") [" + defaultDdMm + "]: ");
            String line = reader.readLine();
            if (line == null) return null;
            String trimmed = line.isBlank() ? defaultDdMm : line.trim().replace('/', '-').replace(' ', '-');
            String fullDateStr = trimmed.matches("\\d{1,2}-\\d{1,2}")
                    ? String.format("%02d-%02d-%d",
                    Integer.parseInt(trimmed.split("-")[0]),
                    Integer.parseInt(trimmed.split("-")[1]),
                    currentYear)
                    : trimmed;
            try {
                LocalDate parsed = LocalDate.parse(fullDateStr, DD_MM_YYYY);
                if (parsed.isBefore(LocalDate.now())) {
                    System.out.println("  Error: Journey date (" + fullDateStr + ") cannot be in the past.");
                    continue;
                }
                return fullDateStr;
            } catch (DateTimeParseException e) {
                System.out.println("  Error: Invalid date. Please enter DD-MM (e.g. 22-12).");
            }
        }
    }

    private String promptNumberedChoice(BufferedReader reader, String prompt, List<String> options, int defaultIndex) throws Exception {
        System.out.print(prompt);
        String line = reader.readLine();
        if (line == null) return null;
        if (line.isBlank()) return options.get(defaultIndex);
        try {
            int idx = Integer.parseInt(line.trim()) - 1;
            if (idx >= 0 && idx < options.size()) {
                return options.get(idx);
            }
        } catch (NumberFormatException ignored) {}
        String upper = line.trim().toUpperCase();
        return options.contains(upper) ? upper : options.get(defaultIndex);
    }

    private void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void openBrowser(String url) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("cmd", "/c", "start", "", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception e) {
            log.warn("Could not automatically launch browser for {}: {}", url, e.getMessage());
        }
    }
}

```

---
## src\main\java\com\railway\service\TerminalPassengerService.java
```java
package com.railway.service;

import com.railway.dto.BookingRequest;
import com.railway.exception.ResourceNotFoundException;
import com.railway.model.Passenger;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

@Service
public class TerminalPassengerService {

    private static final Logger log = LoggerFactory.getLogger(TerminalPassengerService.class);

    public static class TerminalEntryState {
        private final String requestId;
        private volatile String status; // PENDING, COMPLETED, CANCELLED
        private volatile BookingRequest.PassengerInput passenger;
        private volatile boolean terminalPrompted;

        public TerminalEntryState(String requestId) {
            this.requestId = requestId;
            this.status = "PENDING";
        }

        public String getRequestId() { return requestId; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public BookingRequest.PassengerInput getPassenger() { return passenger; }
        public void setPassenger(BookingRequest.PassengerInput passenger) { this.passenger = passenger; }
        public boolean isTerminalPrompted() { return terminalPrompted; }
        public void setTerminalPrompted(boolean terminalPrompted) { this.terminalPrompted = terminalPrompted; }
    }

    private final PassengerService passengerService;
    private final Map<String, TerminalEntryState> requests = new ConcurrentHashMap<>();
    private final BlockingQueue<String> promptQueue = new LinkedBlockingQueue<>();

    @Value("${app.terminal.enabled:true}")
    private boolean terminalEnabled;

    public TerminalPassengerService(PassengerService passengerService) {
        this.passengerService = passengerService;
    }

    @PostConstruct
    public void startConsoleWorker() {
        // Console input is handled by TerminalBookingSessionService to avoid competing System.in readers.
    }

    public TerminalEntryState createPendingRequest() {
        String id = UUID.randomUUID().toString();
        TerminalEntryState state = new TerminalEntryState(id);
        requests.put(id, state);
        promptQueue.offer(id);
        log.info("Created pending terminal passenger entry requestId={}", id);
        return state;
    }

    public TerminalEntryState getStatus(String requestId) {
        TerminalEntryState state = requests.get(requestId);
        if (state == null) {
            throw new ResourceNotFoundException("Terminal passenger request not found: " + requestId);
        }
        return state;
    }

    public TerminalEntryState submitFromFallback(String requestId, BookingRequest.PassengerInput input) {
        TerminalEntryState state = getStatus(requestId);
        if ("COMPLETED".equals(state.getStatus())) {
            return state;
        }
        if (input.isSaveProfile()) {
            Passenger saved = passengerService.saveOrReuseProfile(new Passenger(
                    input.getFullName(),
                    input.getAge(),
                    input.getGender(),
                    input.getBerthPreference(),
                    input.getContactInfo(),
                    input.getRelationship() != null ? input.getRelationship() : "Other"
            ));
            input.setPassengerId(saved.getId());
        }
        state.setPassenger(input);
        state.setStatus("COMPLETED");
        return state;
    }

    private void runConsoleLoop() {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            while (!Thread.currentThread().isInterrupted()) {
                String requestId = promptQueue.take();
                TerminalEntryState state = requests.get(requestId);
                if (state == null || !"PENDING".equals(state.getStatus())) {
                    continue;
                }
                state.setTerminalPrompted(true);
                System.out.println("\n==================================================");
                System.out.println("TERMINAL PASSENGER INPUT REQUEST (" + requestId + ")");
                System.out.println("==================================================");

                System.out.print("Enter Passenger Full Name (or press Enter to use browser fallback): ");
                String name = reader.readLine();
                if (name == null || name.isBlank()) {
                    System.out.println("No terminal input provided; browser fallback remains active.");
                    continue;
                }
                if (!"PENDING".equals(state.getStatus())) {
                    continue;
                }

                System.out.print("Enter Age: ");
                String ageStr = reader.readLine();
                int age = 25;
                try {
                    age = Integer.parseInt(ageStr != null ? ageStr.trim() : "25");
                } catch (NumberFormatException ignored) {}

                System.out.print("Enter Gender (MALE/FEMALE/OTHER): ");
                String gender = reader.readLine();
                if (gender == null || gender.isBlank()) gender = "MALE";

                System.out.print("Enter Berth Preference (LOWER/MIDDLE/UPPER/SIDE_LOWER/SIDE_UPPER): ");
                String berth = reader.readLine();
                if (berth == null || berth.isBlank()) berth = "LOWER";

                System.out.print("Save this passenger profile to MongoDB? (yes/no): ");
                String saveAns = reader.readLine();
                boolean saveProfile = saveAns != null && saveAns.trim().equalsIgnoreCase("yes");

                String relationship = "Guest";
                if (saveProfile) {
                    System.out.print("Enter Relationship/Label (e.g. Father, Mother, Friend, Self): ");
                    String rel = reader.readLine();
                    if (rel != null && !rel.isBlank()) {
                        relationship = rel.trim();
                    }
                }

                BookingRequest.PassengerInput input = new BookingRequest.PassengerInput();
                input.setFullName(name.trim());
                input.setAge(Math.max(1, Math.min(120, age)));
                input.setGender(gender.trim().toUpperCase());
                input.setBerthPreference(berth.trim().toUpperCase());
                input.setSaveProfile(saveProfile);
                input.setRelationship(relationship);

                submitFromFallback(requestId, input);
                System.out.println("Passenger accepted for booking! Returning to browser...\n");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.debug("Terminal console input unavailable: {}", e.getMessage());
        }
    }
}

```

---
## src\main\java\com\railway\service\TrainService.java
```java
package com.railway.service;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import com.railway.repository.TrainRepository;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class TrainService {

    private final TrainRepository trainRepository;
    private final MongoTemplate mongoTemplate;

    public TrainService(TrainRepository trainRepository, MongoTemplate mongoTemplate) {
        this.trainRepository = trainRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Train> getAllTrains() {
        return trainRepository.findAll();
    }

    public List<Train> searchTrains(TrainSearchRequest req) {
        String src = req.getSource().trim().toLowerCase();
        String dest = req.getDestination().trim().toLowerCase();
        String travelClass = req.getTravelClass().trim().toUpperCase();
        String quota = req.getQuota().trim().toUpperCase();

        return trainRepository.findAll().stream()
                .filter(t -> t.getSource().toLowerCase().contains(src)
                        && t.getDestination().toLowerCase().contains(dest))
                .filter(t -> t.getFareByClass() != null && t.getFareByClass().containsKey(travelClass))
                .filter(t -> t.getQuotas() == null || t.getQuotas().isEmpty() || t.getQuotas().contains(quota))
                .sorted(Comparator.comparingDouble(t -> t.getFareByClass().getOrDefault(travelClass, Double.MAX_VALUE)))
                .toList();
    }

    public Optional<Train> findBestSuitableTrain(String source, String destination, String travelClass,
                                                 String quota, int passengerCount, String preferredTrainId) {
        TrainSearchRequest req = new TrainSearchRequest();
        req.setSource(source);
        req.setDestination(destination);
        req.setTravelClass(travelClass);
        req.setQuota(quota);
        req.setPassengerCount(passengerCount);

        List<Train> matching = searchTrains(req);

        if (StringUtils.hasText(preferredTrainId)) {
            Optional<Train> preferred = matching.stream()
                    .filter(t -> t.getId().equals(preferredTrainId) || t.getTrainNumber().equals(preferredTrainId))
                    .filter(t -> t.getSeatsByClass().getOrDefault(travelClass.toUpperCase(), 0) >= passengerCount)
                    .findFirst();
            if (preferred.isPresent()) {
                return preferred;
            }
        }

        // Automatically select the lowest-fare suitable train with enough seats
        return matching.stream()
                .filter(t -> t.getSeatsByClass().getOrDefault(travelClass.toUpperCase(), 0) >= passengerCount)
                .findFirst();
    }

    public boolean reserveSeatsAtomically(String trainId, String travelClass, int count) {
        String seatField = "seatsByClass." + travelClass.toUpperCase();
        Query query = new Query(Criteria.where("_id").is(trainId).and(seatField).gte(count));
        Update update = new Update().inc(seatField, -count);
        Train updated = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Train.class);
        return updated != null;
    }

    public void restoreSeatsAtomically(String trainId, String travelClass, int count) {
        String seatField = "seatsByClass." + travelClass.toUpperCase();
        Query query = new Query(Criteria.where("_id").is(trainId));
        Update update = new Update().inc(seatField, count);
        mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Train.class);
    }

    public double calculateTotalFare(Train train, String travelClass, String quota, int passengerCount) {
        double baseFare = train.getFareByClass().getOrDefault(travelClass.toUpperCase(), 0.0);
        double multiplier = switch (quota.toUpperCase()) {
            case "TATKAL" -> 1.25;
            case "SENIOR_CITIZEN" -> 0.80;
            default -> 1.0;
        };
        return Math.round(baseFare * multiplier * passengerCount * 100.0) / 100.0;
    }
}

```

---
## src\main\java\com\railway\service\WalletService.java
```java
package com.railway.service;

import com.railway.model.Transaction;
import com.railway.model.Wallet;
import com.railway.repository.TransactionRepository;
import com.railway.repository.WalletRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final MongoTemplate mongoTemplate;

    @Value("${app.demo.initial-wallet-balance:5000.0}")
    private double initialBalance;

    public WalletService(WalletRepository walletRepository,
                         TransactionRepository transactionRepository,
                         MongoTemplate mongoTemplate) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public Wallet getOrCreateWallet(String userId) {
        return walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(userId, initialBalance)));
    }

    public boolean debitAtomically(String userId, double amount, String bookingId, String description) {
        getOrCreateWallet(userId);
        Query query = new Query(Criteria.where("userId").is(userId).and("balance").gte(amount));
        Update update = new Update()
                .inc("balance", -amount)
                .set("updatedAt", Instant.now());

        Wallet updated = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Wallet.class);

        if (updated == null) {
            transactionRepository.save(new Transaction(
                    bookingId, userId, Transaction.TransactionType.DEBIT,
                    amount, Transaction.TransactionStatus.FAILED,
                    "Insufficient demo wallet balance"));
            return false;
        }

        transactionRepository.save(new Transaction(
                bookingId, userId, Transaction.TransactionType.DEBIT,
                amount, Transaction.TransactionStatus.SUCCESS, description));
        return true;
    }

    public void refundAtomically(String userId, double amount, String bookingId, String description) {
        Query query = new Query(Criteria.where("userId").is(userId));
        Update update = new Update()
                .inc("balance", amount)
                .set("updatedAt", Instant.now());

        mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Wallet.class);

        transactionRepository.save(new Transaction(
                bookingId, userId, Transaction.TransactionType.REFUND,
                amount, Transaction.TransactionStatus.SUCCESS, description));
    }

    public List<Transaction> getTransactionsByBookingId(String bookingId) {
        return transactionRepository.findByBookingIdOrderByCreatedAtDesc(bookingId);
    }
}

```

---
## src\main\resources\application.yml
```yaml
spring:
  main:
    banner-mode: off
  application:
    name: railway-booking-system
  data:
    mongodb:
      uri: ${SPRING_DATA_MONGODB_URI:mongodb://localhost:27017/railway_db}
      auto-index-creation: true
  mail:
    host: ${MAIL_HOST:}
    port: ${MAIL_PORT:587}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true

server:
  port: ${SERVER_PORT:8082}

management:
  health:
    mail:
      enabled: false
  endpoints:
    web:
      exposure:
        include: health,info
  endpoint:
    health:
      show-details: always

app:
  railway-api:
    base-url: ${RAILWAY_API_BASE_URL:}
    api-key: ${RAILWAY_API_KEY:}
    api-host: ${RAILWAY_API_HOST:}
  demo:
    default-user-id: demo-user
    initial-wallet-balance: 5000.0
  terminal:
    enabled: ${TERMINAL_INPUT_ENABLED:true}
  notifications:
    slack:
      webhook-url: ${SLACK_WEBHOOK_URL:}
    email:
      enabled: ${EMAIL_NOTIFICATIONS_ENABLED:false}
      from: ${MAIL_FROM:noreply@railway-demo.local}
      to: ${NOTIFICATION_EMAIL_TO:}

logging:
  level:
    root: WARN
    com.railway: WARN
    org.springframework: WARN
    org.mongodb: WARN

```

---
## src\main\resources\static\css\styles.css
```css
:root {
    --navy: #0b2545;
    --navy-mid: #13315c;
    --royal: #1d4ed8;
    --royal-light: #eff6ff;
    --orange: #f97316;
    --orange-hover: #ea580c;
    --bg: #f1f5f9;
    --surface: #ffffff;
    --text: #0f172a;
    --muted: #64748b;
    --border: #e2e8f0;
    --success: #16a34a;
    --danger: #dc2626;
    --radius: 14px;
    --shadow: 0 6px 24px rgba(11, 37, 69, 0.07);
}

* { box-sizing: border-box; }

body {
    margin: 0;
    font-family: 'Inter', -apple-system, BlinkMacSystemFont, sans-serif;
    background: var(--bg);
    color: var(--text);
    line-height: 1.5;
}

.demo-banner {
    background: linear-gradient(90deg, var(--orange), #ea580c);
    color: #fff;
    text-align: center;
    font-size: 11.5px;
    font-weight: 700;
    letter-spacing: 0.45px;
    padding: 6px 12px;
}

.navbar {
    background: linear-gradient(90deg, var(--navy) 0%, var(--navy-mid) 55%, var(--royal) 100%);
    color: #fff;
    position: sticky;
    top: 0;
    z-index: 60;
    box-shadow: 0 4px 16px rgba(11, 37, 69, 0.22);
}

.nav-container {
    max-width: 1220px;
    margin: 0 auto;
    padding: 12px 20px;
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 14px;
    flex-wrap: wrap;
}

.brand { display: flex; align-items: center; gap: 10px; cursor: pointer; }
.brand-emblem {
    width: 38px;
    height: 38px;
    border-radius: 10px;
    background: rgba(255,255,255,0.12);
    border: 1px solid rgba(255,255,255,0.22);
    display: flex;
    align-items: center;
    justify-content: center;
}
.brand-icon { width: 22px; height: 22px; color: var(--orange); }
.brand-title { font-size: 19px; font-weight: 800; letter-spacing: -0.3px; }
.brand-badge {
    background: var(--orange);
    color: #fff;
    font-size: 10px;
    font-weight: 700;
    padding: 2px 7px;
    border-radius: 999px;
    margin-left: 5px;
    vertical-align: middle;
}

.nav-links { display: flex; gap: 4px; flex-wrap: wrap; }
.nav-btn {
    background: transparent;
    border: none;
    color: rgba(255,255,255,0.85);
    font-weight: 600;
    padding: 8px 13px;
    border-radius: 8px;
    cursor: pointer;
    transition: all 0.2s;
    font-size: 13.5px;
}
.nav-btn:hover, .nav-btn.active {
    background: rgba(255,255,255,0.16);
    color: #fff;
}

.nav-right { display: flex; align-items: center; gap: 10px; }

.notif-wrapper { position: relative; }
.notif-btn {
    background: rgba(255,255,255,0.12);
    border: 1px solid rgba(255,255,255,0.2);
    color: #fff;
    width: 38px;
    height: 38px;
    border-radius: 10px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    position: relative;
}
.notif-badge {
    position: absolute;
    top: -5px;
    right: -5px;
    background: var(--orange);
    color: #fff;
    font-size: 10px;
    font-weight: 800;
    padding: 1px 5px;
    border-radius: 999px;
}
.notif-dropdown {
    position: absolute;
    right: 0;
    top: 46px;
    width: 300px;
    background: #fff;
    color: var(--text);
    border-radius: 12px;
    box-shadow: 0 14px 36px rgba(15, 23, 42, 0.22);
    border: 1px solid var(--border);
    padding: 12px;
    z-index: 90;
}
.notif-dropdown-header { font-weight: 700; color: var(--navy); margin-bottom: 8px; font-size: 14px; }
.notif-dropdown-list { display: flex; flex-direction: column; gap: 8px; max-height: 240px; overflow-y: auto; }
.notif-item { font-size: 12.5px; padding: 8px; border-radius: 8px; background: #f8fafc; border: 1px solid var(--border); }

.wallet-pill {
    background: rgba(255,255,255,0.14);
    border: 1px solid rgba(255,255,255,0.25);
    padding: 7px 14px;
    border-radius: 999px;
    font-size: 13px;
    display: flex;
    gap: 6px;
    align-items: center;
}

.main-container { max-width: 1220px; margin: 24px auto; padding: 0 20px 56px; }
.view { display: none; animation: fadeIn 0.28s ease; }
.view.active { display: block; }

@keyframes fadeIn {
    from { opacity: 0; transform: translateY(8px); }
    to { opacity: 1; transform: translateY(0); }
}

.hero-banner {
    background: linear-gradient(135deg, var(--navy) 0%, #163d7a 55%, var(--royal) 100%);
    color: #fff;
    border-radius: 18px;
    padding: 28px 32px;
    margin-bottom: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 24px;
    box-shadow: var(--shadow);
}
.hero-pill {
    display: inline-block;
    background: rgba(249, 115, 22, 0.22);
    border: 1px solid rgba(249, 115, 22, 0.55);
    color: #ffedd5;
    padding: 4px 12px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    margin-bottom: 10px;
}
.hero-content h1 { margin: 0 0 8px; font-size: 28px; font-weight: 800; }
.hero-content p { margin: 0; opacity: 0.9; max-width: 620px; font-size: 14.5px; }
.train-svg { width: 220px; height: 120px; flex-shrink: 0; }

.kpi-grid {
    display: grid;
    grid-template-columns: repeat(4, 1fr);
    gap: 16px;
    margin-bottom: 20px;
}
.kpi-card {
    background: var(--surface);
    border-radius: var(--radius);
    padding: 18px 20px;
    border: 1px solid var(--border);
    border-left: 4px solid var(--royal);
    box-shadow: var(--shadow);
}
.kpi-card.kpi-success { border-left-color: var(--success); }
.kpi-card.kpi-danger { border-left-color: var(--danger); }
.kpi-card.kpi-accent { border-left-color: var(--orange); }
.kpi-label { display: block; font-size: 12.5px; color: var(--muted); font-weight: 600; }
.kpi-value { font-size: 26px; font-weight: 800; color: var(--navy); }

.card {
    background: var(--surface);
    border-radius: var(--radius);
    padding: 22px 24px;
    box-shadow: var(--shadow);
    border: 1px solid var(--border);
    margin-bottom: 20px;
}
.card-title { margin: 0; color: var(--navy); font-size: 17px; font-weight: 700; }
.card-header-row { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 14px; gap: 12px; flex-wrap: wrap; }

.section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 18px;
    flex-wrap: wrap;
    gap: 12px;
}
.section-header h2 { margin: 0; color: var(--navy); }
.muted { color: var(--muted); margin: 4px 0 0; font-size: 13.5px; }

.two-col { display: grid; grid-template-columns: 1.2fr 1fr; gap: 20px; align-items: stretch; }
.two-col-progress { display: grid; grid-template-columns: 1fr 1.25fr; gap: 20px; align-items: start; }

.station-display-row {
    display: grid;
    grid-template-columns: 1fr auto 1fr;
    gap: 12px;
    align-items: center;
    margin-bottom: 14px;
}
.station-box {
    background: #f8fafc;
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 12px 14px;
}
.station-label { display: block; font-size: 11.5px; color: var(--muted); font-weight: 600; text-transform: uppercase; }
.station-box strong { color: var(--navy); font-size: 15px; }
.swap-visual {
    width: 36px;
    height: 36px;
    border-radius: 50%;
    background: var(--royal-light);
    color: var(--royal);
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 800;
}

.meta-grid-4 { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.meta-tile {
    background: #f8fafc;
    border: 1px solid var(--border);
    border-radius: 10px;
    padding: 10px 12px;
}
.meta-tile span { display: block; font-size: 11.5px; color: var(--muted); }
.meta-tile strong { color: var(--navy); font-size: 14px; }

.stack { display: flex; flex-direction: column; gap: 14px; }
.stack-sm { display: flex; flex-direction: column; gap: 10px; }

.train-card {
    background: #fff;
    border: 1px solid var(--border);
    border-radius: var(--radius);
    padding: 20px;
    box-shadow: var(--shadow);
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 20px;
    flex-wrap: wrap;
}
.train-card.selected-train {
    border: 2px solid var(--royal);
    background: linear-gradient(180deg, #ffffff 0%, #f8fbff 100%);
}
.train-title { font-size: 17px; font-weight: 700; color: var(--navy); }
.train-num {
    background: var(--navy);
    color: #fff;
    padding: 3px 9px;
    border-radius: 6px;
    font-size: 12px;
    margin-right: 8px;
}
.auto-selected-pill {
    background: var(--orange);
    color: #fff;
    font-size: 11px;
    font-weight: 700;
    padding: 3px 9px;
    border-radius: 999px;
    margin-left: 8px;
}
.train-times { display: flex; gap: 14px; align-items: center; margin-top: 10px; font-weight: 600; font-size: 14px; }
.train-duration { font-size: 12px; color: var(--muted); background: #f1f5f9; padding: 3px 8px; border-radius: 999px; }
.train-right { text-align: right; display: flex; flex-direction: column; align-items: flex-end; gap: 8px; }
.fare-tag { font-size: 22px; font-weight: 800; color: var(--navy); }

.seats-tag { font-size: 12.5px; font-weight: 700; padding: 4px 10px; border-radius: 999px; display: inline-block; }
.seats-available { background: #dcfce7; color: #166534; }
.seats-limited { background: #fef3c7; color: #92400e; }
.seats-full { background: #fee2e2; color: #991b1b; }

.class-pills { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 10px; }
.class-pill { font-size: 12px; font-weight: 600; padding: 4px 9px; border-radius: 8px; border: 1px solid var(--border); background: #f8fafc; color: var(--navy); }
.class-pill.full { background: #fef2f2; border-color: #fecaca; color: #991b1b; }

.passenger-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(250px, 1fr)); gap: 14px; }
.pax-card {
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 15px;
    background: #fff;
    transition: transform 0.15s, box-shadow 0.15s;
}
.pax-card:hover { transform: translateY(-2px); box-shadow: var(--shadow); }
.pax-item {
    border: 1px solid var(--border);
    border-radius: 10px;
    padding: 11px 14px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 10px;
    background: #f8fafc;
}
.rel-pill { background: #ffedd5; color: #c2410c; font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 999px; }

.overall-bar-track {
    width: 100%;
    height: 8px;
    background: #e2e8f0;
    border-radius: 999px;
    overflow: hidden;
    margin: 14px 0 4px;
}
.overall-bar-fill {
    height: 100%;
    background: linear-gradient(90deg, var(--royal), var(--orange));
    transition: width 0.45s ease;
}

.progress-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; }
.progress-header h2 { margin: 0; color: var(--navy); }

.steps-timeline { display: flex; flex-direction: column; gap: 10px; margin-top: 16px; }
.step-row {
    display: flex;
    align-items: center;
    gap: 14px;
    padding: 11px 14px;
    border-radius: 12px;
    border: 1px solid var(--border);
    background: #fff;
    transition: all 0.25s ease;
}
.step-row.IN_PROGRESS { border-color: var(--royal); background: var(--royal-light); }
.step-row.COMPLETED { border-color: #bbf7d0; background: #f0fdf4; }
.step-row.FAILED { border-color: #fecaca; background: #fef2f2; }

.step-dot {
    width: 30px;
    height: 30px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-weight: 700;
    font-size: 13px;
    background: #e2e8f0;
    color: var(--navy);
    flex-shrink: 0;
}
.step-row.IN_PROGRESS .step-dot { background: var(--royal); color: #fff; animation: pulse 1.2s infinite; }
.step-row.COMPLETED .step-dot { background: var(--success); color: #fff; animation: popCheck 0.3s ease; }
.step-row.FAILED .step-dot { background: var(--danger); color: #fff; }

@keyframes pulse {
    0% { box-shadow: 0 0 0 0 rgba(29, 78, 216, 0.5); }
    70% { box-shadow: 0 0 0 10px rgba(29, 78, 216, 0); }
    100% { box-shadow: 0 0 0 0 rgba(29, 78, 216, 0); }
}
@keyframes popCheck {
    0% { transform: scale(0.7); }
    70% { transform: scale(1.15); }
    100% { transform: scale(1); }
}

.ticket-shell {
    background: #fff;
    border-radius: 18px;
    padding: 26px;
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
}
.ticket-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; flex-wrap: wrap; gap: 10px; }
.ticket-top h2 { margin: 4px 0 0; color: var(--navy); font-size: 24px; }
.ticket-eyebrow { font-size: 12px; font-weight: 700; color: var(--royal); text-transform: uppercase; letter-spacing: 0.4px; }
.ticket-route-strip {
    display: flex;
    justify-content: space-between;
    align-items: center;
    background: var(--royal-light);
    border: 1px solid #bfdbfe;
    border-radius: 12px;
    padding: 14px 18px;
    margin-bottom: 16px;
    gap: 12px;
    flex-wrap: wrap;
}
.ticket-route-strip strong { display: block; color: var(--navy); font-size: 16px; }
.ticket-arrow { font-weight: 800; color: var(--orange); }
.ticket-divider { border-top: 2px dashed #cbd5e1; margin: 18px 0; }
.sub-panel { background: #f8fafc; border: 1px solid var(--border); border-radius: 12px; padding: 14px; }
.sub-panel h4 { margin: 0 0 10px; color: var(--navy); }

.demo-ticket-warning {
    background: #dc2626;
    color: #fff;
    text-align: center;
    font-weight: 800;
    padding: 10px;
    border-radius: 10px;
    margin-bottom: 16px;
    letter-spacing: 0.4px;
}

.details-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 12px;
    background: #f8fafc;
    padding: 16px;
    border-radius: 12px;
}
.detail-box span { display: block; font-size: 12px; color: var(--muted); }
.detail-box strong { color: var(--navy); }

table { width: 100%; border-collapse: collapse; margin-bottom: 18px; }
th, td { text-align: left; padding: 10px 12px; border-bottom: 1px solid var(--border); font-size: 14px; }
th { background: var(--navy); color: #fff; }

.badge { padding: 4px 10px; border-radius: 999px; font-size: 11.5px; font-weight: 700; display: inline-block; }
.badge-confirmed { background: #dcfce7; color: #166534; }
.badge-processing { background: #dbeafe; color: #1e40af; }
.badge-failed, .badge-cancelled { background: #fee2e2; color: #991b1b; }

.btn {
    border: none;
    border-radius: 10px;
    padding: 10px 16px;
    font-weight: 600;
    font-size: 13.5px;
    cursor: pointer;
    text-decoration: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
    transition: all 0.2s;
}
.btn-lg { padding: 12px 22px; font-size: 14.5px; }
.btn-sm { padding: 6px 12px; font-size: 12.5px; }
.btn-primary { background: var(--royal); color: #fff; }
.btn-primary:hover { background: var(--navy); }
.btn-accent { background: var(--orange); color: #fff; }
.btn-accent:hover { background: var(--orange-hover); }
.btn-outline { background: #fff; color: var(--navy); border: 1px solid #cbd5e1; }
.btn-outline:hover { background: var(--royal-light); border-color: var(--royal); }
.btn-danger { background: var(--danger); color: #fff; }
.form-actions { display: flex; gap: 12px; flex-wrap: wrap; margin-top: 12px; }
.btn-group { display: flex; gap: 8px; }

.search-input, input, select {
    width: 100%;
    padding: 10px 12px;
    border: 1px solid #cbd5e1;
    border-radius: 10px;
    font-size: 14px;
    font-family: inherit;
    background: #fff;
}
.search-input { margin-bottom: 14px; }
.form-group { margin-bottom: 12px; }
.form-group label { display: block; font-size: 13px; font-weight: 600; color: var(--navy); margin-bottom: 5px; }
.form-grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }

.alert-error { margin-top: 16px; padding: 14px; background: #fef2f2; border: 1px solid #fecaca; color: #991b1b; border-radius: 10px; font-weight: 600; }

.modal { position: fixed; inset: 0; background: rgba(15, 23, 42, 0.55); display: flex; align-items: center; justify-content: center; z-index: 100; padding: 16px; }
.modal-content { background: #fff; border-radius: var(--radius); padding: 24px; width: 100%; max-width: 480px; box-shadow: 0 20px 40px rgba(0,0,0,0.2); }
.modal-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.modal-header h3 { margin: 0; color: var(--navy); }
.btn-close { background: none; border: none; font-size: 24px; cursor: pointer; color: var(--muted); }
.hidden { display: none !important; }

#toast-container { position: fixed; bottom: 20px; right: 20px; z-index: 200; display: flex; flex-direction: column; gap: 8px; }
.toast { background: var(--navy); color: #fff; padding: 12px 18px; border-radius: 10px; font-size: 14px; font-weight: 600; box-shadow: 0 8px 20px rgba(0,0,0,0.2); }
.toast.error { background: var(--danger); }

@media (max-width: 960px) {
    .kpi-grid { grid-template-columns: repeat(2, 1fr); }
    .two-col, .two-col-progress, .details-grid { grid-template-columns: 1fr; }
    .hero-banner { flex-direction: column; align-items: flex-start; }
    .train-svg { display: none; }
}
@media (max-width: 600px) {
    .kpi-grid, .meta-grid-4, .station-display-row, .form-grid-2 { grid-template-columns: 1fr; }
    .swap-visual { margin: 0 auto; }
}

```

---
## src\main\resources\static\index.html
```html
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>BharatRail Connect â€” Automated Demo Railway Reservation</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
    <link rel="stylesheet" href="/css/styles.css">
</head>
<body>
<div class="demo-banner">
    DEMO RAILWAY RESERVATION SYSTEM â€” NOT AFFILIATED WITH IRCTC. TERMINAL-DRIVEN AUTOMATION â€¢ NO REAL PAYMENTS OR REAL TICKETS.
</div>

<header class="navbar">
    <div class="nav-container">
        <div class="brand" onclick="showView('home')">
            <div class="brand-emblem">
                <svg class="brand-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                    <rect x="4" y="3" width="16" height="14" rx="3"></rect>
                    <path d="M4 11h16M8 3v8M16 3v8M8 17l-2 4M16 17l2 4M8 14h.01M16 14h.01"></path>
                </svg>
            </div>
            <div>
                <span class="brand-title">BharatRail Connect</span>
                <span class="brand-badge">DEMO</span>
            </div>
        </div>

        <nav class="nav-links" id="nav-links">
            <button class="nav-btn active" data-view="home" onclick="showView('home')">Home</button>
            <button class="nav-btn" data-view="trains" onclick="showView('trains')">Train Search</button>
            <button class="nav-btn" data-view="bookings" onclick="showView('bookings')">My Bookings</button>
            <button class="nav-btn" data-view="passenger-mgmt" onclick="showView('passenger-mgmt')">Passenger Profiles</button>
            <button class="nav-btn" data-view="history" onclick="showView('bookings')">Booking History</button>
        </nav>

        <div class="nav-right">
            <div class="notif-wrapper">
                <button class="notif-btn" onclick="toggleNotificationDrawer()" title="Booking Notifications">
                    <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2">
                        <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"></path>
                        <path d="M13.73 21a2 2 0 0 1-3.46 0"></path>
                    </svg>
                    <span id="notif-count-badge" class="notif-badge">0</span>
                </button>
                <div id="notif-dropdown" class="notif-dropdown hidden">
                    <div class="notif-dropdown-header">Recent Notifications</div>
                    <div id="notif-dropdown-list" class="notif-dropdown-list">
                        <p class="muted">No notifications yet.</p>
                    </div>
                </div>
            </div>
            <div class="wallet-pill" title="Demo Wallet Balance">
                <span>Wallet:</span>
                <strong id="wallet-balance">â‚¹5,000.00</strong>
            </div>
        </div>
    </div>
</header>

<main class="main-container">
    <div id="toast-container"></div>

    <!-- HOME DASHBOARD -->
    <section id="view-home" class="view active">
        <div class="hero-banner">
            <div class="hero-content">
                <div class="hero-pill">Automated Terminal-to-Browser Reservation â€¢ <span id="today-date">-</span></div>
                <h1>Welcome to BharatRail Connect</h1>
                <p>All journey and passenger details are entered securely in the terminal. This dashboard automatically receives your booking request, selects the optimal train, processes demo payment, and generates your e-ticket.</p>
            </div>
            <div class="hero-illustration" aria-hidden="true">
                <svg viewBox="0 0 220 120" class="train-svg">
                    <defs>
                        <linearGradient id="trainGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                            <stop offset="0%" stop-color="#f97316"/>
                            <stop offset="100%" stop-color="#fb923c"/>
                        </linearGradient>
                    </defs>
                    <line x1="10" y1="102" x2="210" y2="102" stroke="rgba(255,255,255,0.35)" stroke-width="4" stroke-linecap="round"/>
                    <rect x="20" y="34" width="165" height="58" rx="12" fill="rgba(255,255,255,0.14)" stroke="rgba(255,255,255,0.45)" stroke-width="2"/>
                    <path d="M155 34 L185 34 Q202 34 205 60 L205 92 L155 92 Z" fill="url(#trainGrad)"/>
                    <rect x="34" y="46" width="26" height="20" rx="4" fill="#eff6ff"/>
                    <rect x="68" y="46" width="26" height="20" rx="4" fill="#eff6ff"/>
                    <rect x="102" y="46" width="26" height="20" rx="4" fill="#eff6ff"/>
                    <rect x="164" y="46" width="24" height="20" rx="4" fill="#fff"/>
                    <circle cx="52" cy="96" r="7" fill="#fff"/>
                    <circle cx="96" cy="96" r="7" fill="#fff"/>
                    <circle cx="148" cy="96" r="7" fill="#fff"/>
                    <circle cx="182" cy="96" r="7" fill="#fff"/>
                </svg>
            </div>
        </div>

        <!-- KPI STATS -->
        <div class="kpi-grid">
            <div class="kpi-card">
                <span class="kpi-label">Total Bookings</span>
                <strong id="stat-total-bookings" class="kpi-value">0</strong>
            </div>
            <div class="kpi-card kpi-success">
                <span class="kpi-label">Successful Bookings</span>
                <strong id="stat-success-bookings" class="kpi-value">0</strong>
            </div>
            <div class="kpi-card kpi-danger">
                <span class="kpi-label">Failed Bookings</span>
                <strong id="stat-failed-bookings" class="kpi-value">0</strong>
            </div>
            <div class="kpi-card kpi-accent">
                <span class="kpi-label">Saved Profiles (MongoDB)</span>
                <strong id="stat-passengers" class="kpi-value">0</strong>
            </div>
        </div>

        <!-- DISPLAY-ONLY TERMINAL JOURNEY & PASSENGER CARDS -->
        <div class="two-col">
            <div class="card">
                <div class="card-header-row">
                    <div>
                        <h2 class="card-title">Journey Information (From Terminal)</h2>
                        <p class="muted">Display-only summary populated automatically from the backend.</p>
                    </div>
                    <span id="home-session-badge" class="badge badge-processing">WAITING FOR TERMINAL</span>
                </div>

                <div class="station-display-row">
                    <div class="station-box">
                        <span class="station-label">From Station</span>
                        <strong id="disp-from">Waiting for terminal input...</strong>
                    </div>
                    <div class="swap-visual" title="Route Direction">â‡„</div>
                    <div class="station-box">
                        <span class="station-label">To Station</span>
                        <strong id="disp-to">Waiting for terminal input...</strong>
                    </div>
                </div>

                <div class="meta-grid-4">
                    <div class="meta-tile"><span>Journey Date</span><strong id="disp-date">-</strong></div>
                    <div class="meta-tile"><span>Travel Class</span><strong id="disp-class">-</strong></div>
                    <div class="meta-tile"><span>Quota</span><strong id="disp-quota">-</strong></div>
                    <div class="meta-tile"><span>Passengers</span><strong id="disp-pax-count">0</strong></div>
                </div>
            </div>

            <div class="card">
                <div class="card-header-row">
                    <div>
                        <h2 class="card-title">Recent Booking Summary</h2>
                        <p class="muted">Latest reservation stored in MongoDB</p>
                    </div>
                    <button class="btn btn-sm btn-outline" onclick="showView('bookings')">All Bookings</button>
                </div>
                <div id="recent-booking-card">
                    <p class="muted">No demo bookings yet. Enter details in your terminal to start automated booking.</p>
                </div>
            </div>
        </div>

        <!-- DISPLAY-ONLY PASSENGER INFORMATION CARD -->
        <div class="card">
            <div class="card-header-row">
                <div>
                    <h2 class="card-title">Passenger Information (Selected in Terminal)</h2>
                    <p class="muted">Saved MongoDB profiles & terminal passengers prepared for this journey.</p>
                </div>
                <button class="btn btn-sm btn-outline" onclick="showView('passenger-mgmt')">Manage Profiles</button>
            </div>
            <div id="home-passenger-cards" class="passenger-grid">
                <p class="muted">No active terminal booking request loaded. Complete the terminal prompt to populate passengers automatically.</p>
            </div>
        </div>
    </section>

    <!-- TRAIN RESULTS PAGE -->
    <section id="view-trains" class="view">
        <div class="section-header">
            <div>
                <h2>Available Trains & Automated Selection</h2>
                <p id="train-search-summary" class="muted">Showing all demo trains from MongoDB</p>
            </div>
            <button class="btn btn-outline" onclick="showView('home')">Back to Dashboard</button>
        </div>
        <div id="train-results-list" class="stack"></div>
    </section>

    <!-- AUTOMATED BOOKING PROGRESS PAGE -->
    <section id="view-progress" class="view">
        <div class="two-col-progress">
            <div class="stack">
                <div class="card">
                    <div class="card-header-row">
                        <h3 class="card-title">Terminal Booking Request</h3>
                        <span id="prog-session-id" class="badge badge-processing">-</span>
                    </div>
                    <div class="station-display-row compact">
                        <div class="station-box">
                            <span class="station-label">From</span>
                            <strong id="prog-from">-</strong>
                        </div>
                        <div class="swap-visual">â†’</div>
                        <div class="station-box">
                            <span class="station-label">To</span>
                            <strong id="prog-to">-</strong>
                        </div>
                    </div>
                    <div class="meta-grid-4">
                        <div class="meta-tile"><span>Date</span><strong id="prog-date">-</strong></div>
                        <div class="meta-tile"><span>Class</span><strong id="prog-class">-</strong></div>
                        <div class="meta-tile"><span>Quota</span><strong id="prog-quota">-</strong></div>
                        <div class="meta-tile"><span>Passengers</span><strong id="prog-pax-count">0</strong></div>
                    </div>
                </div>

                <div class="card">
                    <h3 class="card-title">Passengers Included</h3>
                    <div id="prog-passenger-cards" class="stack-sm"></div>
                </div>

                <div class="card">
                    <h3 class="card-title">Train Availability & Selection</h3>
                    <div id="prog-trains-preview" class="stack-sm">
                        <p class="muted">Checking MongoDB train inventory...</p>
                    </div>
                </div>
            </div>

            <div class="card progress-card">
                <div class="progress-header">
                    <div>
                        <h2>Live Automated Booking</h2>
                        <p class="muted">Real-time 10-step status from Spring Boot & MongoDB</p>
                    </div>
                    <span id="progress-ref-badge" class="badge badge-processing">PROCESSING</span>
                </div>
                <div class="overall-bar-track">
                    <div id="overall-progress-bar" class="overall-bar-fill" style="width: 5%;"></div>
                </div>
                <div id="progress-steps-list" class="steps-timeline"></div>
                <div id="progress-error-box" class="alert-error hidden"></div>
                <div id="progress-actions" class="form-actions hidden">
                    <button class="btn btn-accent btn-lg" onclick="viewCurrentConfirmation()">View Digital Ticket</button>
                    <button class="btn btn-outline" onclick="showView('home')">Back to Dashboard</button>
                </div>
            </div>
        </div>
    </section>

    <!-- DIGITAL TICKET CONFIRMATION PAGE -->
    <section id="view-confirmation" class="view">
        <div class="ticket-shell">
            <div class="demo-ticket-warning">DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.</div>
            <div class="ticket-top">
                <div>
                    <span class="ticket-eyebrow">BharatRail Connect â€¢ Electronic Reservation Slip (Demo)</span>
                    <h2 id="conf-ref">-</h2>
                </div>
                <span id="conf-status" class="badge badge-confirmed">CONFIRMED</span>
            </div>

            <div class="ticket-route-strip">
                <div>
                    <span class="muted">Boarding</span>
                    <strong id="conf-from">-</strong>
                </div>
                <div class="ticket-arrow">â”â” ðŸš† â”â”â–¶</div>
                <div>
                    <span class="muted">Destination</span>
                    <strong id="conf-to">-</strong>
                </div>
            </div>

            <div id="conf-details" class="details-grid"></div>

            <div class="ticket-divider"></div>

            <h3>Passenger & Berth Allocation</h3>
            <div id="conf-passengers" class="table-wrap"></div>

            <div class="two-col">
                <div class="sub-panel">
                    <h4>Demo Payment Status</h4>
                    <div id="conf-payment" class="stack-sm"></div>
                </div>
                <div class="sub-panel">
                    <h4>Notification Status</h4>
                    <div id="conf-notifications" class="stack-sm"></div>
                </div>
            </div>

            <div class="form-actions" style="margin-top: 20px;">
                <a id="conf-pdf-link" class="btn btn-accent btn-lg" target="_blank">Download PDF Ticket</a>
                <button class="btn btn-primary" onclick="showView('bookings')">My Bookings</button>
                <button class="btn btn-outline" onclick="showView('home')">Dashboard</button>
            </div>
        </div>
    </section>

    <!-- MY BOOKINGS / BOOKING HISTORY PAGE -->
    <section id="view-bookings" class="view">
        <div class="section-header">
            <div>
                <h2>My Bookings & History</h2>
                <p class="muted">Actual reservation records loaded from MongoDB (railway_db.bookings)</p>
            </div>
            <button class="btn btn-outline" onclick="showView('home')">Dashboard</button>
        </div>
        <div id="bookings-history-list" class="stack"></div>
    </section>

    <!-- PASSENGER PROFILES PAGE -->
    <section id="view-passenger-mgmt" class="view">
        <div class="section-header">
            <div>
                <h2>Saved Passenger Profiles</h2>
                <p class="muted">Stored in MongoDB (railway_db.passengers) â€¢ Terminal input remains the primary booking method</p>
            </div>
            <button class="btn btn-primary" onclick="openPassengerModal()">+ Add Profile</button>
        </div>
        <div class="card">
            <input type="text" id="mgmt-pax-search" class="search-input" placeholder="Search saved passengers by name..." oninput="loadPassengerManagement()">
            <div id="mgmt-passenger-list" class="passenger-grid"></div>
        </div>
    </section>
</main>

<!-- Passenger Add/Edit Modal -->
<div id="passenger-modal" class="modal hidden">
    <div class="modal-content">
        <div class="modal-header">
            <h3 id="modal-title">Add Passenger Profile</h3>
            <button class="btn-close" onclick="closePassengerModal()">Ã—</button>
        </div>
        <form id="passenger-form" onsubmit="savePassengerModal(event)">
            <input type="hidden" id="pax-id">
            <div class="form-group">
                <label>Full Name</label>
                <input id="pax-name" required placeholder="e.g. Rajesh Kumar">
            </div>
            <div class="form-grid-2">
                <div class="form-group">
                    <label>Age</label>
                    <input id="pax-age" type="number" min="1" max="120" required>
                </div>
                <div class="form-group">
                    <label>Gender</label>
                    <select id="pax-gender">
                        <option value="MALE">MALE</option>
                        <option value="FEMALE">FEMALE</option>
                        <option value="OTHER">OTHER</option>
                    </select>
                </div>
            </div>
            <div class="form-grid-2">
                <div class="form-group">
                    <label>Berth Preference</label>
                    <select id="pax-berth">
                        <option value="LOWER">LOWER</option>
                        <option value="MIDDLE">MIDDLE</option>
                        <option value="UPPER">UPPER</option>
                        <option value="SIDE_LOWER">SIDE_LOWER</option>
                        <option value="SIDE_UPPER">SIDE_UPPER</option>
                        <option value="NO_PREFERENCE">NO_PREFERENCE</option>
                    </select>
                </div>
                <div class="form-group">
                    <label>Relationship / Label</label>
                    <input id="pax-rel" placeholder="e.g. Father, Mother, Friend, Self">
                </div>
            </div>
            <div class="form-group">
                <label>Optional Contact Info (Protected)</label>
                <input id="pax-contact" placeholder="Optional phone or email">
            </div>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">Save Profile</button>
                <button type="button" class="btn btn-outline" onclick="closePassengerModal()">Cancel</button>
            </div>
        </form>
    </div>
</div>

<script src="/js/app.js"></script>
</body>
</html>

```

---
## src\main\resources\static\js\app.js
```javascript
const DEMO_USER_ID = 'demo-user';

const state = {
    trains: [],
    passengers: [],
    bookings: [],
    activeSession: null,
    currentBookingId: null,
    progressTimer: null
};

document.addEventListener('DOMContentLoaded', async () => {
    document.getElementById('today-date').textContent = new Date().toLocaleDateString('en-IN', {
        weekday: 'short', day: '2-digit', month: 'short', year: 'numeric'
    });

    await refreshDashboard();

    const sessionId = new URLSearchParams(window.location.search).get('sessionId');
    if (sessionId) {
        await loadAndStartTerminalSession(sessionId);
    } else {
        await loadLatestTerminalSessionIntoHome();
    }
});

async function api(url, options = {}) {
    const res = await fetch(url, {
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
        ...options
    });
    if (res.status === 204) return null;
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;
    if (!res.ok) {
        throw new Error((data && (data.message || data.error)) || 'Request failed');
    }
    return data;
}

function toast(message, isError = false) {
    const container = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = 'toast' + (isError ? ' error' : '');
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 3500);
}

function showView(viewName) {
    document.querySelectorAll('.view').forEach(v => v.classList.remove('active'));
    const target = document.getElementById('view-' + viewName);
    if (target) target.classList.add('active');

    document.querySelectorAll('.nav-btn').forEach(btn => {
        btn.classList.toggle('active', btn.dataset.view === viewName);
    });

    if (viewName === 'home') refreshDashboard();
    if (viewName === 'trains') loadTrainResultsPage();
    if (viewName === 'passenger-mgmt') loadPassengerManagement();
    if (viewName === 'bookings') loadBookingHistory();
}

function toggleNotificationDrawer() {
    document.getElementById('notif-dropdown').classList.toggle('hidden');
}

async function refreshDashboard() {
    try {
        const [wallet, passengers, trains, bookings] = await Promise.all([
            api(`/api/wallet/${DEMO_USER_ID}`),
            api('/api/passengers'),
            api('/api/trains'),
            api(`/api/bookings/user/${DEMO_USER_ID}`)
        ]);
        state.passengers = passengers || [];
        state.trains = trains || [];
        state.bookings = bookings || [];

        document.getElementById('wallet-balance').textContent =
            `â‚¹${Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`;

        const total = state.bookings.length;
        const success = state.bookings.filter(b => b.status === 'CONFIRMED').length;
        const failed = state.bookings.filter(b => b.status === 'FAILED').length;

        document.getElementById('stat-total-bookings').textContent = total;
        document.getElementById('stat-success-bookings').textContent = success;
        document.getElementById('stat-failed-bookings').textContent = failed;
        document.getElementById('stat-passengers').textContent = state.passengers.length;

        renderRecentBookingCard();
        await refreshNotificationBell();
    } catch (err) {
        console.error(err);
    }
}

function renderRecentBookingCard() {
    const el = document.getElementById('recent-booking-card');
    if (!state.bookings.length) {
        el.innerHTML = `<p class="muted">No demo bookings yet. Enter details in your terminal to start automated booking.</p>`;
        return;
    }
    const latest = state.bookings[0];
    const badgeCls = latest.status === 'CONFIRMED' ? 'badge-confirmed'
        : (latest.status === 'PROCESSING' ? 'badge-processing' : 'badge-cancelled');
    el.innerHTML = `
        <div class="pax-item" style="flex-direction:column; align-items:stretch;">
            <div class="card-header-row" style="margin-bottom:6px;">
                <strong>${escapeHtml(latest.bookingReference)}</strong>
                <span class="badge ${badgeCls}">${latest.status}</span>
            </div>
            <div style="font-weight:600; color:var(--navy);">${escapeHtml(latest.trainNumber || '-')} ${escapeHtml(latest.trainName || '')}</div>
            <div class="muted">${escapeHtml(latest.source)} â†’ ${escapeHtml(latest.destination)} â€¢ ${escapeHtml(latest.journeyDate)}</div>
            <div class="card-header-row" style="margin:10px 0 0; align-items:center;">
                <strong>â‚¹${Number(latest.totalFare || 0).toFixed(2)}</strong>
                <button class="btn btn-sm btn-primary" onclick="openConfirmation('${latest.id}')">View Ticket</button>
            </div>
        </div>
    `;
}

async function refreshNotificationBell() {
    if (!state.bookings.length) {
        document.getElementById('notif-count-badge').textContent = '0';
        return;
    }
    try {
        const latestBooking = state.bookings[0];
        const notifs = await api(`/api/notifications/${latestBooking.id}`);
        document.getElementById('notif-count-badge').textContent = (notifs || []).length;
        const listEl = document.getElementById('notif-dropdown-list');
        listEl.innerHTML = (notifs && notifs.length)
            ? notifs.map(n => `
                <div class="notif-item">
                    <strong>${n.channel} â€¢ ${n.event}</strong> (${n.status})
                    <div class="muted">${escapeHtml(n.message)}</div>
                </div>
            `).join('')
            : '<p class="muted">No notifications recorded.</p>';
    } catch (e) {
        console.error(e);
    }
}

async function loadLatestTerminalSessionIntoHome() {
    try {
        const session = await api('/api/terminal-sessions/latest');
        if (session && session.bookingRequest) {
            state.activeSession = session;
            populateHomeFromSession(session);
        }
    } catch (e) {
        // No terminal session yet
    }
}

function populateHomeFromSession(session) {
    const req = session.bookingRequest;
    document.getElementById('home-session-badge').textContent = session.sessionId;
    document.getElementById('disp-from').textContent = req.source;
    document.getElementById('disp-to').textContent = req.destination;
    document.getElementById('disp-date').textContent = req.journeyDate;
    document.getElementById('disp-class').textContent = req.travelClass;
    document.getElementById('disp-quota').textContent = req.quota;
    document.getElementById('disp-pax-count').textContent = (req.passengers || []).length;

    const paxContainer = document.getElementById('home-passenger-cards');
    paxContainer.innerHTML = (req.passengers || []).map((p, idx) => `
        <div class="pax-card">
            <div class="card-header-row" style="margin-bottom:6px;">
                <strong>${idx + 1}. ${escapeHtml(p.fullName)}</strong>
                <span class="rel-pill">${escapeHtml(p.relationship || 'Terminal')}</span>
            </div>
            <div class="muted">Age: ${p.age} â€¢ ${p.gender} â€¢ Berth: ${p.berthPreference}</div>
        </div>
    `).join('');
}

async function loadAndStartTerminalSession(sessionId) {
    try {
        const session = await api(`/api/terminal-sessions/${encodeURIComponent(sessionId)}`);
        state.activeSession = session;
        populateHomeFromSession(session);

        const req = session.bookingRequest;
        document.getElementById('prog-session-id').textContent = session.sessionId;
        document.getElementById('prog-from').textContent = req.source;
        document.getElementById('prog-to').textContent = req.destination;
        document.getElementById('prog-date').textContent = req.journeyDate;
        document.getElementById('prog-class').textContent = req.travelClass;
        document.getElementById('prog-quota').textContent = req.quota;
        document.getElementById('prog-pax-count').textContent = (req.passengers || []).length;

        if (session.selectedTrainNumber) {
            document.getElementById('prog-trains-preview').innerHTML = `
                <div class="pax-item" style="border:2px solid var(--royal); background:#eff6ff;">
                    <div>
                        <strong>${escapeHtml(session.selectedTrainNumber)} ${escapeHtml(session.selectedTrainName || '')}</strong>
                        <span class="auto-selected-pill">TERMINAL SELECTED</span>
                        <div class="muted">${escapeHtml(session.departureTime || '')} â†’ ${escapeHtml(session.arrivalTime || '')} (${escapeHtml(session.duration || '')})</div>
                        <div class="muted">${escapeHtml(session.dataSource || '')}</div>
                    </div>
                </div>
            `;
        }

        document.getElementById('prog-passenger-cards').innerHTML = (req.passengers || []).map((p, idx) => `
            <div class="pax-item">
                <div>
                    <strong>${idx + 1}. ${escapeHtml(p.fullName)}</strong>
                    <div class="muted">${p.age} yrs â€¢ ${p.gender} â€¢ ${p.berthPreference}</div>
                </div>
                <span class="rel-pill">${escapeHtml(p.relationship || 'Selected')}</span>
            </div>
        `).join('');

        await loadProgressTrainsPreview(req);

        document.getElementById('progress-error-box').classList.add('hidden');
        document.getElementById('progress-actions').classList.add('hidden');
        showView('progress');

        // Brief pause so user sees the terminal-populated journey & passengers before steps advance
        await new Promise(resolve => setTimeout(resolve, 900));

        const booking = await api(`/api/terminal-sessions/${encodeURIComponent(sessionId)}/start`, {
            method: 'POST'
        });
        state.currentBookingId = booking.id;
        pollBookingProgress(booking.id);
    } catch (err) {
        toast('Failed to load terminal session: ' + err.message, true);
    }
}

async function loadProgressTrainsPreview(req, selectedTrainId = null) {
    try {
        const trains = await api('/api/trains/search', {
            method: 'POST',
            body: JSON.stringify({
                source: req.source,
                destination: req.destination,
                journeyDate: req.journeyDate,
                travelClass: req.travelClass,
                quota: req.quota,
                passengerCount: (req.passengers || []).length || 1
            })
        });
        const previewEl = document.getElementById('prog-trains-preview');
        if (!trains || !trains.length) {
            previewEl.innerHTML = `<p class="muted">No matching trains found on ${escapeHtml(req.source)} â†’ ${escapeHtml(req.destination)}.</p>`;
            return;
        }
        const highlightId = selectedTrainId || req.preferredTrainId || trains[0].id;
        previewEl.innerHTML = trains.map(t => {
            const isSel = t.id === highlightId;
            const seats = t.seatsByClass[req.travelClass] ?? 0;
            const fare = t.fareByClass[req.travelClass] ?? 0;
            return `
                <div class="pax-item" style="${isSel ? 'border:2px solid var(--royal); background:#eff6ff;' : ''}">
                    <div>
                        <strong>${t.trainNumber} ${escapeHtml(t.trainName)}</strong>
                        ${isSel ? '<span class="auto-selected-pill">SELECTED</span>' : ''}
                        <div class="muted">${t.departureTime} â†’ ${t.arrivalTime} (${t.duration}) â€¢ ${seats <= 0 ? 'FULL' : seats + ' seats'}</div>
                    </div>
                    <strong>â‚¹${fare}</strong>
                </div>
            `;
        }).join('');
    } catch (e) {
        console.error(e);
    }
}

function pollBookingProgress(bookingId) {
    if (state.progressTimer) clearInterval(state.progressTimer);
    const fetchAndRender = async () => {
        try {
            const prog = await api(`/api/bookings/${bookingId}/progress`);
            const badge = document.getElementById('progress-ref-badge');
            badge.textContent = `${prog.bookingReference} â€¢ ${prog.status}`;
            badge.className = 'badge ' + (
                prog.status === 'CONFIRMED' ? 'badge-confirmed' :
                prog.status === 'FAILED' ? 'badge-failed' : 'badge-processing'
            );

            const steps = prog.steps || [];
            const completedCount = steps.filter(s => s.status === 'COMPLETED').length;
            const pct = steps.length ? Math.max(5, Math.round((completedCount / steps.length) * 100)) : 5;
            document.getElementById('overall-progress-bar').style.width = pct + '%';

            document.getElementById('progress-steps-list').innerHTML = steps.map(s => `
                <div class="step-row ${s.status}">
                    <div class="step-dot">${s.status === 'COMPLETED' ? 'âœ“' : (s.status === 'FAILED' ? '!' : (s.status === 'IN_PROGRESS' ? 'â†»' : s.stepNumber))}</div>
                    <div>
                        <strong>${s.stepNumber}. ${escapeHtml(s.label)}</strong>
                        <div class="muted">${escapeHtml(s.detail || '')}</div>
                    </div>
                </div>
            `).join('');

            if (prog.status === 'CONFIRMED' || prog.status === 'FAILED') {
                clearInterval(state.progressTimer);
                state.progressTimer = null;
                await refreshDashboard();
                const fullBooking = await api(`/api/bookings/${bookingId}`);
                if (state.activeSession && state.activeSession.bookingRequest) {
                    await loadProgressTrainsPreview(state.activeSession.bookingRequest, fullBooking.trainId);
                }
                if (prog.status === 'FAILED') {
                    const errBox = document.getElementById('progress-error-box');
                    errBox.textContent = 'Booking Failed: ' + prog.failureReason;
                    errBox.classList.remove('hidden');
                }
                document.getElementById('progress-actions').classList.remove('hidden');
            }
        } catch (err) {
            clearInterval(state.progressTimer);
        }
    };
    fetchAndRender();
    state.progressTimer = setInterval(fetchAndRender, 400);
}

async function viewCurrentConfirmation() {
    if (state.currentBookingId) {
        await openConfirmation(state.currentBookingId);
    }
}

async function openConfirmation(bookingId) {
    try {
        const [b, transactions, notifications] = await Promise.all([
            api(`/api/bookings/${bookingId}`),
            api(`/api/transactions/${bookingId}`),
            api(`/api/notifications/${bookingId}`)
        ]);
        document.getElementById('conf-ref').textContent = b.bookingReference;
        const st = document.getElementById('conf-status');
        st.textContent = b.status;
        st.className = 'badge ' + (b.status === 'CONFIRMED' ? 'badge-confirmed' : 'badge-cancelled');

        document.getElementById('conf-from').textContent = b.source;
        document.getElementById('conf-to').textContent = b.destination;

        document.getElementById('conf-details').innerHTML = `
            <div class="detail-box"><span>Train</span><strong>${b.trainNumber || '-'} ${escapeHtml(b.trainName || '')}</strong></div>
            <div class="detail-box"><span>Journey Date</span><strong>${b.journeyDate}</strong></div>
            <div class="detail-box"><span>Class / Quota</span><strong>${b.travelClass} / ${b.quota}</strong></div>
            <div class="detail-box"><span>Total Demo Fare</span><strong>â‚¹${Number(b.totalFare).toFixed(2)}</strong></div>
            <div class="detail-box"><span>Booking Status</span><strong>${b.status}</strong></div>
            <div class="detail-box"><span>Passengers</span><strong>${(b.passengers || []).length}</strong></div>
        `;

        document.getElementById('conf-passengers').innerHTML = `
            <table>
                <thead><tr><th>#</th><th>Name</th><th>Age</th><th>Gender</th><th>Berth / Seat</th></tr></thead>
                <tbody>
                    ${(b.passengers || []).map((p, i) => `
                        <tr>
                            <td>${i + 1}</td>
                            <td>${escapeHtml(p.fullName)}</td>
                            <td>${p.age}</td>
                            <td>${p.gender}</td>
                            <td>${p.assignedCoachSeat || '-'} (${p.berthPreference})</td>
                        </tr>
                    `).join('')}
                </tbody>
            </table>
        `;

        document.getElementById('conf-payment').innerHTML = (transactions && transactions.length)
            ? transactions.map(tx => `
                <div class="pax-item">
                    <div><strong>${tx.type}</strong><div class="muted">${escapeHtml(tx.description)}</div></div>
                    <span class="badge ${tx.status === 'SUCCESS' ? 'badge-confirmed' : 'badge-failed'}">â‚¹${tx.amount} â€¢ ${tx.status}</span>
                </div>
            `).join('')
            : '<p class="muted">No payment transactions recorded.</p>';

        document.getElementById('conf-notifications').innerHTML = (notifications && notifications.length)
            ? notifications.map(n => `
                <div class="pax-item">
                    <strong>${n.channel} (${n.event})</strong>
                    <span class="badge badge-processing">${n.status}</span>
                </div>
            `).join('')
            : '<p class="muted">No notification logs recorded.</p>';

        document.getElementById('conf-pdf-link').href = `/api/bookings/${b.id}/ticket`;
        showView('confirmation');
    } catch (err) {
        toast(err.message, true);
    }
}

async function loadTrainResultsPage() {
    try {
        let trains = [];
        let req = state.activeSession ? state.activeSession.bookingRequest : null;
        if (req) {
            trains = await api('/api/trains/search', {
                method: 'POST',
                body: JSON.stringify({
                    source: req.source,
                    destination: req.destination,
                    journeyDate: req.journeyDate,
                    travelClass: req.travelClass,
                    quota: req.quota,
                    passengerCount: (req.passengers || []).length || 1
                })
            });
            document.getElementById('train-search-summary').textContent =
                `${req.source} â†’ ${req.destination} | ${req.journeyDate} | Class: ${req.travelClass} | Quota: ${req.quota}`;
        } else {
            trains = await api('/api/trains');
            document.getElementById('train-search-summary').textContent = 'Showing all available demo trains in MongoDB';
        }
        renderTrainResults(trains, req);
    } catch (err) {
        toast(err.message, true);
    }
}

function renderTrainResults(trains, req) {
    const container = document.getElementById('train-results-list');
    if (!trains || !trains.length) {
        container.innerHTML = `<div class="card"><h3>No matching demo trains found</h3></div>`;
        return;
    }
    const highlightId = req && req.preferredTrainId ? req.preferredTrainId : null;
    const targetClass = req ? req.travelClass : null;
    const needed = req && req.passengers ? req.passengers.length : 1;

    container.innerHTML = trains.map(t => {
        const cls = (targetClass && t.fareByClass[targetClass]) ? targetClass : Object.keys(t.fareByClass)[0];
        const baseFare = t.fareByClass[cls] || 0;
        const seats = t.seatsByClass[cls] ?? 0;
        const isSel = highlightId && t.id === highlightId;

        let seatClass = 'seats-available';
        let seatText = `AVAILABLE (${seats} seats)`;
        if (seats <= 0) {
            seatClass = 'seats-full';
            seatText = 'FULL (0 seats)';
        } else if (seats < needed) {
            seatClass = 'seats-limited';
            seatText = `LIMITED (${seats} left, need ${needed})`;
        }

        const classPills = Object.keys(t.fareByClass).map(c => {
            const cSeats = t.seatsByClass[c] ?? 0;
            const cFare = t.fareByClass[c] ?? 0;
            return `<span class="class-pill ${cSeats <= 0 ? 'full' : ''}">${c}: â‚¹${cFare} â€¢ ${cSeats <= 0 ? 'FULL' : cSeats + ' seats'}</span>`;
        }).join('');

        return `
            <div class="train-card ${isSel ? 'selected-train' : ''}">
                <div>
                    <div class="train-title">
                        <span class="train-num">${t.trainNumber}</span>${escapeHtml(t.trainName)}
                        ${isSel ? '<span class="auto-selected-pill">AUTO-SELECTED</span>' : ''}
                    </div>
                    <p class="muted">${escapeHtml(t.source)} â†’ ${escapeHtml(t.destination)}</p>
                    <div class="train-times">
                        <span>Dep: ${t.departureTime}</span>
                        <span class="train-duration">${t.duration}</span>
                        <span>Arr: ${t.arrivalTime}</span>
                    </div>
                    <div class="class-pills">${classPills}</div>
                </div>
                <div class="train-right">
                    <div class="fare-tag">â‚¹${baseFare.toFixed(0)} <small class="muted">(${cls})</small></div>
                    <div class="seats-tag ${seatClass}">${seatText}</div>
                </div>
            </div>
        `;
    }).join('');
}

async function loadBookingHistory() {
    try {
        const bookings = await api(`/api/bookings/user/${DEMO_USER_ID}`);
        state.bookings = bookings || [];
        const container = document.getElementById('bookings-history-list');
        if (!state.bookings.length) {
            container.innerHTML = `<div class="card"><p class="muted">No demo bookings yet. Enter booking details in your terminal to create one.</p></div>`;
            return;
        }
        container.innerHTML = state.bookings.map(b => `
            <div class="train-card">
                <div>
                    <div class="train-title">
                        <span class="train-num">${b.bookingReference}</span>
                        ${b.trainNumber || ''} ${escapeHtml(b.trainName || 'Pending Train')}
                    </div>
                    <p class="muted">${escapeHtml(b.source)} â†’ ${escapeHtml(b.destination)} â€¢ ${b.journeyDate} â€¢ ${b.travelClass} (${(b.passengers || []).length} pax)</p>
                </div>
                <div class="train-right">
                    <span class="badge ${b.status === 'CONFIRMED' ? 'badge-confirmed' : (b.status === 'PROCESSING' ? 'badge-processing' : 'badge-cancelled')}">${b.status}</span>
                    <strong>â‚¹${Number(b.totalFare).toFixed(2)}</strong>
                    <div class="btn-group">
                        <button class="btn btn-sm btn-primary" onclick="openConfirmation('${b.id}')">View Ticket</button>
                        ${b.status === 'CONFIRMED' ? `<button class="btn btn-sm btn-danger" onclick="cancelDemoBooking('${b.id}')">Cancel Demo Booking</button>` : ''}
                    </div>
                </div>
            </div>
        `).join('');
    } catch (err) {
        toast(err.message, true);
    }
}

async function cancelDemoBooking(bookingId) {
    try {
        await api(`/api/bookings/${bookingId}/cancel`, { method: 'POST' });
        toast('Demo booking cancelled. Seats restored & wallet refunded.');
        await Promise.all([loadBookingHistory(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

async function loadPassengerManagement() {
    try {
        const search = document.getElementById('mgmt-pax-search').value || '';
        const list = await api('/api/passengers' + (search ? `?search=${encodeURIComponent(search)}` : ''));
        state.passengers = list || [];
        const container = document.getElementById('mgmt-passenger-list');
        if (!state.passengers.length) {
            container.innerHTML = `<p class="muted">No passenger profiles found.</p>`;
            return;
        }
        container.innerHTML = state.passengers.map(p => `
            <div class="pax-card">
                <div class="card-header-row" style="margin-bottom:6px;">
                    <strong>${escapeHtml(p.fullName)}</strong>
                    <span class="rel-pill">${escapeHtml(p.relationship || 'Profile')}</span>
                </div>
                <p class="muted">Age: ${p.age} â€¢ ${p.gender}<br>Berth: ${p.berthPreference}</p>
                <div class="btn-group">
                    <button class="btn btn-sm btn-outline" onclick="openPassengerModal('${p.id}')">Edit</button>
                    <button class="btn btn-sm btn-danger" onclick="deletePassenger('${p.id}')">Delete</button>
                </div>
            </div>
        `).join('');
    } catch (err) {
        toast(err.message, true);
    }
}

function openPassengerModal(id = null) {
    document.getElementById('passenger-form').reset();
    document.getElementById('pax-id').value = id || '';
    document.getElementById('modal-title').textContent = id ? 'Edit Passenger Profile' : 'Add Passenger Profile';
    if (id) {
        const p = state.passengers.find(x => x.id === id);
        if (p) {
            document.getElementById('pax-name').value = p.fullName;
            document.getElementById('pax-age').value = p.age;
            document.getElementById('pax-gender').value = p.gender;
            document.getElementById('pax-berth').value = p.berthPreference;
            document.getElementById('pax-rel').value = p.relationship || '';
            document.getElementById('pax-contact').value = p.contactInfo || '';
        }
    }
    document.getElementById('passenger-modal').classList.remove('hidden');
}

function closePassengerModal() {
    document.getElementById('passenger-modal').classList.add('hidden');
}

async function savePassengerModal(e) {
    e.preventDefault();
    const id = document.getElementById('pax-id').value;
    const payload = {
        fullName: document.getElementById('pax-name').value.trim(),
        age: parseInt(document.getElementById('pax-age').value, 10),
        gender: document.getElementById('pax-gender').value,
        berthPreference: document.getElementById('pax-berth').value,
        relationship: document.getElementById('pax-rel').value.trim() || 'Other',
        contactInfo: document.getElementById('pax-contact').value.trim()
    };

    try {
        if (id) {
            await api(`/api/passengers/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
            toast('Passenger profile updated.');
        } else {
            await api('/api/passengers', { method: 'POST', body: JSON.stringify(payload) });
            toast('Passenger profile saved to MongoDB.');
        }
        closePassengerModal();
        await Promise.all([loadPassengerManagement(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

async function deletePassenger(id) {
    try {
        await api(`/api/passengers/${id}`, { method: 'DELETE' });
        toast('Passenger profile deleted.');
        await Promise.all([loadPassengerManagement(), refreshDashboard()]);
    } catch (err) {
        toast(err.message, true);
    }
}

function escapeHtml(str) {
    return String(str || '').replace(/[&<>"']/g, s => ({
        '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[s]));
}

```
