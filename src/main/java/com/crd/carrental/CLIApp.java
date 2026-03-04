package com.crd.carrental;

import com.crd.carrental.exception.NoAvailabilityException;
import com.crd.carrental.model.Car;
import com.crd.carrental.model.CarType;
import com.crd.carrental.model.Reservation;
import com.crd.carrental.service.RentalService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class CLIApp {
    private static final RentalService rentalService = new RentalService();
    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final String DATA_FILE = "car_rental_data.ser";

    public static void main(String[] args) {
        System.out.println("=== Car Rental System Simulator ===");
        
        try {
            rentalService.loadData(DATA_FILE);
            System.out.println("Data loaded from " + DATA_FILE);
        } catch (Exception e) {
            System.out.println("Could not load data: " + e.getMessage());
        }

        printHelp();

        boolean running = true;
        while (running) {
            System.out.print("> ");
            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;

            String[] parts = input.split("\\s+");
            String command = parts[0].toLowerCase();

            try {
                switch (command) {
                    case "add":
                        handleAddCar(parts);
                        saveData();
                        break;
                    case "remove-car":
                        handleRemoveCar(parts);
                        saveData();
                        break;
                    case "car-counts":
                        handleCarCounts();
                        break;
                    case "reserve":
                        handleReserve(parts);
                        saveData();
                        break;
                    case "update":
                        handleUpdate(parts);
                        saveData();
                        break;
                    case "cancel":
                        handleCancel(parts);
                        saveData();
                        break;
                    case "list-reservations":
                        handleListReservations();
                        break;
                    case "help":
                        printHelp();
                        break;
                    case "exit":
                        running = false;
                        System.out.println("Exiting... Goodbye!");
                        break;
                    default:
                        System.out.println("Unknown command. Type 'help' for available commands.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void saveData() {
        try {
            rentalService.saveData(DATA_FILE);
        } catch (Exception e) {
            System.out.println("Warning: Failed to save data: " + e.getMessage());
        }
    }

    private static void printHelp() {
        System.out.println("Available commands:");
        System.out.println("  add <id> <type>               - Add a car (Types: SEDAN, SUV, VAN)");
        System.out.println("  remove-car <id>               - Remove a car from the system");
        System.out.println("  car-counts                    - See how many cars are per type");
        System.out.println("  reserve <type> <time> <days>  - Reserve a car (Time format: 2026-03-05T10:00)");
        System.out.println("  update <partialId> <type> <time> <days> - Update an existing reservation");
        System.out.println("  cancel <partialId>            - Cancel an existing reservation (unique partial ID)");
        System.out.println("  list-reservations             - Show all active reservations");
        System.out.println("  help                          - Show this menu");
        System.out.println("  exit                          - Quit the simulator");
    }

    private static void handleAddCar(String[] parts) {
        if (parts.length < 3) {
            System.out.println("Usage: add <id> <type>");
            return;
        }
        String id = parts[1];
        CarType type;
        try {
            type = CarType.valueOf(parts[2].toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid CarType. Use: SEDAN, SUV, or VAN.");
            return;
        }
        rentalService.addCar(new Car(id, type));
        System.out.println("Car added: " + id + " [" + type + "]");
    }

    private static void handleRemoveCar(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: remove-car <id>");
            return;
        }
        String id = parts[1];
        try {
            if (rentalService.removeCar(id)) {
                System.out.println("Car " + id + " removed successfully.");
            } else {
                System.out.println("Car ID not found.");
            }
        } catch (IllegalStateException e) {
            System.out.println("Failed to remove car: " + e.getMessage());
        }
    }

    private static void handleCarCounts() {
        Map<CarType, Long> counts = rentalService.getCarCountsByType();
        System.out.println("Car counts by type:");
        counts.forEach((type, count) -> System.out.println("  " + type + ": " + count));
    }

    private static void handleReserve(String[] parts) {
        if (parts.length < 4) {
            System.out.println("Usage: reserve <type> <time> <days>");
            return;
        }
        CarType type;
        try {
            type = CarType.valueOf(parts[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid CarType. Use: SEDAN, SUV, or VAN.");
            return;
        }

        LocalDateTime start;
        try {
            start = LocalDateTime.parse(parts[2], formatter);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid time format. Use: YYYY-MM-DDTHH:MM (e.g., 2026-03-05T10:00)");
            return;
        }

        int days;
        try {
            days = Integer.parseInt(parts[3]);
        } catch (NumberFormatException e) {
            System.out.println("Days must be a number.");
            return;
        }

        try {
            Reservation res = rentalService.reserveCar(type, start, days);
            System.out.println("Reservation Successful!");
            System.out.println("  ID:     " + res.getId());
            System.out.println("  Car:    " + res.getCarId());
            System.out.println("  Period: " + res.getStartTime() + " to " + res.getEndTime());
        } catch (NoAvailabilityException e) {
            System.out.println("Failed: " + e.getMessage());
        }
    }

    private static void handleUpdate(String[] parts) {
        if (parts.length < 5) {
            System.out.println("Usage: update <partialId> <newType> <newTime> <newDays>");
            return;
        }
        String partialId = parts[1];
        List<Reservation> matches = rentalService.findReservationsByPartialId(partialId);

        if (matches.isEmpty()) {
            System.out.println("No reservation found matching ID: " + partialId);
            return;
        } else if (matches.size() > 1) {
            System.out.println("Warning: Multiple reservations found matching '" + partialId + "'. Please provide a more specific ID.");
            for (Reservation res : matches) {
                System.out.println("  - " + res.getId());
            }
            return;
        }

        String fullId = matches.get(0).getId();

        CarType type;
        try {
            type = CarType.valueOf(parts[2].toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid CarType. Use: SEDAN, SUV, or VAN.");
            return;
        }

        LocalDateTime start;
        try {
            start = LocalDateTime.parse(parts[3], formatter);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid time format. Use: YYYY-MM-DDTHH:MM (e.g., 2026-03-05T10:00)");
            return;
        }

        int days;
        try {
            days = Integer.parseInt(parts[4]);
        } catch (NumberFormatException e) {
            System.out.println("Days must be a number.");
            return;
        }

        try {
            Reservation updated = rentalService.updateReservation(fullId, type, start, days);
            System.out.println("Reservation updated successfully!");
            System.out.println("  ID:     " + updated.getId());
            System.out.println("  Car:    " + updated.getCarId());
            System.out.println("  Period: " + updated.getStartTime() + " to " + updated.getEndTime());
        } catch (NoAvailabilityException e) {
            System.out.println("Failed to update: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleCancel(String[] parts) {
        if (parts.length < 2) {
            System.out.println("Usage: cancel <partialId>");
            return;
        }
        String partialId = parts[1];
        List<Reservation> matches = rentalService.findReservationsByPartialId(partialId);

        if (matches.isEmpty()) {
            System.out.println("No reservation found matching ID: " + partialId);
        } else if (matches.size() > 1) {
            System.out.println("Warning: Multiple reservations found matching '" + partialId + "'. Please provide a more specific ID.");
            for (Reservation res : matches) {
                System.out.println("  - " + res.getId());
            }
        } else {
            String fullId = matches.get(0).getId();
            if (rentalService.cancelReservation(fullId)) {
                System.out.println("Reservation " + fullId + " cancelled successfully.");
            } else {
                System.out.println("Error cancelling reservation.");
            }
        }
    }

    private static void handleListReservations() {
        var reservations = rentalService.getAllReservations();
        if (reservations.isEmpty()) {
            System.out.println("No active reservations.");
        } else {
            System.out.println("Active Reservations:");
            for (Reservation res : reservations) {
                String carInfo = res.getCarId();
                var carOpt = rentalService.getCarById(res.getCarId());
                if (carOpt.isPresent()) {
                    carInfo += " [" + carOpt.get().getType() + "]";
                }
                System.out.println("  - " + res.getId() + " | Car: " + carInfo + " | " + res.getStartTime() + " -> " + res.getEndTime());
            }
        }
    }
}
