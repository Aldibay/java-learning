package kz.damdi.swing;

import kz.damdi.application.Catalog;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.Callable;

import javax.swing.*;

public final class DesktopApp {
    private DesktopApp() {}

    public static void launch(Catalog catalog, Callable<URI> startSite) throws IOException {
        Photos.load();
        SwingUtilities.invokeLater(
                () -> {
                    Ui.install();
                    var frame = new JFrame("Dämdi  •  Рестораны и кафе Алматы");
                    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                    var logo = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = logo.createGraphics();
                    Glyph.BRAND.draw(g, 0, 0, 64, Ui.RED);
                    g.dispose();
                    frame.setIconImage(logo);
                    frame.setContentPane(
                            new CatalogPanel(
                                    catalog,
                                    () ->
                                            Ui.task(
                                                    startSite,
                                                    uri -> siteDialog(frame, uri),
                                                    e -> Ui.error(frame, e))));
                    Rectangle bounds =
                            GraphicsEnvironment.getLocalGraphicsEnvironment()
                                    .getMaximumWindowBounds();
                    frame.setMinimumSize(
                            new Dimension(
                                    Math.min(930, bounds.width), Math.min(600, bounds.height)));
                    frame.setSize(Math.min(1240, bounds.width), Math.min(885, bounds.height));
                    frame.setLocationRelativeTo(null);
                    frame.setVisible(true);
                });
    }

    private static void siteDialog(JFrame frame, URI address) {
        var d = Dialogs.dialog(frame, "Локальный сайт");
        var content = Ui.panel(new BorderLayout(0, 14));
        content.setBorder(Ui.pad(22, 22, 22, 22));
        content.add(
                Ui.label(
                        "Сайт доступен на этом компьютере, пока открыто приложение.",
                        13,
                        false,
                        Ui.MUTED),
                BorderLayout.NORTH);
        var url = new JTextField(address.toString());
        url.setEditable(false);
        content.add(url);
        var copy =
                Ui.button(
                        "Скопировать",
                        () -> {
                            Toolkit.getDefaultToolkit()
                                    .getSystemClipboard()
                                    .setContents(new StringSelection(url.getText()), null);
                            d.dispose();
                        });
        var open =
                Ui.primary(
                        "Открыть в браузере",
                        () ->
                                Ui.task(
                                        () -> {
                                            Desktop.getDesktop().browse(address);
                                            return true;
                                        },
                                        ok -> d.dispose(),
                                        e ->
                                                JOptionPane.showMessageDialog(
                                                        d, "Скопируйте адрес в браузер вручную.")));
        open.setEnabled(
                Desktop.isDesktopSupported()
                        && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE));
        content.add(Ui.line(4, copy, open), BorderLayout.SOUTH);
        d.add(content);
        Dialogs.show(d, frame, 540);
    }
}
