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
