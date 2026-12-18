package service;

import config.ApplicationConfig;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import model.Booking;
import model.Guest;
import model.Room;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.BookingRepository;

public class BookingService {
    private static final Logger logger = LoggerFactory.getLogger(BookingService.class);
    private final BookingRepository repository;
    private final ApplicationConfig config;
    private final Counter totalBookingsCounter;
    private final Counter successBookingsCounter;
    private final Counter occupiedRoomCounter;
    private final Counter errorBookingsCounter;

    public BookingService(BookingRepository repository) {
        this(repository, new SimpleMeterRegistry(),
                new ApplicationConfig("dev", 2, 1, "INFO", null));
    }

    public BookingService(BookingRepository repository, MeterRegistry meterRegistry) {
        this(repository, meterRegistry,
                new ApplicationConfig("dev", 2, 1, "INFO", null));
    }

    public BookingService(BookingRepository repository, MeterRegistry meterRegistry,
                          ApplicationConfig config) {
        this.repository = repository;
        this.config = config;
        this.totalBookingsCounter = Counter.builder("hotel_bookings_total")
                .description("Total number of room booking attempts")
                .register(meterRegistry);
        this.successBookingsCounter = Counter.builder("hotel_bookings_success_total")
                .description("Number of successful room bookings")
                .register(meterRegistry);
        this.occupiedRoomCounter = Counter.builder("hotel_bookings_occupied_total")
                .description("Attempts to book an already occupied room")
                .register(meterRegistry);
        this.errorBookingsCounter = Counter.builder("hotel_bookings_error_total")
                .description("Number of failed booking operations")
                .register(meterRegistry);
    }

    public Booking bookRoom(String id, Guest guest, Room room,
                            LocalDate checkIn, LocalDate checkOut, int guestsCount) {
        if (guestsCount <= 0 || guestsCount > config.getMaxGuestsPerRoom()) {
            errorBookingsCounter.increment();
            logger.error("Booking {} rejected: guestsCount={} exceeds maxGuestsPerRoom={}",
                    id, guestsCount, config.getMaxGuestsPerRoom());
            throw new IllegalArgumentException("The room's capacity has been exceeded (max. "
                    + config.getMaxGuestsPerRoom() + ")");
        }
        if (checkIn != null && checkOut != null) {
            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            if (nights < config.getMinStayNights()) {
                errorBookingsCounter.increment();
                logger.error("Booking {} rejected: stay {} nights is less than minStayNights={}",
                        id, nights, config.getMinStayNights());
                throw new IllegalArgumentException("Минимальный срок проживания: "
                        + config.getMinStayNights() + " сут.");
            }
        }
        return bookRoom(id, guest, room, checkIn, checkOut);
    }

    public Booking bookRoom(String id, Guest guest, Room room,
                            LocalDate checkIn, LocalDate checkOut) {
        totalBookingsCounter.increment();
        logger.info("Booking request received for room {} (id={}) from {} to {}",
                room.getRoomNumber(), room.getId(), checkIn, checkOut);

        if (checkIn == null || checkOut == null) {
            errorBookingsCounter.increment();
            logger.error("Booking {} failed: check-in or check-out date is null", id);
            throw new IllegalArgumentException("Даты не могут быть пустыми");
        }
        if (!checkOut.isAfter(checkIn)) {
            errorBookingsCounter.increment();
            logger.error("Booking {} failed: check-out date ({}) must be after check-in date ({})",
                    id, checkOut, checkIn);
            throw new IllegalArgumentException("Дата выезда должна быть позже даты заезда");
        }

        List<Booking> existingBookings = repository.findByRoomId(room.getId());
        for (Booking existing : existingBookings) {
            boolean overlaps = !checkIn.isAfter(existing.getCheckOutDate())
                    && !checkOut.isBefore(existing.getCheckInDate());
            if (overlaps) {
                occupiedRoomCounter.increment();
                logger.warn("Room {} is already booked from {} to {}",
                        room.getRoomNumber(), existing.getCheckInDate(),
                        existing.getCheckOutDate());
                throw new IllegalStateException("Номер " + room.getRoomNumber()
                        + " уже забронирован на указанный период c "
                        + existing.getCheckInDate() + " по " + existing.getCheckOutDate());
            }
        }

        Booking newBooking = new Booking(id, guest, room, checkIn, checkOut);
        repository.save(newBooking);
        successBookingsCounter.increment();
        logger.info("Booking {} for room {} created successfully", id, room.getRoomNumber());
        return newBooking;
    }

    public boolean cancelBookingAsAdmin(String bookingId, String providedSecret) {
        if (!config.isValidAdminSecret(providedSecret)) {
            logger.warn("Unauthorized admin cancel attempt for booking {}", bookingId);
            throw new SecurityException("Invalid admin secret");
        }
        logger.info("Admin cancelled booking {} in env={}", bookingId, config.getEnvironment());
        return true;
    }
}