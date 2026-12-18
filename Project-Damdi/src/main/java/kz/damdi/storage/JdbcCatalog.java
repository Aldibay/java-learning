package kz.damdi.storage;

import kz.damdi.application.*;
import kz.damdi.domain.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalTime;
import java.util.*;

/** Один встроенный файл H2. У каждого параллельного запроса своё JDBC-соединение. */
public final class JdbcCatalog implements PlaceRepository, Favorites, AutoCloseable {
    private static final String FIELDS =
            "kind, title, cuisine, district, address, price, rating, opens, closes, special,"
                + " description, photo";
    private final String url;
    private final Connection anchor;

    public JdbcCatalog(Path file) {
        String path = file.toAbsolutePath().normalize().toString();
        if (path.contains(";"))
            throw new IllegalArgumentException("Выберите папку без точки с запятой.");
        url = "jdbc:h2:file:" + path + ";DB_CLOSE_ON_EXIT=FALSE";
        try {
            anchor = connect();
            try {
                initialize(anchor);
            } catch (Exception e) {
                anchor.close();
                throw e;
            }
        } catch (SQLException | IOException e) {
            throw new StorageException(
                    "Не удалось открыть каталог. Проверьте права на папку и закройте вторую копию"
                        + " приложения.",
                    e);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    private static void initialize(Connection db) throws SQLException, IOException {
        try (Statement s = db.createStatement()) {
            s.execute(
                    """
CREATE TABLE IF NOT EXISTS places (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind VARCHAR(12) NOT NULL CHECK(kind IN ('RESTAURANT','CAFE')),
    title VARCHAR_IGNORECASE(60) NOT NULL, cuisine VARCHAR(40) NOT NULL,
    district VARCHAR(40) NOT NULL, address VARCHAR_IGNORECASE(100) NOT NULL,
    price INT NOT NULL CHECK(price BETWEEN 1 AND 1000000),
    rating DECIMAL(2,1) NOT NULL CHECK(rating BETWEEN 0 AND 5),
    opens TIME NOT NULL, closes TIME NOT NULL, special VARCHAR(80) NOT NULL,
    description VARCHAR(400) NOT NULL, photo INT NOT NULL CHECK(photo BETWEEN 1 AND 15),
    UNIQUE(title, address))
""");
            s.execute(
                    """
                    CREATE TABLE IF NOT EXISTS favorites (
                        place_id BIGINT PRIMARY KEY REFERENCES places(id) ON DELETE CASCADE,
                        added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL)
                    """);
            s.execute("CREATE TABLE IF NOT EXISTS migrations (version INT PRIMARY KEY)");
            try (ResultSet rs = s.executeQuery("SELECT version FROM migrations WHERE version=1")) {
                if (rs.next()) return;
            }
            // Маркер и исходные записи фиксируются вместе. Пустой после удаления каталог остаётся
            // пустым.
            db.setAutoCommit(false);
            try (InputStream in = JdbcCatalog.class.getResourceAsStream("/demo.tsv")) {
                if (in == null) throw new IOException("Нет ресурса demo.tsv");
                try (var reader =
                        new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.isBlank() || line.startsWith("#")) continue;
                        String[] a = line.split("\t");
                        var info =
                                new Place.Info(
                                        a[1],
                                        a[2],
                                        a[3],
                                        a[4],
                                        Integer.parseInt(a[5]),
                                        Double.parseDouble(a[6]),
                                        Hours.parse(a[7], a[8]),
                                        a[9],
                                        a[10],
                                        Integer.parseInt(a[11]));
                        insert(db, Place.create(0, Place.Kind.valueOf(a[0]), info));
                    }
                }
                s.executeUpdate("INSERT INTO migrations VALUES (1)");
                db.commit();
            } catch (Exception e) {
                db.rollback();
                throw e;
            } finally {
                db.setAutoCommit(true);
            }
        }
    }

    @FunctionalInterface
    private interface SqlTask<T> {
        T run(Connection c) throws SQLException;
    }

    private <T> T execute(SqlTask<T> task) {
        try (Connection c = connect()) {
            return task.run(c);
        } catch (SQLException e) {
            String message = "Не удалось выполнить запрос к базе данных.";
            if ("23505".equals(e.getSQLState()))
                message = "Заведение с таким названием и адресом уже есть.";
            if ("23506".equals(e.getSQLState())) message = "Заведение уже удалено.";
            throw new StorageException(message, e);
        }
    }

    @Override
    public List<Entry> all() {
        return execute(
                c -> {
                    var entries = new ArrayList<Entry>();
                    String sql =
                            "SELECT p.*, f.place_id IS NOT NULL AS saved FROM places p "
                                    + "LEFT JOIN favorites f ON f.place_id=p.id ORDER BY p.id";
                    try (Statement s = c.createStatement();
                            ResultSet r = s.executeQuery(sql)) {
                        while (r.next()) {
                            var info =
                                    new Place.Info(
                                            r.getString("title"),
                                            r.getString("cuisine"),
                                            r.getString("district"),
                                            r.getString("address"),
                                            r.getInt("price"),
                                            r.getDouble("rating"),
                                            new Hours(
                                                    r.getObject("opens", LocalTime.class),
                                                    r.getObject("closes", LocalTime.class)),
                                            r.getString("special"),
                                            r.getString("description"),
                                            r.getInt("photo"));
                            Place place =
                                    Place.create(
                                            r.getLong("id"),
                                            Place.Kind.valueOf(r.getString("kind")),
                                            info);
                            entries.add(new Entry(place, r.getBoolean("saved")));
                        }
                    }
                    return List.copyOf(entries);
                });
    }

    private static void bind(PreparedStatement s, Place p) throws SQLException {
        Place.Info v = p.info();
        s.setString(1, p.kind().name());
        s.setString(2, v.name());
        s.setString(3, v.cuisine());
        s.setString(4, v.district());
        s.setString(5, v.address());
        s.setInt(6, v.price());
        s.setDouble(7, v.rating());
        s.setObject(8, v.hours().from());
        s.setObject(9, v.hours().until());
        s.setString(10, v.special());
        s.setString(11, v.description());
        s.setInt(12, v.photo());
    }

    private static long insert(Connection c, Place p) throws SQLException {
        String sql = "INSERT INTO places (" + FIELDS + ") VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(s, p);
            s.executeUpdate();
            try (ResultSet keys = s.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Нет идентификатора");
                return keys.getLong(1);
            }
        }
    }

    @Override
    public long insert(Place place) {
        return execute(c -> insert(c, place));
    }

    @Override
    public void update(Place place) {
        execute(
                c -> {
                    try (PreparedStatement s =
                            c.prepareStatement(
                                    "UPDATE places SET ("
                                            + FIELDS
                                            + ")=(?,?,?,?,?,?,?,?,?,?,?,?) WHERE id=?")) {
                        bind(s, place);
                        s.setLong(13, place.id());
                        checkChanged(s.executeUpdate());
                    }
                    return null;
                });
    }

    @Override
    public void delete(long id) {
        modify("DELETE FROM places WHERE id=?", id, true);
    }

    @Override
    public void setSaved(long id, boolean saved) {
        modify(
                saved
                        ? "MERGE INTO favorites(place_id) KEY(place_id) VALUES (?)"
                        : "DELETE FROM favorites WHERE place_id=?",
                id,
                false);
    }

    private void modify(String sql, long id, boolean required) {
        execute(
                c -> {
                    try (PreparedStatement s = c.prepareStatement(sql)) {
                        s.setLong(1, id);
                        int rows = s.executeUpdate();
                        if (required) checkChanged(rows);
                    }
                    return null;
                });
    }

    private static void checkChanged(int count) {
        if (count == 0)
            throw new StorageException("Заведение уже удалено. Обновите каталог.", null);
    }

    @Override
    public void close() {
        try {
            anchor.close();
        } catch (SQLException e) {
            throw new StorageException("Ошибка закрытия каталога.", e);
        }
    }
}
