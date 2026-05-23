package com.auction.service;

import com.auction.exception.AuctionStateException;
import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.*;
import com.auction.model.enums.AuctionStatus;
import com.auction.model.enums.PaymentMethod;
import com.auction.model.enums.PaymentStatus;
import com.auction.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class PaymentService {
    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);
    private final PaymentRepository paymentRepo;
    private final AuctionService auctionService;
    private final UserService userService;

    public PaymentService(PaymentRepository paymentRepo, AuctionService auctionService,
                          UserService userService) {
        this.paymentRepo = paymentRepo;
        this.auctionService = auctionService;
        this.userService = userService;
    }

    public Payment processPayment(Bidder bidder, long auctionId, PaymentMethod method)
            throws AuctionStateException, EntityNotFoundException, ValidationException {
        var auction = auctionService.findById(auctionId);
        if (auction.getStatus() != AuctionStatus.CLOSED && auction.getStatus() != AuctionStatus.SOLD) {
            throw new AuctionStateException("Licitatia nu este inchisa. Nu se poate plati.");
        }
        // verifica daca bidder-ul a castigat
        var winner = auction.determineWinner();
        if (winner.isEmpty() || winner.get().getId() != bidder.getId()) {
            throw new AuctionStateException("Nu ai castigat aceasta licitatie.");
        }
        // verifica daca s-a platit deja
        if (paymentRepo.findByAuctionId(auctionId).isPresent()) {
            throw new AuctionStateException("Aceasta licitatie a fost deja platita.");
        }
        BigDecimal amount = auction.getCurrentPrice();
        if (bidder.getBalance().compareTo(amount) < 0) {
            throw new ValidationException("Sold insuficient. Ai " + bidder.getBalance() + " RON, necesari " + amount + " RON.");
        }
        // scade din sold
        userService.updateBalance(bidder, bidder.getBalance().subtract(amount));
        var payment = new Payment(0, auctionId, bidder.getId(), amount, method, PaymentStatus.COMPLETED, LocalDateTime.now());
        paymentRepo.save(payment);
        auction.setStatus(AuctionStatus.SOLD);
        auctionService.save(auction);
        logger.info("Plata procesata: bidder={} auction={} amount={}", bidder.getId(), auctionId, amount);
        return payment;
    }

    public Optional<Payment> findByAuctionId(long auctionId) {
        return paymentRepo.findByAuctionId(auctionId);
    }

    public List<Payment> findAll() {
        return paymentRepo.findAll();
    }

    public List<Payment> findByBidder(long bidderId) {
        return paymentRepo.findByBidderId(bidderId);
    }
}
