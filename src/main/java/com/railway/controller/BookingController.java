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
