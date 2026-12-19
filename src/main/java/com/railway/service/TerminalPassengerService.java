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
