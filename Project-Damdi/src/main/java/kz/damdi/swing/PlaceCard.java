package kz.damdi.swing;

import static kz.damdi.swing.Ui.*;

import kz.damdi.application.PlaceRepository.Entry;
import kz.damdi.domain.*;
import kz.damdi.presentation.Display;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;

import javax.swing.*;

final class PlaceCard extends JPanel {
    static final int HEIGHT = 310;

    PlaceCard(Entry entry, LocalTime now, boolean manage, Runnable show, Runnable save) {
        setOpaque(false);
        setLayout(null);
        var place = entry.place();
        var v = place.info();
        var shortcut =
                new JButton() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        smooth(g);
                        boolean hover = isFocusOwner() || getModel().isRollover();
                        g.setColor(WHITE);
                        g.fillOval(0, 0, 36, 36);
                        Glyph icon =
                                manage ? Glyph.EDIT : entry.saved() ? Glyph.SAVED : Glyph.HEART;
                        icon.draw(g, 8, 8, 20, hover || entry.saved() && !manage ? RED : INK);
                        g.dispose();
                    }
                };
        shortcut.setToolTipText(
                manage ? "Изменить" : entry.saved() ? "Убрать из избранного" : "В избранное");
        shortcut.getAccessibleContext()
                .setAccessibleName(shortcut.getToolTipText() + " · " + v.name());
        shortcut.setName("action-" + place.id());
        shortcut.addActionListener(e -> save.run());
        add(shortcut);

        var card =
                new JButton() {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        Graphics2D g = (Graphics2D) graphics.create();
                        smooth(g);
                        int w = getWidth(), h = getHeight(), cover = h - 105;
                        var mask = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, 32, 32);
                        g.setColor(WHITE);
                        g.fill(mask);
                        Shape clip = g.getClip();
                        g.clip(mask);
                        Photos.draw(g, v.photo(), w, cover);
                        g.setClip(clip);
                        g.setColor(getModel().isRollover() || isFocusOwner() ? RED : EDGE);
                        if (isFocusOwner()) g.setStroke(new BasicStroke(2f));
                        g.draw(mask);

                        g.setFont(font(12, true));
                        String kind = place.kind().toString();
                        g.setColor(new Color(255, 255, 255, 240));
                        g.fillRoundRect(
                                16,
                                cover - 39,
                                g.getFontMetrics().stringWidth(kind) + 22,
                                25,
                                24,
                                24);
                        g.setColor(INK);
                        g.drawString(kind, 27, cover - 22);
                        g.setFont(font(19, true));
                        g.drawString(fit(g, v.name(), w - 100), 17, cover + 30);
                        Glyph.STAR.draw(g, w - 64, cover + 15, 16, new Color(0xf6a413));
                        g.setFont(font(15, true));
                        g.drawString(Display.rating(v.rating()), w - 43, cover + 29);

                        g.setFont(font(14, false));
                        g.setColor(MUTED);
                        String cost = "   •   " + Display.price(v.price());
                        g.drawString(
                                fit(g, v.cuisine(), w - 35 - g.getFontMetrics().stringWidth(cost))
                                        + cost,
                                18,
                                cover + 54);
                        Glyph.PIN.draw(g, 16, cover + 72, 16, MUTED);
                        g.setFont(font(13, false));
                        g.drawString(fit(g, v.address(), w - 148), 37, cover + 85);
                        g.setColor(v.hours().isOpen(now) ? GREEN : MUTED);
                        g.setFont(font(12, true));
                        String state = v.hours().isOpen(now) ? "Открыто" : "Закрыто";
                        int x = w - 18 - g.getFontMetrics().stringWidth(state);
                        g.fillOval(x - 12, cover + 78, 6, 6);
                        g.drawString(state, x, cover + 85);
                        g.dispose();
                    }
                };
        card.getAccessibleContext()
                .setAccessibleName(
                        v.name()
                                + ", "
                                + place.kind()
                                + ", рейтинг "
                                + v.rating()
                                + ", "
                                + v.address());
        card.setName("place-" + place.id());
        card.addActionListener(e -> show.run());
        add(card);
        for (JButton b : new JButton[] {card, shortcut}) {
            b.setCursor(HAND);
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setRolloverEnabled(true);
        }
    }

    @Override
    public void doLayout() {
        getComponent(0).setBounds(getWidth() - 53, 16, 36, 36);
        getComponent(1).setBounds(0, 0, getWidth(), getHeight());
    }
}
