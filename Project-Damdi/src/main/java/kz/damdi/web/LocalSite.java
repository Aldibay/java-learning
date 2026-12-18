package kz.damdi.web;

import com.sun.net.httpserver.*;

import kz.damdi.application.*;
import kz.damdi.domain.Place;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/** Доступ только с этого компьютера. Сайт читает тот же каталог, что и Swing. */
public final class LocalSite implements AutoCloseable {
    private final Catalog catalog;
    private final ExecutorService workers = Executors.newFixedThreadPool(4);
    private HttpServer server;

    public LocalSite(Catalog catalog) {
        this.catalog = catalog;
    }

    public synchronized URI start(int port) throws IOException {
        if (server == null) {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 32);
            server.createContext("/", this::handle);
            server.setExecutor(workers);
            server.start();
        }
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    private void handle(HttpExchange x) throws IOException {
        try (x) {
            x.getResponseHeaders()
                    .set(
                            "Content-Security-Policy",
                            "default-src 'self'; base-uri 'none'; frame-ancestors 'none';"
                                + " form-action 'self'");
            x.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            if (!"GET".equals(x.getRequestMethod())) {
                x.getResponseHeaders().set("Allow", "GET");
                status(x, 405, "Доступен только просмотр.");
                return;
            }
            String path = x.getRequestURI().getPath();
            if (path.equals("/")) {
                try {
                    Search query = parse(x.getRequestURI().getRawQuery());
                    String html = Page.render(query, catalog.search(query));
                    x.getResponseHeaders().set("Cache-Control", "no-store");
                    send(x, 200, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
                } catch (IllegalArgumentException ex) {
                    status(x, 400, "Неверные параметры поиска.");
                } catch (StorageException ex) {
                    status(x, 503, "Каталог временно недоступен.");
                }
                return;
            }
            if (path.equals("/style.css")) resource(x, "/web/style.css", "text/css");
            else if (path.equals("/site.js")) resource(x, "/web/site.js", "text/javascript");
            else if (path.matches("/photos/[0-9]{1,2}\\.jpg")) resource(x, path, "image/jpeg");
            else status(x, 404, "Страница не найдена.");
        }
    }

    private static void resource(HttpExchange x, String path, String type) throws IOException {
        try (var file = LocalSite.class.getResourceAsStream(path)) {
            if (file == null) {
                status(x, 404, "Файл не найден.");
                return;
            }
            x.getResponseHeaders().set("Cache-Control", "private, max-age=3600");
            send(x, 200, type, file.readAllBytes());
        }
    }

    private static void status(HttpExchange x, int code, String msg) throws IOException {
        send(x, code, "text/plain; charset=utf-8", msg.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange x, int code, String type, byte[] bytes)
            throws IOException {
        x.getResponseHeaders().set("Content-Type", type);
        x.sendResponseHeaders(code, bytes.length);
        x.getResponseBody().write(bytes);
    }

    static Search parse(String query) {
        if (query == null) return Search.ALL;
        if (query.length() > 4096) throw new IllegalArgumentException();
        Map<String, String> params = new HashMap<>();
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2 && !parts[1].isEmpty())
                params.put(parts[0], URLDecoder.decode(parts[1], StandardCharsets.UTF_8));
        }
        return new Search(
                params.getOrDefault("q", ""),
                params.containsKey("kind") ? Place.Kind.valueOf(params.get("kind")) : null,
                params.getOrDefault("cuisine", ""),
                params.getOrDefault("district", ""),
                Integer.parseInt(params.getOrDefault("budget", "0")),
                Double.parseDouble(params.getOrDefault("rating", "0")),
                params.containsKey("open"),
                false,
                Search.Order.valueOf(params.getOrDefault("sort", "RATING")));
    }

    @Override
    public synchronized void close() {
        if (server != null) server.stop(0);
        workers.shutdownNow();
    }
}
