package com.railway;

import com.railway.dto.BookingRequest;
import com.railway.dto.TrainSearchRequest;
import com.railway.exception.BusinessException;
import com.railway.model.Booking;
import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.model.Wallet;
import com.railway.repository.BookingRepository;
import com.railway.repository.NotificationRepository;
import com.railway.repository.PassengerRepository;
import com.railway.repository.TrainRepository;
import com.railway.repository.TransactionRepository;
import com.railway.repository.WalletRepository;
import com.railway.service.BookingEngineService;
import com.railway.service.PassengerService;
import com.railway.service.PdfTicketService;
import com.railway.service.RailwayInfoService;
import com.railway.service.TerminalBookingSessionService;
import com.railway.service.TrainService;
import com.railway.service.WalletService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.data.mongodb.uri=${TEST_MONGODB_URI:mongodb://localhost:27017/railway_db_test}",
        "app.terminal.enabled=false"
})
class BookingEngineIntegrationTest {

    @Autowired
    private TrainRepository trainRepository;
    @Autowired
    private PassengerRepository passengerRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private WalletRepository walletRepository;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private TrainService trainService;
    @Autowired
    private PassengerService passengerService;
    @Autowired
    private WalletService walletService;
    @Autowired
    private BookingEngineService bookingEngineService;
    @Autowired
    private PdfTicketService pdfTicketService;
    @Autowired
    private TerminalBookingSessionService terminalBookingSessionService;
    @Autowired
    private RailwayInfoService railwayInfoService;

    private Train cheapTrain;
    private Train expensiveTrain;
    private Passenger pax1;
    private Passenger pax2;

    @BeforeEach
    void setUp() {
        bookingRepository.deleteAll();
        transactionRepository.deleteAll();
        notificationRepository.deleteAll();
        walletRepository.deleteAll();
        trainRepository.deleteAll();
        passengerRepository.deleteAll();

        cheapTrain = trainRepository.save(new Train(
                "12138", "Punjab Mail Express", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                "05:10", "07:35", "26h 25m",
                Map.of("3A", 1000.0, "2A", 1800.0),
                Map.of("3A", 5, "2A", 2),
                List.of("GENERAL", "TATKAL", "SENIOR_CITIZEN")));

        expensiveTrain = trainRepository.save(new Train(
                "12952", "Mumbai Rajdhani", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                "16:55", "08:35", "15h 40m",
                Map.of("3A", 1500.0, "2A", 2400.0),
                Map.of("3A", 10, "2A", 4),
                List.of("GENERAL", "TATKAL")));

        pax1 = passengerService.createPassenger(new Passenger("Self User", 24, "MALE", "LOWER", null, "Self"));
        pax2 = passengerService.createPassenger(new Passenger("Mother User", 52, "FEMALE", "LOWER", null, "Mother"));
        walletRepository.save(new Wallet("test-user", 5000.0));
    }

    @Test
    void testSearchTrainsAndSelectSuitableLowestFare() {
        TrainSearchRequest req = new TrainSearchRequest();
        req.setSource("New Delhi");
        req.setDestination("Mumbai");
        req.setJourneyDate("2026-12-20");
        req.setTravelClass("3A");
        req.setQuota("GENERAL");
        req.setPassengerCount(2);

        List<Train> found = trainService.searchTrains(req);
        assertEquals(2, found.size());
        assertEquals("12138", found.get(0).getTrainNumber());

        Optional<Train> best = trainService.findBestSuitableTrain("New Delhi", "Mumbai", "3A", "GENERAL", 2, null);
        assertTrue(best.isPresent());
        assertEquals("12138", best.get().getTrainNumber());
    }

    @Test
    void testFareCalculation() {
        double genFare = trainService.calculateTotalFare(cheapTrain, "3A", "GENERAL", 2);
        assertEquals(2000.0, genFare);

        double tatkalFare = trainService.calculateTotalFare(cheapTrain, "3A", "TATKAL", 2);
        assertEquals(2500.0, tatkalFare);

        double seniorFare = trainService.calculateTotalFare(cheapTrain, "3A", "SENIOR_CITIZEN", 2);
        assertEquals(1600.0, seniorFare);
    }

    @Test
    void testSuccessfulBookingUpdatesSeatsAndWalletAndGeneratesPdf() {
        BookingRequest req = buildBookingRequest("idem-success-1", "3A", List.of(pax1, pax2));
        Booking result = bookingEngineService.executeBookingSync(req);

        assertEquals(Booking.BookingStatus.CONFIRMED, result.getStatus());
        assertEquals("12138", result.getTrainNumber());
        assertEquals(2000.0, result.getTotalFare());

        Train updatedTrain = trainRepository.findById(cheapTrain.getId()).orElseThrow();
        assertEquals(3, updatedTrain.getSeatsByClass().get("3A"));

        Wallet updatedWallet = walletService.getOrCreateWallet("test-user");
        assertEquals(3000.0, updatedWallet.getBalance());

        byte[] pdf = pdfTicketService.generateTicketPdf(result);
        assertNotNull(pdf);
        assertTrue(pdf.length > 500);
    }

    @Test
    void testInsufficientSeatsFailsGracefully() {
        // 2A on cheapTrain has 2 seats, expensiveTrain has 4 seats -> requesting 10
        // seats fails
        List<Passenger> tenPax = List.of(pax1, pax2, pax1, pax2, pax1, pax2, pax1, pax2, pax1, pax2);
        BookingRequest req = buildBookingRequest("idem-seats-fail", "2A", tenPax);
        Booking result = bookingEngineService.executeBookingSync(req);

        assertEquals(Booking.BookingStatus.FAILED, result.getStatus());
        assertTrue(result.getFailureReason().toLowerCase().contains("insufficient seats"));
        assertEquals(5000.0, walletService.getOrCreateWallet("test-user").getBalance());
    }

    @Test
    void testInsufficientWalletBalanceFailsWithoutDebitingOrChangingSeats() {
        walletRepository.save(new Wallet("poor-user", 500.0));
        BookingRequest req = buildBookingRequest("idem-wallet-fail", "3A", List.of(pax1, pax2));
        req.setUserId("poor-user");

        Booking result = bookingEngineService.executeBookingSync(req);

        assertEquals(Booking.BookingStatus.FAILED, result.getStatus());
        assertTrue(result.getFailureReason().toLowerCase().contains("insufficient demo wallet"));
        assertEquals(500.0, walletService.getOrCreateWallet("poor-user").getBalance());
        assertEquals(5, trainRepository.findById(cheapTrain.getId()).orElseThrow().getSeatsByClass().get("3A"));
    }

    @Test
    void testDuplicateBookingPreventionViaIdempotencyKey() {
        BookingRequest req = buildBookingRequest("idem-dup-key", "3A", List.of(pax1));
        Booking first = bookingEngineService.executeBookingSync(req);
        Booking second = bookingEngineService.executeBookingSync(req);

        assertEquals(first.getId(), second.getId());
        assertEquals(4000.0, walletService.getOrCreateWallet("test-user").getBalance());
        assertEquals(4, trainRepository.findById(cheapTrain.getId()).orElseThrow().getSeatsByClass().get("3A"));
    }

    @Test
    void testCancellationRestoresSeatsAndPreventsDuplicateRefunds() {
        BookingRequest req = buildBookingRequest("idem-cancel-1", "3A", List.of(pax1, pax2));
        Booking confirmed = bookingEngineService.executeBookingSync(req);
        assertEquals(Booking.BookingStatus.CONFIRMED, confirmed.getStatus());
        assertEquals(3000.0, walletService.getOrCreateWallet("test-user").getBalance());
        assertEquals(3, trainRepository.findById(cheapTrain.getId()).orElseThrow().getSeatsByClass().get("3A"));

        Booking cancelled = bookingEngineService.cancelBooking(confirmed.getId());
        assertEquals(Booking.BookingStatus.CANCELLED, cancelled.getStatus());
        assertEquals(5000.0, walletService.getOrCreateWallet("test-user").getBalance());
        assertEquals(5, trainRepository.findById(cheapTrain.getId()).orElseThrow().getSeatsByClass().get("3A"));

        // Duplicate cancellation must fail and not refund again
        assertThrows(BusinessException.class, () -> bookingEngineService.cancelBooking(confirmed.getId()));
        assertEquals(5000.0, walletService.getOrCreateWallet("test-user").getBalance());
    }

    @Test
    void testTerminalBookingSessionCreateRetrieveAndStart() throws Exception {
        BookingRequest req = buildBookingRequest("idem-term-session", "3A", List.of(pax1, pax2));
        TerminalBookingSessionService.TerminalBookingSession session = terminalBookingSessionService.createSession(req);
        assertNotNull(session.getSessionId());
        assertEquals("READY", session.getStatus());

        TerminalBookingSessionService.TerminalBookingSession fetched = terminalBookingSessionService
                .getSession(session.getSessionId());
        assertEquals(2, fetched.getBookingRequest().getPassengers().size());

        Booking started = terminalBookingSessionService.startSessionBooking(session.getSessionId());
        assertNotNull(started.getId());
        assertEquals("STARTED", terminalBookingSessionService.getSession(session.getSessionId()).getStatus());

        // Wait for async execution to finish
        for (int i = 0; i < 100; i++) {
            Booking latest = bookingEngineService.getBookingById(started.getId());
            if (latest.getStatus() == Booking.BookingStatus.CONFIRMED) {
                assertEquals(10, latest.getProgressSteps().size());
                assertEquals("Booking request received", latest.getProgressSteps().get(0).getLabel());
                return;
            }
            Thread.sleep(200);
        }
        fail("Terminal session async booking did not confirm in time");
    }

    @Test
    void testStationResolutionAndInvalidStationRejected() {
        var boarding = railwayInfoService.resolveStation("New Delhi");
        assertTrue(boarding.isPresent());
        assertEquals("NDLS", boarding.get().code());

        var dest = railwayInfoService.resolveStation("MMCT");
        assertTrue(dest.isPresent());
        assertEquals("Mumbai Central (MMCT)", dest.get().displayName());

        // Invalid station must NOT be silently replaced
        var invalid = railwayInfoService.resolveStation("INVALID_STATION_XYZ");
        assertTrue(invalid.isEmpty());

        var outcome = railwayInfoService.fetchTrains(boarding.get(), dest.get(), "22-12-2026", "3A", "GENERAL", 2);
        assertEquals(2, outcome.results().size());
        assertTrue(outcome.results().get(0).dataSource().contains("SAMPLE_DATA"));
    }

    private BookingRequest buildBookingRequest(String idempotencyKey, String travelClass, List<Passenger> passengers) {
        BookingRequest req = new BookingRequest();
        req.setUserId("test-user");
        req.setSource("New Delhi (NDLS)");
        req.setDestination("Mumbai Central (MMCT)");
        req.setJourneyDate("2026-12-20");
        req.setTravelClass(travelClass);
        req.setQuota("GENERAL");
        req.setIdempotencyKey(idempotencyKey);
        req.setPassengers(passengers.stream().map(p -> {
            BookingRequest.PassengerInput pi = new BookingRequest.PassengerInput();
            pi.setPassengerId(p.getId());
            pi.setFullName(p.getFullName());
            pi.setAge(p.getAge());
            pi.setGender(p.getGender());
            pi.setBerthPreference(p.getBerthPreference());
            return pi;
        }).toList());
        return req;
    }
}
