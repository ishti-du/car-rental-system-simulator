# Car Rental System - Project Context

This document provides a foundational overview of the codebase to streamline future development and feature implementation.

## Project Overview
A Java-based Car Rental System Simulator that allows users to manage a car inventory, make reservations, and maintain data persistence via local serialization.

## Architecture & Code Structure

### 1. Model Layer (`src/main/java/com/crd/carrental/model/`)
- **`Car.java`**: Represents a car with a unique `id` and a `CarType`. Implements `Serializable`.
- **`Reservation.java`**: Represents a booking with a unique `id`, `carId`, `startTime`, and `endTime`. Implements `Serializable`.
- **`CarType.java`**: Enum defining car categories: `SEDAN`, `SUV`, `VAN`.

### 2. Service Layer (`src/main/java/com/crd/carrental/service/`)
- **`RentalService.java`**: The core engine of the system.
    - **Inventory Management**: `addCar(Car)`, `removeCar(String)`, `getCarCountsByType()`, `getCarById(String)`.
    - **Reservation Logic**: `reserveCar(...)` handles availability checks and prevents overlaps.
    - **Update Logic**: `updateReservation(...)` allows changing car type, start time, and duration while ensuring availability (handles self-conflict).
    - **Cancellation**: `cancelReservation(String)` and `findReservationsByPartialId(String)` (using `contains` matching).
    - **Persistence**: `saveData(String)` and `loadData(String)` using Java Serialization.
    - **Concurrency**: Methods are `synchronized` for thread safety.

### 3. Application Layer (`src/main/java/com/crd/carrental/`)
- **`CLIApp.java`**: Interactive command-line interface.
    - Loads data from `car_rental_data.ser` on startup.
    - Saves data after every mutating operation (`add`, `remove-car`, `reserve`, `update`, `cancel`).
    - Handles user input, date parsing, and error reporting.
    - `list-reservations` displays both car ID and its corresponding type.

### 4. Exception Layer (`src/main/java/com/crd/carrental/exception/`)
- **`NoAvailabilityException.java`**: Thrown when a reservation cannot be fulfilled due to lack of inventory or overlapping schedules.

## Core Mandates & Conventions

1.  **Car ID Uniqueness**: The system strictly enforces unique car IDs. Adding a car with an existing ID throws an `IllegalArgumentException`.
2.  **Car Removal**: A car **cannot** be removed if it has active reservations. Attempting to do so throws an `IllegalStateException`.
3.  **Partial ID Matching**: `cancel` and `update` commands support providing a partial reservation ID. The system matches using `contains` and requires the match to be **unique**. If multiple reservations match, the system must issue a warning and abort.
4.  **Data Persistence**: All mutations to the system state (Inventory or Reservations) **must** be followed by a call to `saveData` to ensure consistency on disk (`car_rental_data.ser`).
5.  **Testing**: Unit tests are located in `src/test/java/com/crd/carrental/service/RentalServiceTest.java`. Always verify new features with tests.

## Build & Execution
- **Build/Test**: `mvn clean test`
- **Run CLI**: `mvn exec:java -Dexec.mainClass="com.crd.carrental.CLIApp"`
- **Data File**: `car_rental_data.ser` (Binary serialization file in root).
