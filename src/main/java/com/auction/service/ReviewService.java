package com.auction.service;

import com.auction.exception.AuctionStateException;
import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.Review;
import com.auction.model.enums.AuctionStatus;
import com.auction.repository.ReviewRepository;
import com.auction.util.InputValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.util.List;

public class ReviewService {
    private static final Logger logger = LoggerFactory.getLogger(ReviewService.class);
    private final ReviewRepository reviewRepo;
    private final AuctionService auctionService;
    private final PaymentService paymentService;

    public ReviewService(ReviewRepository reviewRepo, AuctionService auctionService,
                         PaymentService paymentService) {
        this.reviewRepo = reviewRepo;
        this.auctionService = auctionService;
        this.paymentService = paymentService;
    }

    public Review addReview(long reviewerId, long auctionId, int rating, String comment)
            throws ValidationException, AuctionStateException, EntityNotFoundException {
        InputValidator.validateRating(rating);
        var auction = auctionService.findById(auctionId);
        if (auction.getStatus() != AuctionStatus.SOLD) {
            throw new AuctionStateException("Poti lasa un review doar dupa ce ai platit licitatia.");
        }
        // verifica plata
        var paymentOpt = paymentService.findByAuctionId(auctionId);
        if (paymentOpt.isEmpty() || paymentOpt.get().getBidderId() != reviewerId) {
            throw new AuctionStateException("Nu ai platit aceasta licitatie, nu poti lasa review.");
        }
        if (reviewRepo.existsByAuctionAndReviewer(auctionId, reviewerId)) {
            throw new ValidationException("Ai lasat deja un review pentru aceasta licitatie.");
        }
        long revieweeId = auction.getSeller().getId();
        var review = new Review(0, auctionId, reviewerId, revieweeId, rating, comment, LocalDateTime.now());
        reviewRepo.save(review);
        logger.info("Review adaugat de {} pentru licitatie {}: {}/5", reviewerId, auctionId, rating);
        return review;
    }

    public List<Review> findByReviewee(long revieweeId) {
        return reviewRepo.findByRevieweeId(revieweeId);
    }

    public List<Review> findAll() {
        return reviewRepo.findAll();
    }
}
