package com.auction.service;

import com.auction.exception.EntityNotFoundException;
import com.auction.exception.InvalidBidException;
import com.auction.model.*;
import com.auction.model.enums.BidStatus;
import com.auction.repository.BidRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BidService {
    private static final Logger logger = LoggerFactory.getLogger(BidService.class);

    // [Cerinta: List] - istoricul tuturor ofertelor
    private final List<Bid> allBidsCache = new ArrayList<>();
    private final BidRepository bidRepo;
    private final AuctionService auctionService;

    public BidService(BidRepository bidRepo, AuctionService auctionService) {
        this.bidRepo = bidRepo;
        this.auctionService = auctionService;
    }

    public Bid placeBid(Bidder bidder, long auctionId, BigDecimal amount)
            throws InvalidBidException, EntityNotFoundException {
        var auction = auctionService.findById(auctionId);
        // delegam logica de validare la tipul de licitatie
        Bid bid = auction.placeBid(bidder, amount);
        // marcheaza ofertele anterioare ca OUTBID in DB
        bidRepo.updateStatusForAuction(auctionId, BidStatus.WINNING, BidStatus.OUTBID);
        bidRepo.updateStatusForAuction(auctionId, BidStatus.ACTIVE, BidStatus.OUTBID);
        // salveaza noua oferta
        bid.setAuctionId(auctionId);
        bidRepo.save(bid);
        // actualizeaza licitatia in DB
        auctionService.save(auction);
        allBidsCache.add(bid);
        logger.info("Oferta plasata: bidder={} auction={} amount={}", bidder.getId(), auctionId, amount);
        return bid;
    }

    public List<Bid> findByBidder(long bidderId) {
        return bidRepo.findByBidderId(bidderId);
    }

    public List<Bid> findByAuction(long auctionId) {
        return bidRepo.findByAuctionId(auctionId);
    }

    public List<Bid> findAll() {
        if (allBidsCache.isEmpty()) {
            allBidsCache.addAll(bidRepo.findAll());
        }
        return new ArrayList<>(allBidsCache);
    }

    public List<Auction> findWonAuctions(long bidderId) {
        var won = new ArrayList<Auction>();
        for (var auction : auctionService.findAll()) {
            var winner = auction.determineWinner();
            if (winner.isPresent() && winner.get().getId() == bidderId
                    && (auction.getStatus() == com.auction.model.enums.AuctionStatus.CLOSED
                        || auction.getStatus() == com.auction.model.enums.AuctionStatus.SOLD)) {
                won.add(auction);
            }
        }
        return won;
    }
}
