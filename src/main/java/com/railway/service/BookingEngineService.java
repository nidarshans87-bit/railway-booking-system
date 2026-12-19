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
