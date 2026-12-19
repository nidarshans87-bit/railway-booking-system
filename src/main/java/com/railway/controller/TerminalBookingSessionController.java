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
