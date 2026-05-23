package com.auction.service;

import com.auction.exception.AuctionStateException;
import com.auction.exception.EntityNotFoundException;
import com.auction.model.*;
import com.auction.model.enums.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AuctionServiceTest {
    private AuctionService auctionService;
    private Seller seller;
    private Bidder bidder;

    @BeforeEach
    void setup() {
        seller = new Seller(1, "seller", "s@s.com", "hash", LocalDateTime.now(), null, 5.0);
        bidder = new Bidder(2, "bidder", "b@b.com", "hash", LocalDateTime.now(), null, BigDecimal.valueOf(5000));
        auctionService = new StubAuctionService(null) {
            private final Map<Long, Auction> auctions = new LinkedHashMap<>();
            private long nextId = 1;

            @Override
            public Auction findById(long id) throws EntityNotFoundException {
                if (!auctions.containsKey(id)) throw new EntityNotFoundException("Licitatie", id);
                return auctions.get(id);
            }

            @Override
            public void save(Auction a) { auctions.put(a.getId(), a); }

            @Override
            public List<Auction> findAll() { return new ArrayList<>(auctions.values()); }

            @Override
            public void cancelAuction(long auctionId, long sellerId)
                    throws AuctionStateException, EntityNotFoundException {
                var a = findById(auctionId);
                if (a.getSeller().getId() != sellerId)
                    throw new AuctionStateException("Nu esti proprietarul.");
                if (!a.getBids().isEmpty())
                    throw new AuctionStateException("Nu poti anula cu oferte.");
                if (a.getStatus() == AuctionStatus.SOLD || a.getStatus() == AuctionStatus.CANCELLED)
                    throw new AuctionStateException("Stare invalida.");
                a.setStatus(AuctionStatus.CANCELLED);
            }

            // injecteaza o licitatie direct pentru teste
            public void injectAuction(Auction a) { auctions.put(a.getId(), a); }
        };
    }

    @Test
    void cancelAuctionWithBidsFails() throws Exception {
        var product = new Product(1, "P", "D", ProductCondition.NEW, null, seller);
        var auction = new StandardAuction(1, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(150), LocalDateTime.now(), LocalDateTime.now().plusHours(1), AuctionStatus.ACTIVE);
        auction.getBids().add(new Bid(1, 1, 2, BigDecimal.valueOf(200), LocalDateTime.now(), BidStatus.WINNING));
        auctionService.save(auction);
        assertThrows(AuctionStateException.class, () -> auctionService.cancelAuction(1, 1));
    }

    @Test
    void cancelAuctionNoBidsSucceeds() throws Exception {
        var product = new Product(2, "P2", "D2", ProductCondition.NEW, null, seller);
        var auction = new StandardAuction(2, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(150), LocalDateTime.now(), LocalDateTime.now().plusHours(1), AuctionStatus.ACTIVE);
        auctionService.save(auction);
        assertDoesNotThrow(() -> auctionService.cancelAuction(2, 1));
        assertEquals(AuctionStatus.CANCELLED, auctionService.findById(2).getStatus());
    }

    @Test
    void cancelAuctionWrongSeller() throws Exception {
        var product = new Product(3, "P3", "D3", ProductCondition.NEW, null, seller);
        var auction = new StandardAuction(3, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(150), LocalDateTime.now(), LocalDateTime.now().plusHours(1), AuctionStatus.ACTIVE);
        auctionService.save(auction);
        assertThrows(AuctionStateException.class, () -> auctionService.cancelAuction(3, 99));
    }

    @Test
    void standardAuctionDetermineWinnerAboveReserve() {
        var product = new Product(4, "P4", "D4", ProductCondition.NEW, null, seller);
        var auction = new StandardAuction(4, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(150), LocalDateTime.now(), LocalDateTime.now().plusHours(1), AuctionStatus.ACTIVE);
        auction.getBids().add(new Bid(1, 4, 2, BigDecimal.valueOf(200), LocalDateTime.now(), BidStatus.WINNING));
        var winner = auction.determineWinner();
        assertTrue(winner.isPresent());
        assertEquals(2L, winner.get().getId());
    }

    @Test
    void standardAuctionDetermineWinnerNoValidBid() {
        var product = new Product(5, "P5", "D5", ProductCondition.NEW, null, seller);
        var auction = new StandardAuction(5, product, seller, BigDecimal.valueOf(100),
                BigDecimal.valueOf(500), LocalDateTime.now(), LocalDateTime.now().plusHours(1), AuctionStatus.ACTIVE);
        auction.getBids().add(new Bid(1, 5, 2, BigDecimal.valueOf(200), LocalDateTime.now(), BidStatus.WINNING));
        // 200 < rezerva 500 -> nu e castigator
        var winner = auction.determineWinner();
        assertFalse(winner.isPresent());
    }
}
