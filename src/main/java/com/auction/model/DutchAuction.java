package com.auction.model;

import com.auction.exception.InvalidBidException;
import com.auction.model.enums.AuctionStatus;
import com.auction.model.enums.BidStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

public class DutchAuction extends Auction {
    private BigDecimal priceDropPerHour;
    private BigDecimal floorPrice;

    public DutchAuction(long id, Product product, Seller seller, BigDecimal startingPrice,
                        BigDecimal priceDropPerHour, BigDecimal floorPrice,
                        LocalDateTime startTime, LocalDateTime endTime, AuctionStatus status) {
        super(id, product, seller, startingPrice, startTime, endTime, status);
        this.priceDropPerHour = priceDropPerHour;
        this.floorPrice = floorPrice;
    }

    public DutchAuction() {}

    @Override
    public BigDecimal getCurrentPrice() {
        if (startTime == null) return startingPrice;
        long hoursElapsed = Duration.between(startTime, LocalDateTime.now()).toHours();
        BigDecimal drop = priceDropPerHour.multiply(BigDecimal.valueOf(hoursElapsed));
        BigDecimal price = startingPrice.subtract(drop);
        if (price.compareTo(floorPrice) < 0) return floorPrice;
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public Bid placeBid(Bidder bidder, BigDecimal amount) throws InvalidBidException {
        if (status != AuctionStatus.ACTIVE) {
            throw new InvalidBidException("Licitatia nu este activa.");
        }
        if (bidder.getId() == seller.getId()) {
            throw new InvalidBidException("Nu poti licita la propria licitatie.");
        }
        if (!bids.isEmpty()) {
            throw new InvalidBidException("Licitatia Dutch a fost deja acceptata.");
        }
        BigDecimal current = getCurrentPrice();
        // la Dutch, bidderi-ul accepta pretul curent
        var bid = new Bid(0, id, bidder.getId(), current, LocalDateTime.now(), BidStatus.WINNING);
        bids.add(bid);
        return bid;
    }

    @Override
    public Optional<Bidder> determineWinner() {
        return bids.stream().findFirst().map(b -> {
            var winner = new Bidder();
            winner.setId(b.getBidderId());
            return winner;
        });
    }

    @Override
    public String getAuctionType() { return "DUTCH"; }

    public BigDecimal getPriceDropPerHour() { return priceDropPerHour; }
    public void setPriceDropPerHour(BigDecimal priceDropPerHour) { this.priceDropPerHour = priceDropPerHour; }

    public BigDecimal getFloorPrice() { return floorPrice; }
    public void setFloorPrice(BigDecimal floorPrice) { this.floorPrice = floorPrice; }

    @Override
    public String prettyPrint() {
        return String.format("[Dutch #%d] %s | Pret curent: %s RON | Pret minim: %s RON | Status: %s | Sfarsit: %s",
                id, product != null ? product.getTitle() : "N/A",
                getCurrentPrice().toPlainString(),
                floorPrice != null ? floorPrice.toPlainString() : "N/A",
                status, endTime);
    }
}
