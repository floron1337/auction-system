package com.auction.service;

import com.auction.model.*;
import com.auction.model.enums.AuctionStatus;
import com.auction.model.enums.PaymentStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

public class ReportService {
    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);
    private final UserService userService;
    private final AuctionService auctionService;
    private final BidService bidService;
    private final PaymentService paymentService;

    public ReportService(UserService userService, AuctionService auctionService,
                         BidService bidService, PaymentService paymentService) {
        this.userService = userService;
        this.auctionService = auctionService;
        this.bidService = bidService;
        this.paymentService = paymentService;
    }

    // [Stream 3: groupingBy + summingDouble] - total cheltuit per bidder
    public Map<Long, Double> totalSpentPerBidder() {
        return paymentService.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                .collect(Collectors.groupingBy(
                        Payment::getBidderId,
                        Collectors.summingDouble(p -> p.getAmount().doubleValue())));
    }

    // [Stream 5: sorted + limit] - top 5 bidderi dupa total cheltuit
    public List<Map.Entry<Long, Double>> topBidders(int limit) {
        return totalSpentPerBidder().entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(limit)
                .toList();
    }

    // [Stream 2: groupingBy + counting] - numar de licitatii per categorie
    public Map<String, Long> auctionCountPerCategory() {
        return auctionService.findAll().stream()
                .filter(a -> a.getProduct() != null && a.getProduct().getCategory() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getProduct().getCategory().getName(),
                        Collectors.counting()));
    }

    // [Stream 4: reduce] - suma totala tranzactii finalizate
    public BigDecimal totalRevenue() {
        return paymentService.findAll().stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // [Stream 6: collect toMap] - auctionId -> highest bid amount
    public Map<Long, BigDecimal> highestBidPerAuction() {
        return auctionService.findAll().stream()
                .filter(a -> !a.getBids().isEmpty())
                .collect(Collectors.toMap(
                        Auction::getId,
                        a -> a.getBids().stream()
                                .map(Bid::getAmount)
                                .max(Comparator.naturalOrder())
                                .orElse(BigDecimal.ZERO)));
    }

    // [Stream 1: filter + map] - titluri licitatii active
    public List<String> activeAuctionTitles() {
        return auctionService.findAll().stream()
                .filter(a -> a.getStatus() == AuctionStatus.ACTIVE)
                .filter(a -> a.getProduct() != null)
                .map(a -> a.getProduct().getTitle())
                .toList();
    }

    // revenue per seller
    public Map<Long, Double> revenuePerSeller() {
        return auctionService.findAll().stream()
                .filter(a -> a.getStatus() == AuctionStatus.SOLD && a.getSeller() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getSeller().getId(),
                        Collectors.summingDouble(a -> a.getCurrentPrice().doubleValue())));
    }

    public void printTopBidders() {
        System.out.println("\n=== TOP 5 BIDDERI DUPA TOTAL CHELTUIT ===");
        var top = topBidders(5);
        if (top.isEmpty()) {
            System.out.println("  Nu exista date.");
            return;
        }
        int rank = 1;
        for (var entry : top) {
            try {
                var user = userService.findById(entry.getKey());
                System.out.printf("  %d. %s - %.2f RON%n", rank++, user.getUsername(), entry.getValue());
            } catch (com.auction.exception.EntityNotFoundException e) {
                System.out.printf("  %d. Bidder #%d - %.2f RON%n", rank++, entry.getKey(), entry.getValue());
            }
        }
    }

    public void printCategoryReport() {
        System.out.println("\n=== CATEGORII POPULARE DUPA NUMAR DE LICITATII ===");
        var map = auctionCountPerCategory();
        if (map.isEmpty()) {
            System.out.println("  Nu exista date.");
            return;
        }
        map.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> System.out.printf("  %s: %d licitatii%n", e.getKey(), e.getValue()));
    }

    public void printRevenuePerSeller() {
        System.out.println("\n=== REVENUE PER SELLER ===");
        var map = revenuePerSeller();
        if (map.isEmpty()) {
            System.out.println("  Nu exista date.");
            return;
        }
        for (var entry : map.entrySet()) {
            try {
                var user = userService.findById(entry.getKey());
                System.out.printf("  %s: %.2f RON%n", user.getUsername(), entry.getValue());
            } catch (com.auction.exception.EntityNotFoundException e) {
                System.out.printf("  Seller #%d: %.2f RON%n", entry.getKey(), entry.getValue());
            }
        }
        System.out.printf("  Total: %.2f RON%n", totalRevenue().doubleValue());
    }
}
