package kz.damdi;

import kz.damdi.application.Catalog;
import kz.damdi.storage.JdbcCatalog;
import kz.damdi.swing.DesktopApp;
import kz.damdi.web.LocalSite;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.time.Clock;

import javax.swing.*;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        boolean web = args.length > 0 && "--web".equals(args[0]);
        try {
            if (!web && GraphicsEnvironment.isHeadless()) {
                System.err.println(
                        "Нужна графическая среда. Для запуска сайта используйте java -jar Damdi.jar"
                            + " --web");
                return;
            }
            Path directory =
                    Path.of(
                            System.getProperty(
                                    "damdi.home", System.getProperty("user.home") + "/.damdi"));
            JdbcCatalog database = new JdbcCatalog(directory.resolve("catalog"));
            Catalog catalog = new Catalog(database, database, Clock.systemUTC());
            LocalSite site = new LocalSite(catalog);
            Runtime.getRuntime()
                    .addShutdownHook(
                            new Thread(
                                    () -> {
                                        try {
                                            site.close();
                                        } finally {
                                            database.close();
                                        }
                                    },
                                    "damdi-shutdown"));
            if (web) {
                int port = args.length > 1 ? Integer.parseInt(args[1]) : 3000;
                System.out.println("Dämdi: " + site.start(port));
            } else {
                DesktopApp.launch(catalog, () -> site.start(0));
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (!web && !GraphicsEnvironment.isHeadless())
                JOptionPane.showMessageDialog(
                        null, e.getMessage(), "Ошибка запуска", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
