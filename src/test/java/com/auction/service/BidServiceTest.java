package com.auction.service;

import com.auction.exception.InvalidBidException;
import com.auction.model.*;
import com.auction.model.enums.*;
import com.auction.repository.BidRepository;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class BidServiceTest {
    private static Connection conn;
    private BidService bidService;
    private AuctionService auctionService;
    private StandardAuction testAuction;
    private Bidder bidder;
    private Seller seller;

    @BeforeAll
    static void setupDB() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        try (var st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE bids (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    auction_id INTEGER NOT NULL,
                    bidder_id INTEGER NOT NULL,
                    amount REAL NOT NULL,
                    placed_at TEXT NOT NULL,
                    status TEXT NOT NULL
                )
            """);
        }
    }

    @BeforeEach
    void setup() {
        seller = new Seller(1, "seller", "s@s.com", "hash", LocalDateTime.now(), null, 5.0);
        bidder = new Bidder(2, "bidder", "b@b.com", "hash", LocalDateTime.now(), null, BigDecimal.valueOf(5000));
        var product = new Product(1, "Test", "Desc", ProductCondition.NEW, null, seller);
        testAuction = new StandardAuction(1, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(150), LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(24), AuctionStatus.ACTIVE);

        // BidRepository cu conexiunea in-memory
        var bidRepo = new TestBidRepository(conn, testAuction);
        // AuctionService mock
        auctionService = new StubAuctionService(testAuction);
        bidService = new BidService(bidRepo, auctionService);
    }

    @Test
    void placeBidBelowCurrentPrice() {
        assertThrows(InvalidBidException.class, () ->
                bidService.placeBid(bidder, 1L, BigDecimal.valueOf(50)));
    }

    @Test
    void placeBidEqualToCurrentPrice() {
        assertThrows(InvalidBidException.class, () ->
                bidService.placeBid(bidder, 1L, BigDecimal.valueOf(100)));
    }

    @Test
    void placeBidValidAmount() throws Exception {
        var bid = bidService.placeBid(bidder, 1L, BigDecimal.valueOf(200));
        assertNotNull(bid);
        assertEquals(BigDecimal.valueOf(200), bid.getAmount());
        assertEquals(BidStatus.WINNING, bid.getStatus());
    }

    @Test
    void previousBidsMarkedOutbid() throws Exception {
        bidService.placeBid(bidder, 1L, BigDecimal.valueOf(150));
        var bidder2 = new Bidder(3, "bidder2", "b2@b.com", "hash", LocalDateTime.now(), null, BigDecimal.valueOf(5000));
        bidService.placeBid(bidder2, 1L, BigDecimal.valueOf(200));
        // prima oferta trebuie sa fie OUTBID
        var firstBid = testAuction.getBids().get(0);
        assertEquals(BidStatus.OUTBID, firstBid.getStatus());
    }

    @Test
    void determineWinnerStandardAboveReserve() {
        testAuction.getBids().add(new Bid(1, 1, 2, BigDecimal.valueOf(200), LocalDateTime.now(), BidStatus.WINNING));
        var winner = testAuction.determineWinner();
        assertTrue(winner.isPresent());
        assertEquals(2L, winner.get().getId());
    }

    @Test
    void determineWinnerBelowReserve() {
        // rezerva = 150, oferta = 120 => sub rezerva, deci nu exista castigator
        testAuction.getBids().add(new Bid(1, 1, 2, BigDecimal.valueOf(120), LocalDateTime.now(), BidStatus.WINNING));
        var winner = testAuction.determineWinner();
        assertFalse(winner.isPresent());
    }
}
