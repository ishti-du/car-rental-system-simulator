package com.crd.carrental.service;

import com.crd.carrental.exception.NoAvailabilityException;
import com.crd.carrental.model.Car;
import com.crd.carrental.model.CarType;
import com.crd.carrental.model.Reservation;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A simple standalone test runner that doesn't require JUnit or Maven.
 */
public class ManualTestRunner {

    public static void main(String[] args) {
        System.out.println("Starting Car Rental System Tests...");
        
        try {
            testSuccessfulReservation();
            testOverlappingReservationFailsWhenLimitReached();
            testReservationSucceedsIfAnotherCarOfSameTypeAvailable();
            testNoAvailabilityExceptionWhenAllCarsOfSameTypeAreBooked();
            testConsecutiveReservationsWorkSameCar();
            testInvalidDurationThrowsException();
            testCancelReservation();
            testDuplicateCarIdThrowsException();
            testCarCountsByType();
            testRemoveCarWithActiveReservations();
            testFindReservationsByPartialId();
            testUpdateReservation();
            testGetCarById();
            testSaveAndLoadData();

            System.out.println("\nALL TESTS PASSED SUCCESSFULLY!");
        } catch (Throwable e) {
            System.err.println("\nTEST FAILED!");
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static RentalService createService() {
        RentalService service = new RentalService();
        service.addCar(new Car("S-1", CarType.SEDAN));
        service.addCar(new Car("U-1", CarType.SUV));
        service.addCar(new Car("U-2", CarType.SUV));
        service.addCar(new Car("V-1", CarType.VAN));
        return service;
    }

    static void testSuccessfulReservation() {
        System.out.print("Testing Successful Reservation... ");
        RentalService service = createService();
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        Reservation res = service.reserveCar(CarType.SEDAN, start, 3);

        if (res == null) throw new RuntimeException("Reservation should not be null");
        if (!"S-1".equals(res.getCarId())) throw new RuntimeException("Wrong car assigned");
        if (!start.equals(res.getStartTime())) throw new RuntimeException("Wrong start time");
        System.out.println("PASSED");
    }

    static void testOverlappingReservationFailsWhenLimitReached() {
        System.out.print("Testing Overlap Failure... ");
        RentalService service = createService();
        LocalDateTime start1 = LocalDateTime.of(2026, 3, 5, 10, 0);
        service.reserveCar(CarType.SEDAN, start1, 3);

        LocalDateTime start2 = LocalDateTime.of(2026, 3, 6, 10, 0);
        try {
            service.reserveCar(CarType.SEDAN, start2, 2);
            throw new RuntimeException("Should have thrown NoAvailabilityException");
        } catch (NoAvailabilityException e) {
            System.out.println("PASSED");
        }
    }

    static void testReservationSucceedsIfAnotherCarOfSameTypeAvailable() {
        System.out.print("Testing Multiple Cars of Same Type... ");
        RentalService service = createService();
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        Reservation res1 = service.reserveCar(CarType.SUV, start, 3);
        Reservation res2 = service.reserveCar(CarType.SUV, start, 3);

        if (res1.getCarId().equals(res2.getCarId())) throw new RuntimeException("Should have assigned different cars");
        System.out.println("PASSED");
    }

    static void testNoAvailabilityExceptionWhenAllCarsOfSameTypeAreBooked() {
        System.out.print("Testing Full Booking Failure... ");
        RentalService service = createService();
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        service.reserveCar(CarType.SUV, start, 3);
        service.reserveCar(CarType.SUV, start, 3);

        try {
            service.reserveCar(CarType.SUV, start, 1);
            throw new RuntimeException("Should have thrown NoAvailabilityException");
        } catch (NoAvailabilityException e) {
            System.out.println("PASSED");
        }
    }

    static void testConsecutiveReservationsWorkSameCar() {
        System.out.print("Testing Back-to-Back Reservations... ");
        RentalService service = createService();
        LocalDateTime start1 = LocalDateTime.of(2026, 3, 5, 10, 0);
        LocalDateTime end1 = start1.plusDays(2);

        service.reserveCar(CarType.SEDAN, start1, 2);
        Reservation res2 = service.reserveCar(CarType.SEDAN, end1, 1);
        
        if (!"S-1".equals(res2.getCarId())) throw new RuntimeException("Should have used same car for consecutive slot");
        System.out.println("PASSED");
    }

    static void testInvalidDurationThrowsException() {
        System.out.print("Testing Invalid Duration... ");
        RentalService service = createService();
        try {
            service.reserveCar(CarType.SEDAN, LocalDateTime.now(), 0);
            throw new RuntimeException("Should have thrown IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            System.out.println("PASSED");
        }
    }

    static void testCancelReservation() {
        System.out.print("Testing Cancellation... ");
        RentalService service = createService();
        LocalDateTime start = LocalDateTime.of(2026, 3, 5, 10, 0);
        
        Reservation res = service.reserveCar(CarType.SEDAN, start, 3);
        if (res == null) throw new RuntimeException("Reservation should succeed first");

        try {
            service.reserveCar(CarType.SEDAN, start, 1);
            throw new RuntimeException("Second reservation should fail before cancellation");
        } catch (NoAvailabilityException expected) {
            // Success
        }

        boolean cancelled = service.cancelReservation(res.getId());
        if (!cancelled) throw new RuntimeException("Cancellation should return true");

        Reservation res2 = service.reserveCar(CarType.SEDAN, start, 1);
        if (res2 == null) throw new RuntimeException("Reservation should succeed after cancellation");
        if (!"S-1".equals(res2.getCarId())) throw new RuntimeException("Should have booked same car again after cancellation");

        System.out.println("PASSED");
    }

    static void testDuplicateCarIdThrowsException() {
        System.out.print("Testing Duplicate Car ID... ");
        RentalService service = createService();
        try {
            service.addCar(new Car("S-1", CarType.SEDAN));
            throw new RuntimeException("Should have thrown IllegalArgumentException for duplicate ID");
        } catch (IllegalArgumentException e) {
            System.out.println("PASSED");
        }
    }

    static void testCarCountsByType() {
        System.out.print("Testing Car Counts... ");
        RentalService service = createService();
        Map<CarType, Long> counts = service.getCarCountsByType();
        if (counts.get(CarType.SEDAN) != 1L) throw new RuntimeException("Wrong sedan count");
        if (counts.get(CarType.SUV) != 2L) throw new RuntimeException("Wrong suv count");
        if (counts.get(CarType.VAN) != 1L) throw new RuntimeException("Wrong van count");
        System.out.println("PASSED");
    }

    static void testRemoveCarWithActiveReservations() {
        System.out.print("Testing Restricted Car Removal... ");
        RentalService service = createService();
        service.reserveCar(CarType.SEDAN, LocalDateTime.now(), 3);
        try {
            service.removeCar("S-1");
            throw new RuntimeException("Should have thrown IllegalStateException for active reservation");
        } catch (IllegalStateException e) {
            // Success
        }
        
        service.removeCar("U-1"); // No reservations, should work
        if (service.getCarCountsByType().get(CarType.SUV) != 1L) throw new RuntimeException("SUV was not removed");
        System.out.println("PASSED");
    }

    static void testFindReservationsByPartialId() {
        System.out.print("Testing Partial ID Matching... ");
        RentalService service = createService();
        Reservation res = service.reserveCar(CarType.SEDAN, LocalDateTime.now(), 3);
        String partialId = res.getId().substring(4, 12);
        List<Reservation> matches = service.findReservationsByPartialId(partialId);
        if (matches.size() != 1 || !matches.get(0).getId().equals(res.getId())) {
            throw new RuntimeException("Partial match failed");
        }
        System.out.println("PASSED");
    }

    static void testUpdateReservation() {
        System.out.print("Testing Update Reservation... ");
        RentalService service = createService();
        LocalDateTime start = LocalDateTime.of(2026, 3, 10, 10, 0);
        Reservation res = service.reserveCar(CarType.SEDAN, start, 3);
        
        // Update to SUV and different time
        LocalDateTime newStart = LocalDateTime.of(2026, 3, 15, 10, 0);
        Reservation updated = service.updateReservation(res.getId(), CarType.SUV, newStart, 5);
        
        if (!updated.getId().equals(res.getId())) throw new RuntimeException("ID should remain the same after update");
        if (!updated.getStartTime().equals(newStart)) throw new RuntimeException("Start time not updated");
        
        Optional<Car> car = service.getCarById(updated.getCarId());
        if (car.isEmpty() || car.get().getType() != CarType.SUV) throw new RuntimeException("Car type not updated");
        System.out.println("PASSED");
    }

    static void testGetCarById() {
        System.out.print("Testing Get Car By ID... ");
        RentalService service = createService();
        Optional<Car> car = service.getCarById("V-1");
        if (car.isEmpty() || car.get().getType() != CarType.VAN) throw new RuntimeException("Could not find car by ID");
        System.out.println("PASSED");
    }

    static void testSaveAndLoadData() throws Exception {
        System.out.print("Testing Save and Load Data... ");
        String tempFile = "manual_test_persistence.ser";
        try {
            RentalService service = createService();
            service.reserveCar(CarType.VAN, LocalDateTime.now(), 5);
            service.saveData(tempFile);

            RentalService loadedService = new RentalService();
            loadedService.loadData(tempFile);

            if (loadedService.getCarCountsByType().get(CarType.VAN) != 1L) throw new RuntimeException("Inventory not loaded correctly");
            if (loadedService.getAllReservations().size() != 1) throw new RuntimeException("Reservations not loaded correctly");
            System.out.println("PASSED");
        } finally {
            new File(tempFile).delete();
        }
    }
}
