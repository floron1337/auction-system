package com.auction.util;

import java.io.PrintStream;
import java.util.Scanner;

public final class ConsoleMenu {
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleMenu(Scanner scanner, PrintStream out) {
        this.scanner = scanner;
        this.out = out;
    }

    public void printHeader(String title) {
        out.println("\n" + "=".repeat(50));
        out.println("  " + title);
        out.println("=".repeat(50));
    }

    public void printOption(int number, String text) {
        out.printf("  %2d. %s%n", number, text);
    }

    public void printLine() {
        out.println("-".repeat(50));
    }

    public void print(String msg) {
        out.println(msg);
    }

    public void printError(String msg) {
        out.println("  [!] " + msg);
    }

    public void printSuccess(String msg) {
        out.println("  [OK] " + msg);
    }

    public String readLine(String prompt) {
        out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    public int readInt(String prompt) {
        out.print(prompt);
        String line = scanner.hasNextLine() ? scanner.nextLine().trim() : "0";
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
