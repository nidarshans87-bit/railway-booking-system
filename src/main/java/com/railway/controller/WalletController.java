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
