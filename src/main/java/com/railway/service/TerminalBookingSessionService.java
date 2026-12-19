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
            System.out.println("\n[Step 1/5] Journey Route & Date — Available Stations:");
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
                System.out.printf("%nPage %d/%d — Enter train number (e.g. %s) or list # (1-%d), or 'n' for next page: ",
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
