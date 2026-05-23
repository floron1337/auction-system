package com.auction.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Singleton pentru audit CSV
public final class AuditService {
    private static final Logger logger = LoggerFactory.getLogger(AuditService.class);
    private static final String AUDIT_FILE = "data/audit.csv";
    private static final DateTimeFormatter FMT = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private static volatile AuditService instance;

    private AuditService() {
        ensureFileExists();
    }

    public static AuditService getInstance() {
        if (instance == null) {
            synchronized (AuditService.class) {
                if (instance == null) {
                    instance = new AuditService();
                }
            }
        }
        return instance;
    }

    private void ensureFileExists() {
        try {
            var path = Path.of(AUDIT_FILE);
            Files.createDirectories(path.getParent());
            if (!Files.exists(path)) {
                Files.writeString(path, "action_name,timestamp\n", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            logger.error("Nu s-a putut crea fisierul de audit: {}", e.getMessage());
        }
    }

    public void log(String actionName) {
        String line = actionName + "," + LocalDateTime.now().format(FMT) + "\n";
        try (var writer = new FileWriter(AUDIT_FILE, StandardCharsets.UTF_8, true)) {
            writer.write(line);
        } catch (IOException e) {
            logger.error("Eroare la scrierea in audit.csv: {}", e.getMessage());
        }
    }
}
