package kz.damdi.swing;

import static org.junit.jupiter.api.Assertions.*;

import kz.damdi.application.*;
import kz.damdi.storage.JdbcCatalog;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.time.Clock;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

import javax.imageio.ImageIO;
import javax.swing.*;

@EnabledIfSystemProperty(named = "damdi.windows", matches = "true")
class WindowTest {
    private JFrame frame;

    private <T> T onEdt(Callable<T> action) throws Exception {
        var task = new FutureTask<>(action);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    private void until(Supplier<Boolean> ok) throws Exception {
        for (int i = 0; i < 100; i++) {
            if (onEdt(ok::get)) return;
            Thread.sleep(40);
        }
        fail("Окно не перешло в ожидаемое состояние");
    }

    private Window active() {
        Window current = frame;
        for (Window w : Window.getWindows()) if (w instanceof JDialog && w.isShowing()) current = w;
        return current;
    }

    private JButton find(Container parent, String label) {
        for (Component c : parent.getComponents()) {
            if (!c.isShowing()) continue;
            if (c instanceof JButton b && (label.equals(b.getText()) || label.equals(b.getName())))
                return b;
            if (c instanceof Container nested) {
                JButton b = find(nested, label);
                if (b != null) return b;
            }
        }
        return null;
    }

    private void click(String label) throws Exception {
        until(() -> find(active(), label) != null && find(active(), label).isEnabled());
        JButton b = onEdt(() -> find(active(), label));
        SwingUtilities.invokeLater(b::doClick);
        Thread.sleep(220);
    }

    private void shot(String file) throws Exception {
        String folder = System.getProperty("damdi.shots");
        if (folder == null) return;
        onEdt(
                () -> {
                    var w = active();
                    var image =
                            new BufferedImage(
                                    w.getWidth(), w.getHeight(), BufferedImage.TYPE_INT_RGB);
                    var g = image.createGraphics();
                    w.printAll(g);
                    g.dispose();
                    ImageIO.write(image, "png", new File(folder, file + ".png"));
                    return null;
                });
    }

    private void fill(Container container, Queue<String> data) {
        for (Component item : container.getComponents()) {
            if (item instanceof JTextField f) f.setText(data.remove());
            else if (item instanceof JTextArea a) a.setText("Городское кафе");
            else if (item instanceof Container child) fill(child, data);
        }
    }

    @Test
    void dialogsAndCrud(@TempDir Path dir) throws Exception {
        Photos.load();
        try (var db = new JdbcCatalog(dir.resolve("demo"))) {
            var c = new Catalog(db, db, Clock.systemUTC());
            onEdt(
                    () -> {
                        Ui.install();
                        frame = new JFrame();
                        frame.setContentPane(new CatalogPanel(c, () -> {}));
                        frame.setSize(1150, 800);
                        frame.setVisible(true);
                        return null;
                    });
            click("place-1");
            until(() -> active() instanceof JDialog);
            shot("details");
            click("Закрыть");
            click("Фильтры");
            shot("filters");
            click("Применить");
            click("MANAGE");
            click("create");
            shot("editor");
            click("Сохранить");
            assertEquals(15, db.all().size());
            onEdt(
                    () -> {
                        fill(
                                active(),
                                new ArrayDeque<>(
                                        Arrays.asList(
                                                "Оазис",
                                                "Медеуский",
                                                "Абая, 35",
                                                "Японская",
                                                "Темпура",
                                                "3000",
                                                "5",
                                                "08:00",
                                                "20:00")));
                        return null;
                    });
            click("Сохранить");
            until(() -> active() == frame && find(frame, "action-16") != null);
            assertEquals(16, db.all().size());
            click("action-16");
            shot("edit");
            click("Удалить");
            click("Отмена");
            assertEquals(16, db.all().size());
            click("Удалить");
            click("Удалить");
            until(() -> active() == frame && find(frame, "action-16") == null);
            assertEquals(15, db.all().size());
        } finally {
            onEdt(
                    () -> {
                        if (frame != null) frame.dispose();
                        return null;
                    });
        }
    }
}
