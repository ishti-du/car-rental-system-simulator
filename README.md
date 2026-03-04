# Car Rental System Simulation

A thread-safe, Java-based car rental system simulator that supports inventory management, reservation processing with overlap detection, partial ID matching, and data persistence.

## Project Structure

```text
/src/main/java/com/crd/carrental/
├── exception/
│   └── NoAvailabilityException.java  # Custom exception for booking failures
├── model/
│   ├── Car.java                     # Car entity (ID, CarType)
│   ├── CarType.java                 # Enum: SEDAN, SUV, VAN
│   └── Reservation.java             # Reservation entity (ID, CarID, Start/End times)
└── service/
    └── RentalService.java           # Core business logic
/src/test/java/com/crd/carrental/service/
├── RentalServiceTest.java           # JUnit 5 tests
└── ManualTestRunner.java            # Standalone test runner (no dependencies)
```

## System Design

- **Thread Safety:** `RentalService` uses `synchronized` methods to ensure atomic updates to the in-memory inventory and reservation lists during concurrent access.
- **Overlap Detection:** The system prevents double-booking using the logic: `(RequestedStart < ExistingEnd) AND (RequestedEnd > ExistingStart)`.
- **Unique Identifiers:** Reservations are assigned a unique UUID upon creation.
- **Partial ID Matching:** Both `cancel` and `update` commands support providing a partial reservation ID. The system matches using "contains" and requires the match to be unique.
- **Data Persistence:** The system automatically saves its state to `car_rental_data.ser` after every mutating command and loads it on startup.
- **ID Uniqueness:** Car IDs must be unique; attempting to add a duplicate ID will result in an error.
- **Removal Constraints:** A car cannot be removed from the system if it has active reservations. All associated reservations must be cancelled first.

## How to Run the CLI Simulator

You can interact with the system using a command-line interface.

1. **Build and Test (Maven):**
   ```bash
   mvn clean test
   ```

2. **Run the CLI (Maven):**
   ```bash
   mvn exec:java -Dexec.mainClass="com.crd.carrental.CLIApp"
   ```

### CLI Commands:
- `add <id> <type>` (e.g., `add S-1 SEDAN`)
- `remove-car <id>` (e.g., `remove-car S-1`)
- `car-counts` - Show how many cars are in the system per type.
- `reserve <type> <time> <days>` (e.g., `reserve SEDAN 2026-03-05T10:00 3`)
- `update <partialId> <type> <time> <days>` - Update an existing reservation.
- `cancel <partialId>` - Cancel a reservation by its ID (supports unique partial matches).
- `list-reservations` - Show all active reservations (displays car ID and type).
- `help` - Show all available commands.
- `exit` - Quit the simulator.

## How to Run Tests

### Option 1: Using Maven (Recommended)
If you have Maven installed, you can run the JUnit test suite with:
```bash
mvn test
```

### Option 2: Using the Manual Test Runner
If Maven is not available, use the provided standalone runner which has no external dependencies:

1. **Compile the project:**
   ```bash
   mkdir -p out
   javac -d out src/main/java/com/crd/carrental/exception/*.java \
                src/main/java/com/crd/carrental/model/*.java \
                src/main/java/com/crd/carrental/service/*.java \
                src/test/java/com/crd/carrental/service/ManualTestRunner.java
   ```

2. **Run the tests:**
   ```bash
   java -cp out com.crd.carrental.service.ManualTestRunner
   ```
