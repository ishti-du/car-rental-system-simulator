package com.crd.carrental.service;

import com.crd.carrental.exception.NoAvailabilityException;
import com.crd.carrental.model.Car;
import com.crd.carrental.model.CarType;
import com.crd.carrental.model.Reservation;

import java.io.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class RentalService {
    private List<Car> inventory = new ArrayList<>();
    private List<Reservation> allReservations = new ArrayList<>();

    public synchronized void addCar(Car car) {
        if (inventory.stream().anyMatch(c -> c.getId().equals(car.getId()))) {
            throw new IllegalArgumentException("Car with ID " + car.getId() + " already exists.");
        }
        inventory.add(car);
    }

    public synchronized boolean removeCar(String carId) {
        boolean hasReservations = allReservations.stream()
                .anyMatch(res -> res.getCarId().equals(carId));
        if (hasReservations) {
            throw new IllegalStateException("Car " + carId + " has active reservations and cannot be removed. Cancel reservations first.");
        }
        return inventory.removeIf(car -> car.getId().equals(carId));
    }

    public synchronized Map<CarType, Long> getCarCountsByType() {
        Map<CarType, Long> counts = inventory.stream()
                .collect(Collectors.groupingBy(Car::getType, Collectors.counting()));
        
        // Ensure all types are represented even if count is 0
        for (CarType type : CarType.values()) {
            counts.putIfAbsent(type, 0L);
        }
        return counts;
    }

    /**
     * Reserves a car of a given type.
     * @param type The type of car to reserve (SEDAN, SUV, or VAN).
     * @param start The starting date and time of the reservation.
     * @param days The number of days for the reservation.
     * @return The created reservation.
     * @throws NoAvailabilityException If no car of the requested type is available for the given timeframe.
     */
    public synchronized Reservation reserveCar(CarType type, LocalDateTime start, int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Reservation duration must be at least 1 day.");
        }

        LocalDateTime end = start.plusDays(days);

        // 1. Find potential cars of the requested type
        List<Car> potentialCars = inventory.stream()
                .filter(car -> car.getType() == type)
                .collect(Collectors.toList());

        if (potentialCars.isEmpty()) {
            throw new NoAvailabilityException("No cars of type " + type + " found in the system.");
        }

        // 2. Search for an available car
        for (Car car : potentialCars) {
            boolean isBusy = allReservations.stream()
                    .filter(res -> res.getCarId().equals(car.getId()))
                    .anyMatch(res -> isOverlapping(res, start, end));

            if (!isBusy) {
                String reservationId = UUID.randomUUID().toString();
                Reservation newReservation = new Reservation(reservationId, car.getId(), start, end);
                allReservations.add(newReservation);
                return newReservation;
            }
        }

        throw new NoAvailabilityException("All " + type + "s are booked for the requested period.");
    }

    /**
     * Cancels an existing reservation.
     * @param reservationId The unique ID of the reservation to cancel.
     * @return true if the reservation was found and cancelled, false otherwise.
     */
    public synchronized boolean cancelReservation(String reservationId) {
        return allReservations.removeIf(res -> res.getId().equals(reservationId));
    }

    /**
     * Updates an existing reservation with new parameters.
     * @param reservationId The unique ID of the reservation to update.
     * @param newType The new car type requested.
     * @param newStart The new starting time.
     * @param newDays The new duration in days.
     * @return The updated reservation.
     * @throws NoAvailabilityException If no car is available for the new parameters.
     * @throws IllegalArgumentException If the reservation ID is not found.
     */
    public synchronized Reservation updateReservation(String reservationId, CarType newType, LocalDateTime newStart, int newDays) {
        Reservation oldRes = allReservations.stream()
                .filter(res -> res.getId().equals(reservationId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Reservation ID " + reservationId + " not found."));

        if (newDays <= 0) {
            throw new IllegalArgumentException("Reservation duration must be at least 1 day.");
        }

        // Temporarily remove to avoid self-conflict if car/type remains the same
        allReservations.remove(oldRes);

        try {
            LocalDateTime newEnd = newStart.plusDays(newDays);

            List<Car> potentialCars = inventory.stream()
                    .filter(car -> car.getType() == newType)
                    .collect(Collectors.toList());

            if (potentialCars.isEmpty()) {
                throw new NoAvailabilityException("No cars of type " + newType + " found in the system.");
            }

            for (Car car : potentialCars) {
                boolean isBusy = allReservations.stream()
                        .filter(res -> res.getCarId().equals(car.getId()))
                        .anyMatch(res -> isOverlapping(res, newStart, newEnd));

                if (!isBusy) {
                    Reservation updatedRes = new Reservation(reservationId, car.getId(), newStart, newEnd);
                    allReservations.add(updatedRes);
                    return updatedRes;
                }
            }
            throw new NoAvailabilityException("All " + newType + "s are booked for the requested period.");
        } catch (Exception e) {
            allReservations.add(oldRes); // Restore old reservation
            throw e;
        }
    }

    public synchronized List<Reservation> findReservationsByPartialId(String partialId) {
        return allReservations.stream()
                .filter(res -> res.getId().contains(partialId))
                .collect(Collectors.toList());
    }

    private boolean isOverlapping(Reservation existing, LocalDateTime start, LocalDateTime end) {
        // Two time ranges overlap if (StartA < EndB) AND (EndA > StartB)
        return start.isBefore(existing.getEndTime()) && end.isAfter(existing.getStartTime());
    }

    // Added for testing/visibility
    public synchronized List<Reservation> getAllReservations() {
        return new ArrayList<>(allReservations);
    }

    public synchronized Optional<Car> getCarById(String carId) {
        return inventory.stream()
                .filter(car -> car.getId().equals(carId))
                .findFirst();
    }

    public synchronized void saveData(String filename) throws IOException {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(filename))) {
            oos.writeObject(inventory);
            oos.writeObject(allReservations);
        }
    }

    @SuppressWarnings("unchecked")
    public synchronized void loadData(String filename) throws IOException, ClassNotFoundException {
        File file = new File(filename);
        if (!file.exists()) return;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            inventory = (List<Car>) ois.readObject();
            allReservations = (List<Reservation>) ois.readObject();
        }
    }
}
