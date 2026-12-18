package kz.damdi.swing;

import kz.damdi.domain.Place;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.imageio.ImageIO;

final class Photos {
    private static final BufferedImage[] IMAGES = new BufferedImage[Place.PHOTO_COUNT];

    static void load() throws IOException {
        ImageIO.setUseCache(false);
        for (int i = 0; i < IMAGES.length; i++) {
            IMAGES[i] = ImageIO.read(Photos.class.getResource("/photos/" + (i + 1) + ".jpg"));
        }
    }

    static void draw(Graphics2D g, int photo, int w, int h) {
        BufferedImage img = IMAGES[photo - 1];
        if (img == null) return;
        double scale = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        int tw = (int) Math.ceil(img.getWidth() * scale),
                th = (int) Math.ceil(img.getHeight() * scale);
        Graphics2D part = (Graphics2D) g.create(0, 0, w, h);
        part.drawImage(img, (w - tw) / 2, (h - th) / 2, tw, th, null);
        part.dispose();
    }
}
