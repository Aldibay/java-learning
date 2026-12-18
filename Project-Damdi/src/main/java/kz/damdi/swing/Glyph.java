package kz.damdi.swing;

import java.awt.*;
import java.awt.geom.*;

import javax.swing.Icon;

enum Glyph {
    BRAND,
    GRID,
    PIN,
    HEART,
    SAVED,
    FILTER,
    SEARCH,
    GLOBE,
    EDIT,
    STAR,
    CLOCK,
    PLUS;

    Icon icon(int size, Color color) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                draw((Graphics2D) g, x, y, size, color);
            }
        };
    }

    void draw(Graphics2D source, int x, int y, int size, Color color) {
        Graphics2D g = (Graphics2D) source.create();
        Ui.smooth(g);
        g.translate(x, y);
        g.scale(size / 24.0, size / 24.0);
        g.setColor(color);
        g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D p = new Path2D.Double();
        switch (this) {
            case BRAND -> {
                g.fillRoundRect(0, 0, 24, 24, 8, 8);
                g.setColor(Color.WHITE);
                g.setStroke(new BasicStroke(1.45f, 1, 1));
                for (int i = 6; i <= 10; i += 2) g.drawLine(i, 5, i, 9);
                g.drawArc(6, 7, 4, 5, 180, 180);
                g.drawLine(8, 12, 8, 19);
                g.fillOval(13, 4, 5, 9);
                g.draw(new Line2D.Double(15.5, 11, 15.5, 19));
            }
            case GRID -> {
                for (int i : new int[] {3, 14})
                    for (int j : new int[] {3, 14}) g.drawRoundRect(i, j, 7, 7, 2, 2);
            }
            case HEART, SAVED -> {
                p.moveTo(12, 21);
                p.curveTo(-6, 10, 5, -2, 12, 6.5);
                p.curveTo(19, -2, 30, 10, 12, 21);
                p.closePath();
                if (this == SAVED) g.fill(p);
                g.draw(p);
            }
            case PIN -> {
                p.moveTo(12, 22);
                p.curveTo(12, 22, 4, 14, 4, 10);
                p.curveTo(4, -1, 20, -1, 20, 10);
                p.curveTo(20, 14, 12, 22, 12, 22);
                g.draw(p);
                g.drawOval(9, 7, 6, 6);
            }
            case FILTER -> {
                g.drawLine(3, 7, 8, 7);
                g.drawLine(14, 7, 21, 7);
                g.drawOval(8, 4, 6, 6);
                g.drawLine(3, 17, 12, 17);
                g.drawLine(18, 17, 21, 17);
                g.drawOval(12, 14, 6, 6);
            }
            case SEARCH -> {
                g.drawOval(3, 3, 14, 14);
                g.drawLine(15, 15, 21, 21);
            }
            case GLOBE -> {
                g.drawOval(2, 2, 20, 20);
                g.drawOval(8, 2, 8, 20);
                g.drawLine(2, 12, 22, 12);
            }
            case EDIT -> {
                p.moveTo(3, 21);
                p.lineTo(4, 16);
                p.lineTo(17, 3);
                p.lineTo(21, 7);
                p.lineTo(8, 20);
                p.closePath();
                g.draw(p);
                g.drawLine(14, 6, 18, 10);
            }
            case STAR -> {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5, r = (i % 2 == 0 ? 11 : 5.8);
                    double dx = 12 + r * Math.sin(a), dy = 12 - r * Math.cos(a);
                    if (i == 0) p.moveTo(dx, dy);
                    else p.lineTo(dx, dy);
                }
                p.closePath();
                g.fill(p);
                g.draw(p);
            }
            case CLOCK -> {
                g.drawOval(2, 2, 20, 20);
                g.drawLine(12, 7, 12, 12);
                g.drawLine(12, 12, 16, 14);
            }
            case PLUS -> {
                g.drawLine(4, 12, 20, 12);
                g.drawLine(12, 4, 12, 20);
            }
        }
        g.dispose();
    }
}
