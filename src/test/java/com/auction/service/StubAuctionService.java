package com.auction.service;

import com.auction.exception.EntityNotFoundException;
import com.auction.model.Auction;
import java.util.*;

// Stub minimal de AuctionService pentru teste
class StubAuctionService extends AuctionService {
    private final Auction auction;

    StubAuctionService(Auction auction) {
        super(null);
        this.auction = auction;
    }

    @Override
    public Auction findById(long id) throws EntityNotFoundException {
        if (auction.getId() == id) return auction;
        throw new EntityNotFoundException("Licitatie", id);
    }

    @Override
    public void save(Auction a) {}

    @Override
    public List<Auction> findAll() { return List.of(auction); }
}
