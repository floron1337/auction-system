package com.auction.model;

import com.auction.exception.InvalidBidException;
import com.auction.model.enums.AuctionStatus;
import com.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;

public class StandardAuction extends Auction {
    private BigDecimal reservePrice;

    public StandardAuction(long id, Product product, Seller seller, BigDecimal startingPrice,
                           BigDecimal reservePrice, LocalDateTime startTime, LocalDateTime endTime,
                           AuctionStatus status) {
        super(id, product, seller, startingPrice, startTime, endTime, status);
        this.reservePrice = reservePrice;
    }

    public StandardAuction() {}

    @Override
    public Bid placeBid(Bidder bidder, BigDecimal amount) throws InvalidBidException {
        if (status != AuctionStatus.ACTIVE) {
            throw new InvalidBidException("Licitatia nu este activa.");
        }
        if (bidder.getId() == seller.getId()) {
            throw new InvalidBidException("Nu poti licita la propria licitatie.");
        }
        BigDecimal currentHigh = getCurrentPrice();
        if (amount.compareTo(currentHigh) <= 0) {
            throw new InvalidBidException(
                    "Oferta trebuie sa fie mai mare decat pretul curent: " + currentHigh.toPlainString() + " RON.");
        }
        // marcheaza ofertele anterioare ca OUTBID
        for (Bid b : bids) {
            if (b.getStatus() == BidStatus.WINNING || b.getStatus() == BidStatus.ACTIVE) {
                b.setStatus(BidStatus.OUTBID);
            }
        }
        var bid = new Bid(0, id, bidder.getId(), amount, LocalDateTime.now(), BidStatus.WINNING);
        bids.add(bid);
        return bid;
    }

    @Override
    public Optional<Bidder> determineWinner() {
        return bids.stream()
                .filter(b -> b.getAmount().compareTo(reservePrice) >= 0)
                .max(Comparator.comparing(Bid::getAmount))
                .map(b -> {
                    var winner = new Bidder();
                    winner.setId(b.getBidderId());
                    return winner;
                });
    }

    @Override
    public String getAuctionType() { return "STANDARD"; }

    @Override
    public BigDecimal getCurrentPrice() {
        return bids.stream()
                .map(Bid::getAmount)
                .max(Comparator.naturalOrder())
                .orElse(startingPrice);
    }

    public BigDecimal getReservePrice() { return reservePrice; }
    public void setReservePrice(BigDecimal reservePrice) { this.reservePrice = reservePrice; }

    @Override
    public String prettyPrint() {
        return String.format("[Standard #%d] %s | Pret curent: %s RON | Rezerva: %s RON | Status: %s | Sfarsit: %s",
                id, product != null ? product.getTitle() : "N/A",
                getCurrentPrice().toPlainString(),
                reservePrice != null ? reservePrice.toPlainString() : "N/A",
                status, endTime);
    }
}
