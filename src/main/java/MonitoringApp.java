import com.sun.net.httpserver.HttpServer;
import io.micrometer.prometheus.PrometheusConfig;
import io.micrometer.prometheus.PrometheusMeterRegistry;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;
import model.Guest;
import model.Room;
import repository.InMemoryBookingRepository;
import service.BookingService;

public class MonitoringApp {
    public static void main(String[] args) throws IOException {
        PrometheusMeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
        BookingService bookingService = new BookingService(new InMemoryBookingRepository(), registry);
        AtomicInteger counter = new AtomicInteger(1);

        Guest guest = new Guest("G1", "Ivan Ivanov");
        Room room101 = new Room("R1", "101");

        HttpServer server = HttpServer.create(new InetSocketAddress(8085), 0);

        server.createContext("/metrics", exchange -> {
            byte[] response = registry.scrape().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        });

        server.createContext("/book-ok", exchange -> {
            int num = counter.getAndIncrement();
            LocalDate in = LocalDate.now().plusDays(num * 5L);
            bookingService.bookRoom("B-" + num, guest, room101, in, in.plusDays(2));
            sendText(exchange, "OK: booking B-" + num + " created");
        });

        server.createContext("/book-occupied", exchange -> {
            LocalDate in = LocalDate.of(2026, 12, 20);
            LocalDate out = LocalDate.of(2026, 12, 25);
            try {
                bookingService.bookRoom("B-OCC-" + counter.getAndIncrement(), guest, room101, in, out);
                sendText(exchange, "First booking created. Refresh again to trigger OCCUPIED.");
            } catch (IllegalStateException e) {
                sendText(exchange, "WARN: " + e.getMessage());
            }
        });

        server.createContext("/book-error", exchange -> {
            try {
                LocalDate in = LocalDate.of(2026, 12, 25);
                LocalDate out = LocalDate.of(2026, 12, 20);
                bookingService.bookRoom("B-ERR", guest, room101, in, out);
            } catch (IllegalArgumentException e) {
                sendText(exchange, "ERROR: " + e.getMessage());
            }
        });

        server.start();
        System.out.println("MonitoringApp started on http://localhost:8085/metrics");
    }

    private static void sendText(com.sun.net.httpserver.HttpExchange exchange, String text) throws IOException {
        byte[] response = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(200, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }
}