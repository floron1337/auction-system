package com.auction.model;

import com.auction.exception.InvalidBidException;
import com.auction.model.enums.AuctionStatus;
import com.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;

public class SealedBidAuction extends Auction {

    public SealedBidAuction(long id, Product product, Seller seller, BigDecimal startingPrice,
                             LocalDateTime startTime, LocalDateTime endTime, AuctionStatus status) {
        super(id, product, seller, startingPrice, startTime, endTime, status);
    }

    public SealedBidAuction() {}

    @Override
    public Bid placeBid(Bidder bidder, BigDecimal amount) throws InvalidBidException {
        if (status != AuctionStatus.ACTIVE) {
            throw new InvalidBidException("Licitatia nu este activa.");
        }
        if (bidder.getId() == seller.getId()) {
            throw new InvalidBidException("Nu poti licita la propria licitatie.");
        }
        if (amount.compareTo(startingPrice) <= 0) {
            throw new InvalidBidException(
                    "Oferta trebuie sa fie mai mare decat pretul de start: " + startingPrice.toPlainString() + " RON.");
        }
        // la sealed bid, un bidder poate plasa o singura oferta
        boolean alreadyBid = bids.stream().anyMatch(b -> b.getBidderId() == bidder.getId());
        if (alreadyBid) {
            throw new InvalidBidException("Ai plasat deja o oferta la aceasta licitatie sigilata.");
        }
        var bid = new Bid(0, id, bidder.getId(), amount, LocalDateTime.now(), BidStatus.ACTIVE);
        bids.add(bid);
        return bid;
    }

    @Override
    public Optional<Bidder> determineWinner() {
        return bids.stream()
                .max(Comparator.comparing(Bid::getAmount))
                .map(b -> {
                    var winner = new Bidder();
                    winner.setId(b.getBidderId());
                    return winner;
                });
    }

    @Override
    public BigDecimal getCurrentPrice() {
        // la sealed bid, pretul e ascuns; returnam pretul de start
        return startingPrice;
    }

    @Override
    public String getAuctionType() { return "SEALED"; }

    @Override
    public String prettyPrint() {
        return String.format("[Sigilata #%d] %s | Pret start: %s RON | Oferte: %d | Status: %s | Sfarsit: %s",
                id, product != null ? product.getTitle() : "N/A",
                startingPrice.toPlainString(),
                bids.size(), status, endTime);
    }
}
