package com.auction.service;

import com.auction.model.Bid;
import com.auction.model.enums.AuctionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ExportService {
    private static final Logger logger = LoggerFactory.getLogger(ExportService.class);
    private static final String EXPORTS_DIR = "exports";
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final AuctionService auctionService;
    private final BidService bidService;

    public ExportService(AuctionService auctionService, BidService bidService) {
        this.auctionService = auctionService;
        this.bidService = bidService;
    }

    public String exportAuctionsCsv() {
        String timestamp = LocalDateTime.now().format(TS_FMT);
        String filename = EXPORTS_DIR + "/auctions_" + timestamp + ".csv";
        try {
            Files.createDirectories(Path.of(EXPORTS_DIR));
            try (var writer = new PrintWriter(new FileWriter(filename, StandardCharsets.UTF_8))) {
                writer.println("id,title,type,status,current_price,end_time,seller_username");
                for (var auction : auctionService.findAll()) {
                    String title = auction.getProduct() != null ? escapeCsv(auction.getProduct().getTitle()) : "";
                    String seller = auction.getSeller() != null ? auction.getSeller().getUsername() : "";
                    writer.printf("%d,%s,%s,%s,%.2f,%s,%s%n",
                            auction.getId(), title, auction.getAuctionType(),
                            auction.getStatus(), auction.getCurrentPrice().doubleValue(),
                            auction.getEndTime(), seller);
                }
            }
            logger.info("Export CSV licitatii: {}", filename);
            return filename;
        } catch (IOException e) {
            logger.error("Eroare la exportul CSV: {}", e.getMessage());
            return null;
        }
    }

    public String exportBidsJson() {
        String timestamp = LocalDateTime.now().format(TS_FMT);
        String filename = EXPORTS_DIR + "/bids_" + timestamp + ".json";
        try {
            Files.createDirectories(Path.of(EXPORTS_DIR));
            var bids = bidService.findAll();
            try (var writer = new PrintWriter(new FileWriter(filename, StandardCharsets.UTF_8))) {
                writer.println("[");
                for (int i = 0; i < bids.size(); i++) {
                    Bid b = bids.get(i);
                    writer.printf(
                            "  {\"id\": %d, \"auctionId\": %d, \"bidderId\": %d, \"amount\": %.2f, \"placedAt\": \"%s\", \"status\": \"%s\"}",
                            b.getId(), b.getAuctionId(), b.getBidderId(),
                            b.getAmount().doubleValue(),
                            escapeJson(b.getPlacedAt().toString()),
                            b.getStatus().name());
                    if (i < bids.size() - 1) writer.print(",");
                    writer.println();
                }
                writer.println("]");
            }
            logger.info("Export JSON oferte: {}", filename);
            return filename;
        } catch (IOException e) {
            logger.error("Eroare la exportul JSON: {}", e.getMessage());
            return null;
        }
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
