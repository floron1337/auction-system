# Sistem de Licitații Online
**Proiect Java – Programare Avansată pe Obiecte**

## Descriere

Sistem de licitații online implementat ca aplicație Java de consolă, cu persistență în baze de date SQLite. Aplicația suportă trei tipuri de utilizatori (Bidder, Seller, Admin) și trei tipuri de licitații (Standard, Dutch/olandez, Sigilat). Fiecare utilizator are acces la un meniu ierarhic adaptat rolului său.

Licitația Standard funcționează pe principiul celui mai mare preț care depășește o valoare rezervă. Licitația Dutch scade automat prețul în timp; primul bidder care acceptă câștigă. Licitația Sigilată colectează oferte ascunse, iar câștigătorul se determină la închidere. Sistemul auditează automat fiecare acțiune din meniu într-un fișier CSV, și permite export CSV/JSON pentru rapoarte.

Proiectul demonstrează: moștenire pe două ierarhii, interfețe generice, colecții variate (inclusiv sortate), Streams API, DAO/Repository cu SQLite, singleton pattern, JUnit 5, SLF4J și export de date.

---

## Cerințe sistem

- **Java 17+** (testat cu OpenJDK 25)
- **JAR-uri necesare în `lib/`** (descărcate automat sau manual de pe Maven Central):

| JAR | Link Maven Central |
|-----|--------------------|
| `sqlite-jdbc-3.45.3.0.jar` | https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.45.3.0/ |
| `slf4j-api-2.0.13.jar` | https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/ |
| `slf4j-simple-2.0.13.jar` | https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.13/ |
| `junit-platform-console-standalone-1.10.2.jar` | https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/ |

Descărcare rapidă (Linux/Mac cu wget):
```bash
cd lib/
wget https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.45.3.0/sqlite-jdbc-3.45.3.0.jar
wget https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar
wget https://repo1.maven.org/maven2/org/slf4j/slf4j-simple/2.0.13/slf4j-simple-2.0.13.jar
wget https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar
```

---

## Compilare și rulare

### Linux / Mac
```bash
chmod +x compile.sh run.sh run-tests.sh
./compile.sh     # compilează în out/
./run.sh         # pornește aplicația
```

### Windows
```bat
compile.bat
run.bat
```

> **Notă:** Dacă `javac` nu este în PATH, scripturile detectează automat JDK-ul din `~/.jdks/` (IntelliJ). Altfel, setează variabila `JAVA_HOME`.

---

## Rulare teste JUnit

```bash
./run-tests.sh
```

Sau manual:
```bash
JAVAC=~/.jdks/openjdk-25.0.2/bin/javac
JAVA=~/.jdks/openjdk-25.0.2/bin/java

mkdir -p out-test
find src/test/java -name "*.java" > test-sources.txt
$JAVAC -encoding UTF-8 -d out-test -cp "out:lib/*" @test-sources.txt
rm test-sources.txt

$JAVA -cp "out-test:out:lib/sqlite-jdbc-3.45.3.0.jar:lib/slf4j-api-2.0.13.jar:lib/slf4j-simple-2.0.13.jar:lib/junit-platform-console-standalone-1.10.2.jar" \
  org.junit.platform.console.ConsoleLauncher \
  --scan-class-path --class-path=out-test:out
```

---

## Schema bazei de date

```
users
  ├── id (PK)
  ├── username (UNIQUE)
  ├── email (UNIQUE)
  ├── password_hash
  ├── role (BIDDER|SELLER|ADMIN)
  ├── balance, rating, permissions_level
  ├── street, city, country, postal_code
  └── created_at

categories
  ├── id (PK)
  ├── name (UNIQUE)
  └── description

products
  ├── id (PK)
  ├── seller_id --> users(id)
  ├── category_id --> categories(id)
  ├── title, description
  └── condition

auctions
  ├── id (PK)
  ├── product_id --> products(id)
  ├── type (STANDARD|DUTCH|SEALED)
  ├── starting_price, current_price
  ├── reserve_price (Standard), floor_price, price_drop_per_hour (Dutch)
  ├── start_time, end_time
  ├── status
  └── winner_id --> users(id)

bids
  ├── id (PK)
  ├── auction_id --> auctions(id)
  ├── bidder_id --> users(id)
  ├── amount
  ├── placed_at
  └── status

payments
  ├── id (PK)
  ├── auction_id --> auctions(id)
  ├── bidder_id --> users(id)
  ├── amount, method, status
  └── paid_at

reviews
  ├── id (PK)
  ├── auction_id --> auctions(id)
  ├── reviewer_id --> users(id)
  ├── reviewee_id --> users(id)
  ├── rating (1-5), comment
  └── created_at
```

---

## Mapare cerințe → implementare

| Cerință | Implementare în cod |
|---------|---------------------|
| Min. 2 ierarhii de moștenire | `User` → `Bidder`, `Seller`, `Admin` · `Auction` → `StandardAuction`, `DutchAuction`, `SealedBidAuction` |
| Min. 10 clase model | 15 clase: `User`(abstract), `Bidder`, `Seller`, `Admin`, `Auction`(abstract), `StandardAuction`, `DutchAuction`, `SealedBidAuction`, `Product`, `Category`, `Bid`, `Payment`, `Review`, `Address` + enums |
| Min. 1 enum (cer 6) | `UserRole`, `AuctionStatus`, `BidStatus`, `PaymentStatus`, `PaymentMethod`, `ProductCondition` |
| Min. 1 interfață (cer 3) | `Identifiable<ID>`, `Printable`, `Auditable` |
| Min. 3 colecții | `HashMap<Long,User>` (UserService), `ArrayList<Bid>` (BidService), `HashSet<Category>` (CategoryService) |
| Min. 1 colecție sortată | `TreeMap<Long,Auction>` + `TreeSet<Auction>` cu `AuctionEndTimeComparator` (AuctionService) |
| `Comparator` explicit | `AuctionEndTimeComparator.java` — reutilizat în `TreeSet` |
| `LinkedList` coadă notificări | `AuctionService.recentNotifications` |
| Min. 12 acțiuni meniu (cer 20+) | Opțiunile 4–23 în `Main.java` |
| Schema DB + CRUD 5+ entități | `DatabaseConfig.initSchema()` · repository complet pentru User, Product, Auction, Bid, Category, Payment, Review |
| `GenericRepository<T,ID>` | `repository/GenericRepository.java` |
| Singleton | `DatabaseConfig` + `AuditService` (double-checked locking) |
| Audit CSV ISO-8601 | `AuditService.log()` → `data/audit.csv` |
| JUnit 5 min. 10 teste | 32 teste în `UserServiceTest`, `BidServiceTest`, `AuctionServiceTest`, `InputValidatorTest` |
| Streams API min. 5 utilizări | 6 utilizări în `ReportService` (filter+map, groupingBy+counting, groupingBy+summingDouble, reduce, sorted+limit, toMap) |
| Export CSV/JSON | `ExportService.exportAuctionsCsv()` + `exportBidsJson()` → folder `exports/` |
| SLF4J logging | Logger în fiecare clasă service/repository/config; mesajele UI rămân `System.out` |
| `try-with-resources` | Toate `Connection`, `PreparedStatement`, `ResultSet` din repository |
| `equals()` / `hashCode()` | `Category`, `User`, `Product`, `Bid`, `Payment`, `Review` |
| Excepții custom | `EntityNotFoundException`, `InvalidBidException`, `AuctionStateException`, `ValidationException` |
| `InputValidator` | `util/InputValidator.java` — email regex, username, parolă, sume, date |
| Seed demo data | `DatabaseConfig.seedDemoData()` — 3 useri, 3 categorii, 2 produse, 2 licitații |

---

## Exemple de utilizare (pas cu pas)

### Exemplu 1: Înregistrare și login ca Bidder
```
1. Iesire
2. Autentificare
1. Inregistrare utilizator

  Username: ionpop
  Email: ion@example.com
  Parola: secret123
  Tip cont: 1. Bidder  2. Seller
  Alegere: 1
  [OK] Cont creat cu succes!
```

### Exemplu 2: Crearea unei licitații Standard ca Seller
```
Login ca seller1 / parola123
→ 14. Creeaza produs nou
  Titlu: Laptop Dell XPS
  Descriere: ...
  Stare: 1 (NOU)
  ID categorie: 1
  [OK] Produs creat! ID: 3

→ 15. Creeaza licitatie
  ID produs: 3
  Pret de start: 1500
  Ore: 48
  Tip: 1 (Standard)
  Pret rezerva: 1800
  [OK] Licitatie creata! ID: 3
```

### Exemplu 3: Plasare ofertă ca Bidder
```
Login ca bidder1 / parola123
→ 4. Plaseaza oferta
  ID licitatie: 3
  Suma ofertei: 2000
  [OK] Oferta de 2000 RON plasata cu succes!
```

### Exemplu 4: Plată licitație câștigată
```
→ 11. Licitatiile castigate
  [Standard #3] Laptop Dell XPS | ...

→ 12. Plateste o licitatie castigata
  ID licitatie: 3
  Metoda: 1 (Card)
  [OK] Plata de 2000.00 RON procesata!
```

### Exemplu 5: Rapoarte Admin
```
Login ca admin1 / parola123
→ 19. Raport: top bidderi
=== TOP 5 BIDDERI DUPA TOTAL CHELTUIT ===
  1. bidder1 - 2000.00 RON

→ 22. Export licitatii CSV
  [OK] Export salvat: exports/auctions_20260523_140000.csv
```

---

## Bonusuri implementate

| Bonus | Locație |
|-------|---------|
| JUnit 5 — 32 teste | `src/test/java/com/auction/service/` |
| Streams API — 6 utilizări | `ReportService.java` (toate metodele) |
| Export CSV | `ExportService.exportAuctionsCsv()` |
| Export JSON manual (fără bibliotecă) | `ExportService.exportBidsJson()` |
| SLF4J + slf4j-simple | Toate clasele service/repository/config |
| Audit CSV ISO-8601 | `AuditService.java` → `data/audit.csv` |
| Seed demo data | `DatabaseConfig.seedDemoData()` |
| `Comparator<Auction>` explicit | `util/AuctionEndTimeComparator.java` |
| Double-checked locking singleton | `DatabaseConfig` + `AuditService` |
| SHA-256 pentru parole | `DatabaseConfig.hashPassword()` |
