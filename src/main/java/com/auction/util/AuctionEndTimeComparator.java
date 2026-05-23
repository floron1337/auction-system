package com.auction.util;

import com.auction.model.Auction;
import java.util.Comparator;

// Comparator explicit reutilizabil pentru sortarea licitatiilor dupa endTime
public class AuctionEndTimeComparator implements Comparator<Auction> {
    @Override
    public int compare(Auction a1, Auction a2) {
        int cmp = a1.getEndTime().compareTo(a2.getEndTime());
        if (cmp != 0) return cmp;
        return Long.compare(a1.getId(), a2.getId());
    }
}
