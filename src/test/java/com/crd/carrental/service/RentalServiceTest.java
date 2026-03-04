package com.crd.carrental.service;

import com.crd.carrental.exception.NoAvailabilityException;
import com.crd.carrental.model.Car;
import com.crd.carrental.model.CarType;
import com.crd.carrental.model.Reservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RentalServiceTest {
    private RentalService rentalService;

    @BeforeEach
    void setUp() {
        rentalService = new RentalService();
        // Setup a small inventory
        rentalService.addCar(new Car("S-1", CarType.SEDAN));
        rentalService.addCar(new Car("U-1", CarType.SUV));
        rentalService.addCar(new Car("U-2", CarType.SUV));
        rentalService.addCar(new Car("V-1", CarType.VAN));
    }

    @Test
    void testSuccessfulReservation() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);

        assertNotNull(res);
        assertEquals("S-1", res.getCarId());
        assertEquals(start, res.getStartTime());
        assertEquals(start.plusDays(3), res.getEndTime());
    }

    @Test
    void testOverlappingReservationFailsWhenLimitReached() {
        LocalDateTime start1 = LocalDateTime.of(2026, 3, 5, 10, 0);
        // Reserve the only sedan
        rentalService.reserveCar(CarType.SEDAN, start1, 3);

        // Attempt to reserve a sedan in an overlapping timeframe
        LocalDateTime start2 = LocalDateTime.of(2026, 3, 6, 10, 0);
        assertThrows(NoAvailabilityException.class, () -> 
                rentalService.reserveCar(CarType.SEDAN, start2, 2));
    }

    @Test
    void testReservationSucceedsIfAnotherCarOfSameTypeAvailable() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        // Reserve first SUV
        Reservation res1 = rentalService.reserveCar(CarType.SUV, start, 3);
        // Reserve second SUV during same timeframe
        Reservation res2 = rentalService.reserveCar(CarType.SUV, start, 3);

        assertNotNull(res1);
        assertNotNull(res2);
        assertNotEquals(res1.getCarId(), res2.getCarId());
    }

    @Test
    void testNoAvailabilityExceptionWhenAllCarsOfSameTypeAreBooked() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        rentalService.reserveCar(CarType.SUV, start, 3); // U-1
        rentalService.reserveCar(CarType.SUV, start, 3); // U-2

        assertThrows(NoAvailabilityException.class, () -> 
                rentalService.reserveCar(CarType.SUV, start, 1));
    }

    @Test
    void testConsecutiveReservationsWorkSameCar() {
        LocalDateTime start1 = LocalDateTime.of(2026, 3, 5, 10, 0);
        LocalDateTime end1 = start1.plusDays(2); // Ends 2026-03-07T10:00

        // First reservation for S-1
        rentalService.reserveCar(CarType.SEDAN, start1, 2);

        // Second reservation starting exactly when the first one ends
        Reservation res2 = rentalService.reserveCar(CarType.SEDAN, end1, 1);
        
        assertNotNull(res2);
        assertEquals("S-1", res2.getCarId());
    }

    @Test
    void testInvalidDurationThrowsException() {
        LocalDateTime start = LocalDateTime.now();
        assertThrows(IllegalArgumentException.class, () -> 
                rentalService.reserveCar(CarType.SEDAN, start, 0));
        assertThrows(IllegalArgumentException.class, () -> 
                rentalService.reserveCar(CarType.SEDAN, start, -1));
    }

    @Test
    void testCancelReservationFreesUpCar() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        // Reserve the only sedan
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);
        assertNotNull(res);
        
        // Try to reserve again (should fail)
        assertThrows(NoAvailabilityException.class, () -> 
                rentalService.reserveCar(CarType.SEDAN, start, 1));
        
        // Cancel the reservation
        boolean cancelled = rentalService.cancelReservation(res.getId());
        assertTrue(cancelled);
        
        // Try to reserve again (should succeed now)
        Reservation res2 = rentalService.reserveCar(CarType.SEDAN, start, 1);
        assertNotNull(res2);
        assertEquals("S-1", res2.getCarId());
    }

    @Test
    void testCancelNonExistentReservationReturnsFalse() {
        boolean cancelled = rentalService.cancelReservation("non-existent-id");
        assertFalse(cancelled);
    }

    @Test
    void testCarCountsByType() {
        Map<CarType, Long> counts = rentalService.getCarCountsByType();
        assertEquals(1L, counts.get(CarType.SEDAN));
        assertEquals(2L, counts.get(CarType.SUV));
        assertEquals(1L, counts.get(CarType.VAN));
        
        rentalService.addCar(new Car("S-2", CarType.SEDAN));
        counts = rentalService.getCarCountsByType();
        assertEquals(2L, counts.get(CarType.SEDAN));
    }

    @Test
    void testRemoveCar() {
        assertTrue(rentalService.removeCar("S-1"));
        assertFalse(rentalService.removeCar("S-1")); // Already removed
        
        Map<CarType, Long> counts = rentalService.getCarCountsByType();
        assertEquals(0L, counts.get(CarType.SEDAN));
    }

    @Test
    void testRemoveCarWithActiveReservationsThrowsException() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        rentalService.reserveCar(CarType.SEDAN, start, 3); // Reserved S-1

        assertThrows(IllegalStateException.class, () -> 
                rentalService.removeCar("S-1"));
        
        // Verify car still exists
        assertTrue(rentalService.getCarById("S-1").isPresent());
    }

    @Test
    void testDuplicateCarIdThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> 
                rentalService.addCar(new Car("S-1", CarType.SEDAN)));
    }

    @Test
    void testFindReservationsByPartialId() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);
        String fullId = res.getId();
        
        // Test prefix matching
        List<Reservation> matchesPrefix = rentalService.findReservationsByPartialId(fullId.substring(0, 8));
        assertEquals(1, matchesPrefix.size());
        assertEquals(fullId, matchesPrefix.get(0).getId());

        // Test middle matching
        List<Reservation> matchesMiddle = rentalService.findReservationsByPartialId(fullId.substring(8, 16));
        assertEquals(1, matchesMiddle.size());
        assertEquals(fullId, matchesMiddle.get(0).getId());

        // Test suffix matching
        List<Reservation> matchesSuffix = rentalService.findReservationsByPartialId(fullId.substring(fullId.length() - 8));
        assertEquals(1, matchesSuffix.size());
        assertEquals(fullId, matchesSuffix.get(0).getId());
        
        List<Reservation> noMatches = rentalService.findReservationsByPartialId("invalid-string-that-should-not-be-there");
        assertTrue(noMatches.isEmpty());
    }

    @Test
    void testUpdateReservationSuccessful() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);
        String resId = res.getId();

        // Update to SUV and different time
        LocalDateTime newStart = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation updated = rentalService.updateReservation(resId, CarType.SUV, newStart, 5);

        assertNotNull(updated);
        assertEquals(resId, updated.getId());
        // Verify car is an SUV (U-1 or U-2)
        assertTrue(updated.getCarId().startsWith("U-"));
        assertEquals(newStart, updated.getStartTime());
        assertEquals(newStart.plusDays(5), updated.getEndTime());
    }

    @Test
    void testUpdateReservationSameCarTypeTimeShift() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);
        String resId = res.getId();

        // Update same car type but overlapping with old timeframe
        LocalDateTime newStart = LocalDateTime.of(2026, 3, 6, 10, 0);
        Reservation updated = rentalService.updateReservation(resId, CarType.SEDAN, newStart, 2);

        assertNotNull(updated);
        assertEquals(resId, updated.getId());
        assertEquals("S-1", updated.getCarId());
    }

    @Test
    void testUpdateReservationFailureRestoresOld() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = rentalService.reserveCar(CarType.SEDAN, start, 3);
        String resId = res.getId();

        // Reserve the only VAN
        rentalService.reserveCar(CarType.VAN, start, 10);

        // Attempt to update SEDAN reservation to a VAN during same time
        assertThrows(NoAvailabilityException.class, () ->
                rentalService.updateReservation(resId, CarType.VAN, start, 5));

        // Verify old reservation is still there
        List<Reservation> reservations = rentalService.getAllReservations();
        assertTrue(reservations.stream().anyMatch(r -> r.getId().equals(resId) && r.getCarId().equals("S-1")));
    }

    @Test
    void testGetCarById() {
        Optional<Car> car = rentalService.getCarById("S-1");
        assertTrue(car.isPresent());
        assertEquals(CarType.SEDAN, car.get().getType());

        Optional<Car> nonExistent = rentalService.getCarById("NON-EXISTENT");
        assertFalse(nonExistent.isPresent());
    }

    @Test
    void testSaveAndLoadData(@TempDir Path tempDir) throws IOException, ClassNotFoundException {
        File tempFile = tempDir.resolve("test_data.ser").toFile();
        String filePath = tempFile.getAbsolutePath();
        
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        rentalService.reserveCar(CarType.SEDAN, start, 3);
        
        rentalService.saveData(filePath);
        
        RentalService newService = new RentalService();
        newService.loadData(filePath);
        
        assertEquals(rentalService.getCarCountsByType(), newService.getCarCountsByType());
        assertEquals(rentalService.getAllReservations().size(), newService.getAllReservations().size());
        assertEquals(rentalService.getAllReservations().get(0).getId(), newService.getAllReservations().get(0).getId());
    }
}
