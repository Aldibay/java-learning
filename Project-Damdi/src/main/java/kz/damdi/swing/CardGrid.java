package kz.damdi.swing;

import java.awt.*;

import javax.swing.*;

final class CardGrid extends JPanel implements Scrollable {
    private static final int GAP = 21;
    boolean empty;

    CardGrid() {
        setLayout(null);
        setBackground(Ui.BG);
    }

    private int columns() {
        int w = getParent() instanceof JViewport v ? v.getWidth() : getWidth();
        return Math.min(4, Math.max(2, (w + GAP) / (310 + GAP)));
    }

    @Override
    public void doLayout() {
        if (empty && getComponentCount() > 0) {
            getComponent(0).setBounds(0, 25, getWidth(), 200);
            return;
        }
        int cols = columns(), stride = (getWidth() + GAP) / cols;
        for (int i = 0; i < getComponentCount(); i++) {
            getComponent(i)
                    .setBounds(
                            (i % cols) * stride,
                            (i / cols) * (PlaceCard.HEIGHT + GAP),
                            stride - GAP,
                            PlaceCard.HEIGHT);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        int rows = (getComponentCount() + columns() - 1) / columns();
        return new Dimension(700, rows * (PlaceCard.HEIGHT + GAP));
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int axis, int direction) {
        return r.height - 50;
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int axis, int direction) {
        return 24;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
