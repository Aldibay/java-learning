package kz.damdi.web;

import static org.junit.jupiter.api.Assertions.*;

import kz.damdi.application.*;
import kz.damdi.domain.*;
import kz.damdi.storage.JdbcCatalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;

class WebTest {
    @Test
    void invalidFiltersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LocalSite.parse("kind=UNKNOWN"));
        assertThrows(IllegalArgumentException.class, () -> LocalSite.parse("budget=-1"));
        assertThrows(IllegalArgumentException.class, () -> LocalSite.parse("rating=NaN"));
    }

    @Test
    void websiteSharesDataAndEscapesInput(@TempDir Path directory) {
        try (var db = new JdbcCatalog(directory.resolve("test"))) {
            var catalog = new Catalog(db, db, Clock.systemUTC());
            var q = LocalSite.parse("q=Blue+Cup&kind=CAFE&budget=1000");
            assertTrue(catalog.search(q).places().isEmpty());
            var info =
                    new Place.Info(
                            "Blue Cup <script>",
                            "Казахская",
                            "Алмалинский",
                            "Абая, 1",
                            1000,
                            4.0,
                            Hours.parse("07:00", "20:00"),
                            "Чай",
                            "Кофе & чай",
                            1);
            long id = catalog.save(new Cafe(0, info));
            String html = Page.render(q, catalog.search(q));
            assertTrue(html.contains("Blue Cup &lt;script&gt;"));
            assertTrue(html.contains("Кофе &amp; чай"));
            assertFalse(html.contains("Blue Cup <script>"));
            assertFalse(html.contains("Forno Rosso"));
            catalog.remove(id);
            assertTrue(Page.render(q, catalog.search(q)).contains("Ничего не найдено"));
        }
    }
}
