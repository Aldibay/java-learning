package kz.damdi.swing;

import static org.junit.jupiter.api.Assertions.*;

import kz.damdi.application.*;
import kz.damdi.domain.Place;
import kz.damdi.storage.JdbcCatalog;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;

import javax.imageio.ImageIO;
import javax.swing.*;

class PanelTest {
    @TempDir Path temp;
    CatalogPanel view;
    JdbcCatalog db;

    @BeforeAll
    static void setup() throws Exception {
        Photos.load();
        SwingUtilities.invokeAndWait(Ui::install);
    }

    @BeforeEach
    void open() {
        db = new JdbcCatalog(temp.resolve("catalog"));
    }

    @AfterEach
    void close() {
        db.close();
    }

    private void mount(PlaceRepository source) throws Exception {
        SwingUtilities.invokeAndWait(
                () -> {
                    view = new CatalogPanel(new Catalog(source, db, Clock.systemUTC()), () -> {});
                    view.setSize(1220, 840);
                    layoutTree(view);
                });
    }

    private static void layoutTree(Container c) {
        c.doLayout();
        for (Component item : c.getComponents())
            if (item instanceof Container child) layoutTree(child);
    }

    private Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return c;
            if (c instanceof Container child) {
                Component result = find(child, name);
                if (result != null) return result;
            }
        }
        return null;
    }

    private void waitUntil(BooleanSupplier success) throws Exception {
        for (int i = 0; i < 150; i++) {
            var task = new FutureTask<>(success::getAsBoolean);
            SwingUtilities.invokeAndWait(task);
            if (task.get()) return;
            Thread.sleep(25);
        }
        fail("Состояние экрана не обновилось вовремя");
    }

    private void capture(int w, int h, String name) throws Exception {
        String folder = System.getProperty("damdi.shots");
        if (folder == null) return;
        SwingUtilities.invokeAndWait(
                () -> {
                    view.setSize(w, h);
                    layoutTree(view);
                    layoutTree(view);
                    var sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
                    var g = sheet.createGraphics();
                    view.printAll(g);
                    g.dispose();
                    try {
                        ImageIO.write(sheet, "png", new File(folder, name + ".png"));
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                });
    }

    @Test
    void interactions() throws Exception {
        mount(db);
        waitUntil(() -> find(view, "place-15") != null);
        capture(1220, 840, "catalog");
        capture(950, 650, "small");
        SwingUtilities.invokeAndWait(() -> ((JButton) find(view, "kind-2")).doClick());
        waitUntil(() -> find(view, "place-1") == null && find(view, "place-2") != null);
        SwingUtilities.invokeAndWait(() -> ((JButton) find(view, "action-2")).doClick());
        waitUntil(() -> ((JButton) find(view, "action-2")).getToolTipText().contains("Убрать"));
        SwingUtilities.invokeAndWait(() -> ((JButton) find(view, "SAVED")).doClick());
        waitUntil(() -> find(view, "place-5") == null && find(view, "place-2") != null);
        SwingUtilities.invokeAndWait(() -> ((JButton) find(view, "MANAGE")).doClick());
        waitUntil(() -> find(view, "place-1") != null && find(view, "create").isVisible());
        capture(950, 650, "manage");
    }

    @Test
    void blockedFirstReadDoesNotBlockTypingOrReplaceNewerResults() throws Exception {
        var blocked = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var finished = new CountDownLatch(1);
        var first = new java.util.concurrent.atomic.AtomicBoolean(true);
        var delayed =
                new PlaceRepository() {
                    @Override
                    public List<Entry> all() {
                        if (first.getAndSet(false)) {
                            blocked.countDown();
                            try {
                                release.await(5, TimeUnit.SECONDS);
                            } catch (InterruptedException e) {
                                throw new RuntimeException(e);
                            } finally {
                                finished.countDown();
                            }
                        }
                        return db.all();
                    }

                    public long insert(Place p) {
                        throw new UnsupportedOperationException();
                    }

                    public void update(Place p) {
                        throw new UnsupportedOperationException();
                    }

                    public void delete(long id) {
                        throw new UnsupportedOperationException();
                    }
                };
        mount(delayed);
        assertTrue(blocked.await(2, TimeUnit.SECONDS));
        try {
            SwingUtilities.invokeAndWait(() -> ((JTextField) find(view, "search")).setText("Nori"));
            waitUntil(() -> find(view, "place-4") != null && find(view, "place-1") == null);
            assertEquals(1, finished.getCount());
        } finally {
            release.countDown();
        }
        assertTrue(finished.await(2, TimeUnit.SECONDS));
        Thread.sleep(200);
        SwingUtilities.invokeAndWait(() -> assertNull(find(view, "place-1")));
    }
}
