package echo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;

import static java.nio.charset.StandardCharsets.UTF_8;

public final class EchoServer {

    private final HttpServer server;
    private final byte[] page;

    public EchoServer(int port) throws IOException {
        try (var in = EchoServer.class.getResourceAsStream("/static/index.html")) {
            this.page = in.readAllBytes();
        }
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        this.server.createContext("/", this::index);
        this.server.createContext("/echo", EchoServer::echo);
    }

    public void start() {
        this.server.start();
    }

    private void index(HttpExchange exchange) throws IOException {
        if (exchange.getRequestURI().getPath().equals("/")) send(exchange, 200, "text/html; charset=utf-8", this.page);
        else send(exchange, 404, "text/plain; charset=utf-8", "Not Found".getBytes(UTF_8));
    }

    private static void echo(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            exchange.getResponseHeaders().set("Allow", "POST");
            sendJson(exchange, 405, Map.of("error", "Method Not Allowed"));
            return;
        }
        Object parsed;
        try {
            parsed = Json.parse(new String(exchange.getRequestBody().readAllBytes(), UTF_8));
        } catch (Json.ParseException e) {
            sendJson(exchange, 400, Map.of("error", "Invalid JSON: " + e.getMessage()));
            return;
        }
        switch (parsed) {
            case Map<?, ?> map when map.get("message") instanceof String message -> {
                var response = new LinkedHashMap<String, Object>();
                response.put("message", message);
                response.put("length", message.codePointCount(0, message.length()));
                response.put("time", Instant.now().truncatedTo(ChronoUnit.MILLIS).toString());
                sendJson(exchange, 200, response);
            }
            case null, default ->
                    sendJson(exchange, 400, Map.of("error", "Body must be a JSON object with a string field \"message\""));
        }
    }

    private static void sendJson(HttpExchange exchange, int status, Map<String, ?> body) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", Json.stringify(body).getBytes(UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
