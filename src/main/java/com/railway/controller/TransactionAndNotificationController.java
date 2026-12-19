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
