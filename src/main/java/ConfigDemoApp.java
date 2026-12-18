import config.ApplicationConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.LocalDate;
import model.Guest;
import model.Room;
import repository.InMemoryBookingRepository;
import service.BookingService;

public class ConfigDemoApp {
    public static void main(String[] args) {
        ApplicationConfig config = ApplicationConfig.loadFromSystem();
        BookingService service = new BookingService(
                new InMemoryBookingRepository(), new SimpleMeterRegistry(), config);
        if (true) {
            throw new RuntimeException("Simulated startup failure for rollback test");
        }

        Guest guest = new Guest("G1", "Ivan Ivanov");
        Room room = new Room("R1", "101");

        System.out.println("Environment: " + config.getEnvironment());
        System.out.println("Limits: maxGuests=" + config.getMaxGuestsPerRoom()
                + ", minNights=" + config.getMinStayNights());

        tryBooking(service, "B1", guest, room, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 21), 3);
        tryBooking(service, "B2", guest, room, LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 25), 2);

        String secret = System.getenv("HOTEL_ADMIN_SECRET");
        if (secret != null && !secret.isBlank()) {
            boolean cancelled = service.cancelBookingAsAdmin("B2", secret);
            System.out.println("Admin cancel operation status: " + cancelled);
        }
    }

    private static void tryBooking(BookingService service, String id, Guest guest, Room room,
                                   LocalDate in, LocalDate out, int guests) {
        try {
            service.bookRoom(id, guest, room, in, out, guests);
            System.out.println("Booking " + id + " (guests=" + guests + "): SUCCESS");
        } catch (Exception e) {
            System.out.println("Booking " + id + " (guests=" + guests + "): REJECTED -> " + e.getMessage());
        }
    }
}