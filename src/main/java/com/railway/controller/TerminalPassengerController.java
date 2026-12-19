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
