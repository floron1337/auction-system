package com.auction.service;

import com.auction.exception.AuctionStateException;
import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.*;
import com.auction.model.enums.AuctionStatus;
import com.auction.repository.AuctionRepository;
import com.auction.util.AuctionEndTimeComparator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class AuctionService {
    private static final Logger logger = LoggerFactory.getLogger(AuctionService.class);

    // [Cerinta: Map sortat] - licitatii sortate dupa id
    private final TreeMap<Long, Auction> auctionMap = new TreeMap<>();
    // [Cerinta: Set sortat cu Comparator explicit] - licitatii active sortate dupa endTime
    private final TreeSet<Auction> activeAuctionsByEndTime =
            new TreeSet<>(new AuctionEndTimeComparator());
    // [Cerinta: List] - coada de notificari recente
    private final LinkedList<String> recentNotifications = new LinkedList<>();

    private final AuctionRepository auctionRepo;

    public AuctionService(AuctionRepository auctionRepo) {
        this.auctionRepo = auctionRepo;
        if (auctionRepo != null) reload();
    }

    private void reload() {
        auctionMap.clear();
        activeAuctionsByEndTime.clear();
        for (var a : auctionRepo.findAll()) {
            auctionMap.put(a.getId(), a);
            if (a.getStatus() == AuctionStatus.ACTIVE) activeAuctionsByEndTime.add(a);
        }
    }

    public Auction createStandard(Product product, Seller seller, BigDecimal startingPrice,
                                  BigDecimal reservePrice, LocalDateTime startTime, LocalDateTime endTime)
            throws ValidationException {
        if (endTime.isBefore(startTime)) throw new ValidationException("Data de sfarsit trebuie sa fie dupa data de inceput.");
        var auction = new StandardAuction(0, product, seller, startingPrice,
                reservePrice, startTime, endTime, AuctionStatus.ACTIVE);
        auctionRepo.save(auction);
        auctionMap.put(auction.getId(), auction);
        activeAuctionsByEndTime.add(auction);
        addNotification("Licitatie Standard creata: #" + auction.getId());
        logger.info("Licitatie Standard creata: #{}", auction.getId());
        return auction;
    }

    public Auction createDutch(Product product, Seller seller, BigDecimal startingPrice,
                               BigDecimal priceDropPerHour, BigDecimal floorPrice,
                               LocalDateTime startTime, LocalDateTime endTime)
            throws ValidationException {
        if (endTime.isBefore(startTime)) throw new ValidationException("Data de sfarsit trebuie sa fie dupa data de inceput.");
        var auction = new DutchAuction(0, product, seller, startingPrice,
                priceDropPerHour, floorPrice, startTime, endTime, AuctionStatus.ACTIVE);
        auctionRepo.save(auction);
        auctionMap.put(auction.getId(), auction);
        activeAuctionsByEndTime.add(auction);
        addNotification("Licitatie Dutch creata: #" + auction.getId());
        logger.info("Licitatie Dutch creata: #{}", auction.getId());
        return auction;
    }

    public Auction createSealed(Product product, Seller seller, BigDecimal startingPrice,
                                LocalDateTime startTime, LocalDateTime endTime)
            throws ValidationException {
        if (endTime.isBefore(startTime)) throw new ValidationException("Data de sfarsit trebuie sa fie dupa data de inceput.");
        var auction = new SealedBidAuction(0, product, seller, startingPrice, startTime, endTime, AuctionStatus.ACTIVE);
        auctionRepo.save(auction);
        auctionMap.put(auction.getId(), auction);
        activeAuctionsByEndTime.add(auction);
        addNotification("Licitatie Sigilata creata: #" + auction.getId());
        logger.info("Licitatie Sigilata creata: #{}", auction.getId());
        return auction;
    }

    public void cancelAuction(long auctionId, long sellerId) throws AuctionStateException, EntityNotFoundException {
        var auction = findById(auctionId);
        if (auction.getSeller() == null || auction.getSeller().getId() != sellerId) {
            throw new AuctionStateException("Nu esti proprietarul acestei licitatii.");
        }
        if (auction.getStatus() == AuctionStatus.SOLD || auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new AuctionStateException("Licitatia nu poate fi anulata (status: " + auction.getStatus() + ").");
        }
        if (!auction.getBids().isEmpty()) {
            throw new AuctionStateException("Nu poti anula o licitatie care are oferte plasate.");
        }
        auction.setStatus(AuctionStatus.CANCELLED);
        auctionRepo.update(auction);
        activeAuctionsByEndTime.remove(auction);
        auctionMap.put(auctionId, auction);
        addNotification("Licitatie #" + auctionId + " anulata.");
        logger.info("Licitatie #{} anulata de seller #{}", auctionId, sellerId);
    }

    public List<Auction> findActiveAuctions() {
        // [Stream 1: filter + map] - licitatii active
        return auctionRepo.findByStatus(AuctionStatus.ACTIVE);
    }

    public List<Auction> searchByKeyword(String keyword) {
        // [Stream 2: filter pe titlu]
        return auctionRepo.findAll().stream()
                .filter(a -> a.getStatus() == AuctionStatus.ACTIVE)
                .filter(a -> a.getProduct() != null
                        && a.getProduct().getTitle().toLowerCase().contains(keyword.toLowerCase()))
                .toList();
    }

    public List<Auction> filterByCategory(long categoryId) {
        return auctionRepo.findAll().stream()
                .filter(a -> a.getStatus() == AuctionStatus.ACTIVE)
                .filter(a -> a.getProduct() != null
                        && a.getProduct().getCategory() != null
                        && a.getProduct().getCategory().getId() == categoryId)
                .toList();
    }

    public List<Auction> filterByPriceRange(BigDecimal min, BigDecimal max) {
        return auctionRepo.findAll().stream()
                .filter(a -> a.getStatus() == AuctionStatus.ACTIVE)
                .filter(a -> {
                    BigDecimal p = a.getCurrentPrice();
                    return p.compareTo(min) >= 0 && p.compareTo(max) <= 0;
                })
                .toList();
    }

    public Auction findById(long id) throws EntityNotFoundException {
        if (auctionMap.containsKey(id)) return auctionMap.get(id);
        return auctionRepo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Licitatie", id));
    }

    public List<Auction> findBySeller(long sellerId) {
        return auctionRepo.findBySellerId(sellerId);
    }

    public void closeExpiredAuctions() {
        var now = LocalDateTime.now();
        for (var a : new ArrayList<>(activeAuctionsByEndTime)) {
            if (a.getEndTime().isBefore(now)) {
                a.setStatus(AuctionStatus.CLOSED);
                auctionRepo.update(a);
                activeAuctionsByEndTime.remove(a);
                auctionMap.put(a.getId(), a);
            }
        }
    }

    public List<Auction> findAll() {
        return auctionRepo.findAll();
    }

    public void save(Auction auction) {
        auctionRepo.update(auction);
        auctionMap.put(auction.getId(), auction);
    }

    public List<String> getRecentNotifications() {
        return new ArrayList<>(recentNotifications);
    }

    private void addNotification(String msg) {
        recentNotifications.addFirst(msg);
        if (recentNotifications.size() > 20) recentNotifications.removeLast();
    }

    // returneaza licitatiile active sortate dupa endTime (TreeSet cu Comparator explicit)
    public TreeSet<Auction> getActiveAuctionsByEndTime() {
        return activeAuctionsByEndTime;
    }
}
