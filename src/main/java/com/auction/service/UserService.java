package com.auction.service;

import com.auction.config.DatabaseConfig;
import com.auction.exception.EntityNotFoundException;
import com.auction.exception.ValidationException;
import com.auction.model.*;
import com.auction.model.enums.UserRole;
import com.auction.repository.UserRepository;
import com.auction.util.InputValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);

    // [Cerinta: Map] - cache de utilizatori dupa id
    private final Map<Long, User> userCache = new HashMap<>();
    private final UserRepository userRepo;

    public UserService(UserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public User register(String username, String email, String password, UserRole role)
            throws ValidationException {
        InputValidator.validateUsername(username);
        InputValidator.validateEmail(email);
        InputValidator.validatePassword(password);

        if (userRepo.findByUsername(username).isPresent()) {
            throw new ValidationException("Username-ul '" + username + "' este deja folosit.");
        }
        if (userRepo.findByEmail(email).isPresent()) {
            throw new ValidationException("Email-ul '" + email + "' este deja inregistrat.");
        }

        String hash = DatabaseConfig.hashPassword(password);
        User user = switch (role) {
            case BIDDER -> new Bidder(0, username, email, hash, LocalDateTime.now(), null, BigDecimal.valueOf(1000));
            case SELLER -> new Seller(0, username, email, hash, LocalDateTime.now(), null, 0.0);
            case ADMIN -> new Admin(0, username, email, hash, LocalDateTime.now(), null, 1);
        };
        userRepo.save(user);
        userCache.put(user.getId(), user);
        logger.info("Utilizator inregistrat: {} ({})", username, role);
        return user;
    }

    public User login(String username, String password) throws ValidationException {
        String hash = DatabaseConfig.hashPassword(password);
        var opt = userRepo.findByUsername(username);
        if (opt.isEmpty() || !opt.get().getPasswordHash().equals(hash)) {
            throw new ValidationException("Username sau parola incorecta.");
        }
        User user = opt.get();
        userCache.put(user.getId(), user);
        logger.info("Utilizator autentificat: {}", username);
        return user;
    }

    public User findById(long id) throws EntityNotFoundException {
        if (userCache.containsKey(id)) return userCache.get(id);
        return userRepo.findById(id).orElseThrow(() -> new EntityNotFoundException("User", id));
    }

    public List<User> findAll() {
        var list = userRepo.findAll();
        list.forEach(u -> userCache.put(u.getId(), u));
        return list;
    }

    public void updateBalance(Bidder bidder, BigDecimal newBalance) {
        bidder.setBalance(newBalance);
        userRepo.update(bidder);
        userCache.put(bidder.getId(), bidder);
    }

    public void updateSellerRating(long sellerId) {
        userRepo.findById(sellerId).ifPresent(u -> {
            if (u instanceof Seller seller) {
                userRepo.update(seller);
                userCache.put(seller.getId(), seller);
            }
        });
    }

    public Optional<User> findByUsername(String username) {
        return userRepo.findByUsername(username);
    }
}
