package com.clinic.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

// Reads input from the keyboard. Every method keeps asking until the input is valid,
// so a typo never crashes the program.
public class InputHelper {

    private static final Scanner scanner = new Scanner(System.in);

    public static String readText(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    // Text that cannot be left empty.
    public static String readRequiredText(String prompt) {
        while (true) {
            String text = readText(prompt);
            if (!text.isEmpty()) {
                return text;
            }
            System.out.println("This cannot be empty.");
        }
    }

    public static int readInt(String prompt) {
        while (true) {
            String text = readText(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    // Date typed as yyyy-mm-dd, e.g. 2026-12-21
    public static LocalDate readDate(String prompt) {
        while (true) {
            String text = readText(prompt + " (yyyy-mm-dd): ");
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Please use the format yyyy-mm-dd, e.g. 2026-12-21.");
            }
        }
    }

    // Time typed as hh:mm, e.g. 09:20
    public static LocalTime readTime(String prompt) {
        while (true) {
            String text = readText(prompt + " (hh:mm): ");
            try {
                return LocalTime.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Please use the format hh:mm, e.g. 09:20.");
            }
        }
    }
}
