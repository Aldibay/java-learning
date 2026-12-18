package kz.damdi;

import static org.junit.jupiter.api.Assertions.*;

import kz.damdi.application.*;
import kz.damdi.domain.*;
import kz.damdi.storage.JdbcCatalog;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

class CatalogTest {
    @TempDir Path temp;
    private JdbcCatalog db;
    private Catalog catalog;
    private final Clock noon = Clock.fixed(Instant.parse("2026-05-19T07:00:00Z"), ZoneOffset.UTC);

    @BeforeEach
    void open() {
        db = new JdbcCatalog(temp.resolve("places"));
        catalog = new Catalog(db, db, noon);
    }

    @AfterEach
    void close() {
        db.close();
    }

    private Place sample(long id, String name, double rating) {
        return new Cafe(
                id,
                new Place.Info(
                        name,
                        "Японская",
                        "Медеуский",
                        "Абая, 4",
                        900,
                        rating,
                        Hours.parse("09:00", "18:00"),
                        "Матча",
                        "Сад",
                        2));
    }

    @Test
    void hoursIncludeOpeningAndExcludeClosingAcrossMidnight() {
        Hours h = Hours.parse("18:00", "02:00");
        assertTrue(h.isOpen(LocalTime.of(18, 0)));
        assertTrue(h.isOpen(LocalTime.of(1, 59)));
        assertFalse(h.isOpen(LocalTime.of(2, 0)));
        assertFalse(h.isOpen(LocalTime.NOON));
        assertTrue(Hours.parse("00:00", "00:00").isOpen(LocalTime.MIDNIGHT));
        assertThrows(IllegalArgumentException.class, () -> Hours.parse("26:00", "09:00"));
    }

    @Test
    void crudAndFavoriteSurviveReopenAndCascadeOnDelete() {
        long id = catalog.save(sample(0, "Tea 'n' Java", 4.9));
        catalog.favorite(id, true);
        catalog.favorite(id, true);
        catalog.save(sample(id, "Oolong", 4.8));
        db.close();
        open();
        var q = new Search("oolong", null, "", "", 0, 0, false, true, Search.Order.RATING);
        var r = catalog.search(q);
        assertEquals(1, r.places().size());
        assertInstanceOf(Cafe.class, r.places().get(0).place());
        assertEquals(4.8, r.places().get(0).place().info().rating());
        catalog.remove(id);
        assertEquals(0, catalog.search(q).savedCount());
        assertThrows(StorageException.class, () -> catalog.remove(id));
        assertThrows(StorageException.class, () -> catalog.save(sample(id, "Сад", 4.2)));
    }

    @Test
    void emptyCatalogStaysEmpty() {
        for (var entry : db.all()) catalog.remove(entry.place().id());
        db.close();
        open();
        assertTrue(db.all().isEmpty());
    }

    @Test
    void validationAndDuplicateFailureLeaveDataIntact() {
        assertThrows(IllegalArgumentException.class, () -> sample(0, " ", 4));
        for (double bad : new double[] {5.1, -1, Double.NaN, 4.572})
            assertThrows(IllegalArgumentException.class, () -> sample(0, "Бар", bad));
        catalog.save(sample(0, "Точка", 4.5));
        assertThrows(StorageException.class, () -> catalog.save(sample(0, "тОЧКА", 4.5)));
        assertEquals(16, db.all().size());
    }

    @Test
    void filtersComposeAndUseLocalTime() {
        var q =
                new Search(
                        "  ПИЦЦА   panFIlov  ",
                        Place.Kind.RESTAURANT,
                        "Итальянская",
                        "",
                        6800,
                        4.8,
                        true,
                        false,
                        Search.Order.CHEAP);
        assertTrue(catalog.search(q).places().isEmpty());
        q =
                new Search(
                        "  ПИЦЦА   панфилов  ",
                        Place.Kind.RESTAURANT,
                        "Итальянская",
                        "Алмалинский",
                        6800,
                        4.8,
                        true,
                        false,
                        Search.Order.CHEAP);
        var r = catalog.search(q);
        assertEquals(LocalTime.NOON, r.now());
        assertEquals(1, r.places().size());
        assertEquals("Forno Rosso", r.places().get(0).place().info().name());
        assertInstanceOf(Restaurant.class, r.places().get(0).place());
        assertEquals(15, r.total());
    }

    @Test
    void parallelSearchWithIndependentConnections() throws Exception {
        var pool = Executors.newFixedThreadPool(4);
        try {
            var q = new Search("", null, "", "", 0, 0, false, false, Search.Order.CHEAP);
            var jobs = new ArrayList<Future<Catalog.Results>>();
            for (int i = 0; i < 12; i++) jobs.add(pool.submit(() -> catalog.search(q)));
            for (var job : jobs) {
                var result = job.get(5, TimeUnit.SECONDS);
                assertEquals(15, result.places().size());
                assertEquals(2000, result.places().get(0).place().info().price());
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
