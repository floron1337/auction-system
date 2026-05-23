package com.auction;

import com.auction.config.DatabaseConfig;
import com.auction.exception.*;
import com.auction.model.*;
import com.auction.model.enums.*;
import com.auction.repository.*;
import com.auction.service.*;
import com.auction.util.ConsoleMenu;
import com.auction.util.InputValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Scanner;

public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);

    // servicii
    private static UserService userService;
    private static CategoryService categoryService;
    private static ProductService productService;
    private static AuctionService auctionService;
    private static BidService bidService;
    private static PaymentService paymentService;
    private static ReviewService reviewService;
    private static ReportService reportService;
    private static ExportService exportService;
    private static AuditService auditService;
    private static ConsoleMenu menu;

    private static User currentUser;

    public static void main(String[] args) {
        try (var scanner = new Scanner(System.in)) {
            initServices(scanner);
            runMainLoop();
        } catch (Exception e) {
            logger.error("Eroare fatala la pornire", e);
            System.out.println("Eroare critica: " + e.getMessage());
        }
    }

    private static void initServices(Scanner scanner) {
        logger.info("Pornire sistem licitatii...");
        var db = DatabaseConfig.getInstance();
        db.seedDemoData();

        var userRepo = new UserRepository();
        var categoryRepo = new CategoryRepository();
        var bidRepo = new BidRepository();
        var productRepo = new ProductRepository(userRepo, categoryRepo);
        var auctionRepo = new AuctionRepository(productRepo, userRepo, bidRepo);
        var paymentRepo = new PaymentRepository();
        var reviewRepo = new ReviewRepository();

        userService = new UserService(userRepo);
        categoryService = new CategoryService(categoryRepo);
        productService = new ProductService(productRepo, categoryService);
        auctionService = new AuctionService(auctionRepo);
        bidService = new BidService(bidRepo, auctionService);
        paymentService = new PaymentService(paymentRepo, auctionService, userService);
        reviewService = new ReviewService(reviewRepo, auctionService, paymentService);
        reportService = new ReportService(userService, auctionService, bidService, paymentService);
        exportService = new ExportService(auctionService, bidService);
        auditService = AuditService.getInstance();
        menu = new ConsoleMenu(scanner, System.out);
    }

    private static void runMainLoop() {
        boolean running = true;
        while (running) {
            auctionService.closeExpiredAuctions();
            if (currentUser == null) {
                running = showGuestMenu();
            } else {
                running = switch (currentUser.getRole()) {
                    case BIDDER -> showBidderMenu();
                    case SELLER -> showSellerMenu();
                    case ADMIN -> showAdminMenu();
                };
            }
        }
        System.out.println("\nLa revedere!");
    }

    // ============= MENIU GUEST =============
    private static boolean showGuestMenu() {
        menu.printHeader("SISTEM DE LICITATII ONLINE");
        menu.printOption(1, "Inregistrare utilizator");
        menu.printOption(2, "Autentificare");
        menu.printOption(0, "Iesire");
        int choice = menu.readInt("  Alegerea ta: ");
        return switch (choice) {
            case 1 -> { handleRegister(); yield true; }
            case 2 -> { handleLogin(); yield true; }
            case 0 -> false;
            default -> { menu.printError("Optiune invalida."); yield true; }
        };
    }

    private static void handleRegister() {
        auditService.log("register_attempt");
        menu.printHeader("INREGISTRARE");
        try {
            String username = menu.readLine("  Username: ");
            String email = menu.readLine("  Email: ");
            String password = menu.readLine("  Parola: ");
            menu.print("  Tip cont: 1. Bidder  2. Seller");
            int type = menu.readInt("  Alegere: ");
            UserRole role = type == 2 ? UserRole.SELLER : UserRole.BIDDER;
            var user = userService.register(username, email, password, role);
            menu.printSuccess("Cont creat cu succes! Bine ai venit, " + user.getUsername() + "!");
            auditService.log("register_user");
        } catch (ValidationException e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare inregistrare: {}", e.getMessage());
        }
    }

    private static void handleLogin() {
        auditService.log("login_attempt");
        menu.printHeader("AUTENTIFICARE");
        try {
            String username = menu.readLine("  Username: ");
            String password = menu.readLine("  Parola: ");
            currentUser = userService.login(username, password);
            menu.printSuccess("Bun venit, " + currentUser.getUsername() + "! (rol: " + currentUser.getRole() + ")");
            auditService.log("login");
        } catch (ValidationException e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare autentificare: {}", e.getMessage());
        }
    }

    // ============= MENIU BIDDER =============
    private static boolean showBidderMenu() {
        var bidder = (Bidder) currentUser;
        menu.printHeader("MENIU BIDDER - " + bidder.getUsername()
                + " | Sold: " + bidder.getBalance().toPlainString() + " RON");
        menu.printOption(4, "Plaseaza oferta");
        menu.printOption(5, "Vezi licitatii active");
        menu.printOption(6, "Cauta licitatii dupa cuvant cheie");
        menu.printOption(7, "Filtreaza dupa categorie");
        menu.printOption(8, "Filtreaza dupa interval de pret");
        menu.printOption(9, "Detalii licitatie + istoric oferte");
        menu.printOption(10, "Ofertele mele");
        menu.printOption(11, "Licitatiile castigate");
        menu.printOption(12, "Plateste o licitatie castigata");
        menu.printOption(13, "Adauga review vanzator");
        menu.printOption(99, "Deconectare");
        menu.printOption(0, "Iesire");
        int choice = menu.readInt("  Alegerea ta: ");
        return switch (choice) {
            case 4 -> { handlePlaceBid(bidder); yield true; }
            case 5 -> { handleViewActive(); yield true; }
            case 6 -> { handleSearchKeyword(); yield true; }
            case 7 -> { handleFilterCategory(); yield true; }
            case 8 -> { handleFilterPrice(); yield true; }
            case 9 -> { handleAuctionDetails(); yield true; }
            case 10 -> { handleMyBids(bidder); yield true; }
            case 11 -> { handleWonAuctions(bidder); yield true; }
            case 12 -> { handlePayAuction(bidder); yield true; }
            case 13 -> { handleAddReview(bidder); yield true; }
            case 99 -> { currentUser = null; menu.printSuccess("Deconectat."); yield true; }
            case 0 -> false;
            default -> { menu.printError("Optiune invalida."); yield true; }
        };
    }

    private static void handlePlaceBid(Bidder bidder) {
        auditService.log("place_bid");
        try {
            long auctionId = InputValidator.parseLong(menu.readLine("  ID licitatie: "));
            var auction = auctionService.findById(auctionId);
            menu.print(auction.prettyPrint());
            BigDecimal amount;
            if ("DUTCH".equals(auction.getAuctionType())) {
                menu.print("  Licitatie Dutch - accepti pretul curent: " + auction.getCurrentPrice() + " RON? (da/nu)");
                if (!"da".equalsIgnoreCase(menu.readLine("  Raspuns: "))) {
                    menu.print("  Oferta anulata.");
                    return;
                }
                amount = auction.getCurrentPrice();
            } else {
                amount = InputValidator.parseBigDecimal(menu.readLine("  Suma ofertei (RON): "));
            }
            var bid = bidService.placeBid(bidder, auctionId, amount);
            menu.printSuccess("Oferta de " + bid.getAmount().toPlainString() + " RON plasata cu succes!");
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare place_bid: {}", e.getMessage());
        }
    }

    private static void handleViewActive() {
        auditService.log("view_active_auctions");
        var list = auctionService.findActiveAuctions();
        if (list.isEmpty()) { menu.print("  Nu exista licitatii active."); return; }
        menu.printHeader("LICITATII ACTIVE");
        list.forEach(a -> menu.print(a.prettyPrint()));
    }

    private static void handleSearchKeyword() {
        auditService.log("search_auctions");
        String kw = menu.readLine("  Cuvant cheie: ");
        var results = auctionService.searchByKeyword(kw);
        menu.printHeader("REZULTATE CAUTARE: " + kw);
        if (results.isEmpty()) menu.print("  Nicio licitatie gasita.");
        else results.forEach(a -> menu.print(a.prettyPrint()));
    }

    private static void handleFilterCategory() {
        auditService.log("filter_by_category");
        menu.printHeader("CATEGORII DISPONIBILE");
        categoryService.findAllSorted().forEach(c -> menu.print("  " + c.getId() + ". " + c.getName()));
        try {
            long catId = InputValidator.parseLong(menu.readLine("  ID categorie: "));
            var results = auctionService.filterByCategory(catId);
            if (results.isEmpty()) menu.print("  Nicio licitatie in aceasta categorie.");
            else results.forEach(a -> menu.print(a.prettyPrint()));
        } catch (ValidationException e) {
            menu.printError(e.getMessage());
        }
    }

    private static void handleFilterPrice() {
        auditService.log("filter_by_price");
        try {
            BigDecimal min = InputValidator.parseBigDecimal(menu.readLine("  Pret minim (RON): "));
            BigDecimal max = InputValidator.parseBigDecimal(menu.readLine("  Pret maxim (RON): "));
            var results = auctionService.filterByPriceRange(min, max);
            if (results.isEmpty()) menu.print("  Nicio licitatie in intervalul de pret dat.");
            else results.forEach(a -> menu.print(a.prettyPrint()));
        } catch (ValidationException e) {
            menu.printError(e.getMessage());
        }
    }

    private static void handleAuctionDetails() {
        auditService.log("view_auction_details");
        try {
            long id = InputValidator.parseLong(menu.readLine("  ID licitatie: "));
            var auction = auctionService.findById(id);
            menu.printHeader("DETALII LICITATIE #" + id);
            menu.print(auction.prettyPrint());
            menu.printLine();
            var bids = bidService.findByAuction(id);
            if (bids.isEmpty()) menu.print("  Nu exista oferte.");
            else { menu.print("  ISTORIC OFERTE:"); bids.forEach(b -> menu.print("    " + b.prettyPrint())); }
        } catch (EntityNotFoundException | ValidationException e) {
            menu.printError(e.getMessage());
        }
    }

    private static void handleMyBids(Bidder bidder) {
        auditService.log("view_my_bids");
        var bids = bidService.findByBidder(bidder.getId());
        menu.printHeader("OFERTELE MELE");
        if (bids.isEmpty()) menu.print("  Nu ai plasat nicio oferta.");
        else bids.forEach(b -> menu.print(b.prettyPrint()));
    }

    private static void handleWonAuctions(Bidder bidder) {
        auditService.log("view_won_auctions");
        var won = bidService.findWonAuctions(bidder.getId());
        menu.printHeader("LICITATII CASTIGATE");
        if (won.isEmpty()) menu.print("  Nu ai castigat nicio licitatie.");
        else won.forEach(a -> menu.print(a.prettyPrint()));
    }

    private static void handlePayAuction(Bidder bidder) {
        auditService.log("pay_auction");
        try {
            long auctionId = InputValidator.parseLong(menu.readLine("  ID licitatie de platit: "));
            menu.print("  Metoda de plata: 1. Card  2. Transfer bancar  3. Cash la ridicare");
            int m = menu.readInt("  Alegere: ");
            PaymentMethod method = switch (m) {
                case 2 -> PaymentMethod.BANK_TRANSFER;
                case 3 -> PaymentMethod.CASH_ON_PICKUP;
                default -> PaymentMethod.CARD;
            };
            var payment = paymentService.processPayment(bidder, auctionId, method);
            menu.printSuccess("Plata de " + payment.getAmount().toPlainString() + " RON procesata! Metoda: " + method);
            // actualizeaza soldul in obiectul curent
            bidder.setBalance(bidder.getBalance().subtract(payment.getAmount()));
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare plata: {}", e.getMessage());
        }
    }

    private static void handleAddReview(Bidder bidder) {
        auditService.log("add_review");
        try {
            long auctionId = InputValidator.parseLong(menu.readLine("  ID licitatie: "));
            int rating = InputValidator.parseInt(menu.readLine("  Rating (1-5): "));
            String comment = menu.readLine("  Comentariu (optional): ");
            var review = reviewService.addReview(bidder.getId(), auctionId, rating, comment);
            menu.printSuccess("Review adaugat: " + review.getRating() + "/5 stele!");
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare add_review: {}", e.getMessage());
        }
    }

    // ============= MENIU SELLER =============
    private static boolean showSellerMenu() {
        var seller = (Seller) currentUser;
        menu.printHeader("MENIU SELLER - " + seller.getUsername());
        menu.printOption(14, "Creeaza produs nou");
        menu.printOption(15, "Creeaza licitatie");
        menu.printOption(16, "Anuleaza o licitatie proprie");
        menu.printOption(17, "Licitatiile mele");
        menu.printOption(18, "Review-urile primite");
        menu.printOption(99, "Deconectare");
        menu.printOption(0, "Iesire");
        int choice = menu.readInt("  Alegerea ta: ");
        return switch (choice) {
            case 14 -> { handleCreateProduct(seller); yield true; }
            case 15 -> { handleCreateAuction(seller); yield true; }
            case 16 -> { handleCancelAuction(seller); yield true; }
            case 17 -> { handleMyAuctions(seller); yield true; }
            case 18 -> { handleMyReviews(seller); yield true; }
            case 99 -> { currentUser = null; menu.printSuccess("Deconectat."); yield true; }
            case 0 -> false;
            default -> { menu.printError("Optiune invalida."); yield true; }
        };
    }

    private static void handleCreateProduct(Seller seller) {
        auditService.log("create_product");
        try {
            menu.printHeader("CREARE PRODUS");
            String title = menu.readLine("  Titlu: ");
            String description = menu.readLine("  Descriere: ");
            menu.print("  Stare: 1. NOU  2. CA NOU  3. FOLOSIT  4. RECONDITIONAT  5. DETERIORAT");
            int cond = menu.readInt("  Alegere: ");
            ProductCondition condition = switch (cond) {
                case 2 -> ProductCondition.LIKE_NEW;
                case 3 -> ProductCondition.USED;
                case 4 -> ProductCondition.REFURBISHED;
                case 5 -> ProductCondition.DAMAGED;
                default -> ProductCondition.NEW;
            };
            menu.print("  Categorii disponibile:");
            categoryService.findAllSorted().forEach(c -> menu.print("    " + c.getId() + ". " + c.getName()));
            long categoryId = InputValidator.parseLong(menu.readLine("  ID categorie: "));
            var product = productService.create(seller, title, description, condition, categoryId);
            menu.printSuccess("Produs creat cu succes! ID: " + product.getId());
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare create_product: {}", e.getMessage());
        }
    }

    private static void handleCreateAuction(Seller seller) {
        auditService.log("create_auction");
        try {
            menu.printHeader("CREARE LICITATIE");
            var products = productService.findBySeller(seller.getId());
            if (products.isEmpty()) { menu.printError("Nu ai produse. Creeaza mai intai un produs."); return; }
            menu.print("  Produsele tale:");
            products.forEach(p -> menu.print("    " + p.getId() + ". " + p.getTitle()));
            long productId = InputValidator.parseLong(menu.readLine("  ID produs: "));
            var product = productService.findById(productId);
            BigDecimal startingPrice = InputValidator.parseBigDecimal(menu.readLine("  Pret de start (RON): "));
            menu.print("  Durata licitatiei in ore: ");
            int hours = InputValidator.parseInt(menu.readLine("  Ore: "));
            LocalDateTime startTime = LocalDateTime.now();
            LocalDateTime endTime = startTime.plusHours(hours);
            menu.print("  Tip licitatie: 1. Standard  2. Dutch  3. Sigilata");
            int type = menu.readInt("  Alegere: ");
            Auction auction = switch (type) {
                case 2 -> {
                    BigDecimal drop = InputValidator.parseBigDecimal(menu.readLine("  Scadere pret/ora (RON): "));
                    BigDecimal floor = InputValidator.parseBigDecimal(menu.readLine("  Pret minim (RON): "));
                    yield auctionService.createDutch(product, seller, startingPrice, drop, floor, startTime, endTime);
                }
                case 3 -> auctionService.createSealed(product, seller, startingPrice, startTime, endTime);
                default -> {
                    BigDecimal reserve = InputValidator.parseBigDecimal(menu.readLine("  Pret rezerva (RON): "));
                    yield auctionService.createStandard(product, seller, startingPrice, reserve, startTime, endTime);
                }
            };
            menu.printSuccess("Licitatie creata! ID: " + auction.getId() + " | Tip: " + auction.getAuctionType());
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare create_auction: {}", e.getMessage());
        }
    }

    private static void handleCancelAuction(Seller seller) {
        auditService.log("cancel_auction");
        try {
            long id = InputValidator.parseLong(menu.readLine("  ID licitatie de anulat: "));
            auctionService.cancelAuction(id, seller.getId());
            menu.printSuccess("Licitatie #" + id + " anulata cu succes.");
        } catch (Exception e) {
            menu.printError(e.getMessage());
            logger.warn("Eroare cancel_auction: {}", e.getMessage());
        }
    }

    private static void handleMyAuctions(Seller seller) {
        auditService.log("view_my_auctions");
        var auctions = auctionService.findBySeller(seller.getId());
        menu.printHeader("LICITATIILE MELE");
        if (auctions.isEmpty()) menu.print("  Nu ai creat licitatii.");
        else auctions.forEach(a -> menu.print(a.prettyPrint()));
    }

    private static void handleMyReviews(Seller seller) {
        auditService.log("view_reviews");
        var reviews = reviewService.findByReviewee(seller.getId());
        menu.printHeader("REVIEW-URILE PRIMITE");
        if (reviews.isEmpty()) menu.print("  Nu ai primit review-uri.");
        else reviews.forEach(r -> menu.print(r.prettyPrint()));
    }

    // ============= MENIU ADMIN =============
    private static boolean showAdminMenu() {
        menu.printHeader("MENIU ADMIN - " + currentUser.getUsername());
        menu.printOption(19, "Raport: top bidderi");
        menu.printOption(20, "Raport: categorii populare");
        menu.printOption(21, "Raport: revenue per seller");
        menu.printOption(22, "Export licitatii CSV");
        menu.printOption(23, "Export oferte JSON");
        menu.printOption(99, "Deconectare");
        menu.printOption(0, "Iesire");
        int choice = menu.readInt("  Alegerea ta: ");
        return switch (choice) {
            case 19 -> { auditService.log("report_top_bidders"); reportService.printTopBidders(); yield true; }
            case 20 -> { auditService.log("report_categories"); reportService.printCategoryReport(); yield true; }
            case 21 -> { auditService.log("report_revenue"); reportService.printRevenuePerSeller(); yield true; }
            case 22 -> {
                auditService.log("export_auctions_csv");
                String f = exportService.exportAuctionsCsv();
                if (f != null) menu.printSuccess("Export salvat: " + f);
                else menu.printError("Eroare la export.");
                yield true;
            }
            case 23 -> {
                auditService.log("export_bids_json");
                String f = exportService.exportBidsJson();
                if (f != null) menu.printSuccess("Export salvat: " + f);
                else menu.printError("Eroare la export.");
                yield true;
            }
            case 99 -> { currentUser = null; menu.printSuccess("Deconectat."); yield true; }
            case 0 -> false;
            default -> { menu.printError("Optiune invalida."); yield true; }
        };
    }
}
