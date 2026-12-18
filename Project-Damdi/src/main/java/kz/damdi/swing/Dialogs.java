package kz.damdi.swing;

import static kz.damdi.swing.Ui.*;

import kz.damdi.application.*;
import kz.damdi.application.PlaceRepository.Entry;
import kz.damdi.domain.*;
import kz.damdi.presentation.Display;

import java.awt.*;
import java.time.LocalTime;
import java.util.List;

import javax.swing.*;

final class Dialogs {
    static JDialog dialog(Component parent, String title) {
        var d =
                new JDialog(
                        SwingUtilities.getWindowAncestor(parent),
                        title,
                        Dialog.ModalityType.APPLICATION_MODAL);
        d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        d.getContentPane().setBackground(WHITE);
        d.getRootPane()
                .registerKeyboardAction(
                        e -> d.dispose(),
                        KeyStroke.getKeyStroke("ESCAPE"),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        return d;
    }

    static void show(JDialog d, Component parent, int width) {
        d.pack();
        int height =
                Math.min(
                        d.getHeight(),
                        GraphicsEnvironment.getLocalGraphicsEnvironment()
                                        .getMaximumWindowBounds()
                                        .height
                                - 40);
        d.setSize(width, height);
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    static JPanel field(String name, JComponent control) {
        var p = panel(new BorderLayout(0, 4));
        var l = label(name, 12, true, MUTED);
        l.setLabelFor(control);
        p.add(l, BorderLayout.NORTH);
        p.add(control);
        return p;
    }

    private static JComboBox<String> options(String all, List<String> items, String current) {
        var combo = new JComboBox<String>();
        combo.addItem(all);
        items.forEach(combo::addItem);
        combo.setSelectedItem(current.isEmpty() ? all : current);
        return combo;
    }

    static Search filters(Component owner, Catalog.Results r, Search active) {
        var d = dialog(owner, "Фильтры");
        JPanel body = panel(new GridLayout(0, 1, 0, 10));
        body.setBorder(pad(20, 24, 5, 24));
        var cuisine = options("Любая кухня", r.cuisines(), active.cuisine());
        var district = options("Все районы", r.districts(), active.district());
        var budget = new JTextField(active.budget() == 0 ? "" : String.valueOf(active.budget()));
        budget.putClientProperty("JTextField.placeholderText", "Без ограничения");
        var min = new JComboBox<>(new String[] {"Любой", "4.0", "4.5", "4.7", "4.8", "4.9"});
        if (active.minRating() > 0) min.setSelectedItem(Display.rating(active.minRating()));
        var open = new JCheckBox("Открыто сейчас", active.openOnly());
        body.add(field("Кухня", cuisine));
        body.add(field("Район", district));
        body.add(field("Средний чек до, ₸", budget));
        body.add(field("Рейтинг от", min));
        body.add(open);
        Search[] answer = {null};
        var apply =
                primary(
                        "Применить",
                        () -> {
                            try {
                                int cost =
                                        budget.getText().isBlank()
                                                ? 0
                                                : Integer.parseInt(budget.getText().strip());
                                if (cost < 0) throw new NumberFormatException();
                                answer[0] =
                                        new Search(
                                                "",
                                                null,
                                                cuisine.getSelectedIndex() == 0
                                                        ? ""
                                                        : (String) cuisine.getSelectedItem(),
                                                district.getSelectedIndex() == 0
                                                        ? ""
                                                        : (String) district.getSelectedItem(),
                                                cost,
                                                min.getSelectedIndex() == 0
                                                        ? 0
                                                        : Double.parseDouble(
                                                                (String) min.getSelectedItem()),
                                                open.isSelected(),
                                                false,
                                                Search.Order.RATING);
                                d.dispose();
                            } catch (NumberFormatException ex) {
                                JOptionPane.showMessageDialog(
                                        d, "Укажите целое неотрицательное число в тенге.");
                            }
                        });
        var actions = panel(new GridLayout(1, 2, 12, 0));
        actions.setBorder(pad(0, 24, 22, 24));
        actions.add(
                button(
                        "Сбросить",
                        () -> {
                            answer[0] = Search.ALL;
                            d.dispose();
                        }));
        actions.add(apply);
        d.add(body);
        d.add(actions, BorderLayout.SOUTH);
        d.getRootPane().setDefaultButton(apply);
        show(d, owner, 405);
        return answer[0];
    }

    static void details(
            Component owner, Entry e, LocalTime now, boolean manage, Runnable edit, Runnable save) {
        var p = e.place();
        var v = p.info();
        var d = dialog(owner, p.kind().toString());
        JComponent photo =
                new JComponent() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        smooth((Graphics2D) g);
                        Photos.draw((Graphics2D) g, v.photo(), getWidth(), getHeight());
                    }
                };
        photo.setPreferredSize(new Dimension(500, 220));
        var body = panel(new GridBagLayout());
        body.setBorder(pad(18, 26, 20, 26));
        var c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        body.add(wrapped(v.name(), 23, true, INK), c);
        var score =
                label(
                        Display.rating(v.rating())
                                + "     ·     "
                                + p.kind()
                                + "     ·     "
                                + Display.price(v.price())
                                + " в среднем",
                        14,
                        true,
                        INK);
        score.setIcon(Glyph.STAR.icon(16, new Color(0xf6a413)));
        body.add(score, c);
        body.add(wrapped(v.district() + " район, " + v.address(), 14, false, MUTED), c);
        var status =
                label(
                        Display.status(v.hours(), now) + "     ·     " + v.hours(),
                        14,
                        true,
                        v.hours().isOpen(now) ? GREEN : MUTED);
        if (v.hours().alwaysOpen()) status.setText("Круглосуточно");
        status.setIcon(Glyph.CLOCK.icon(16, status.getForeground()));
        body.add(status, c);
        body.add(wrapped(v.description(), 14, false, INK), c);
        body.add(wrapped(v.cuisine() + " кухня", 14, true, INK), c);
        body.add(wrapped(p.specialLabel() + " — " + v.special(), 14, false, MUTED), c);
        var content = panel(new BorderLayout());
        content.add(photo, BorderLayout.NORTH);
        content.add(body);
        var scroller =
                new JScrollPane(
                        content,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.getViewport().setBackground(WHITE);
        scroller.setBorder(null);
        scroller.getVerticalScrollBar().setUnitIncrement(18);
        d.add(scroller);
        var actions = panel(new GridLayout(1, 2, 12, 0));
        actions.setBorder(pad(6, 24, 18, 24));
        actions.add(button("Закрыть", d::dispose));
        actions.add(
                primary(
                        manage
                                ? "Редактировать"
                                : e.saved() ? "Убрать из избранного" : "В избранное",
                        () -> {
                            d.dispose();
                            if (manage) edit.run();
                            else save.run();
                        }));
        d.add(actions, BorderLayout.SOUTH);
        show(d, owner, 540);
    }

    private static JTextArea wrapped(String value, int size, boolean bold, Color color) {
        var t = new JTextArea(value);
        t.setBorder(null);
        t.setWrapStyleWord(true);
        t.setLineWrap(true);
        t.setFont(font(size, bold));
        t.setEditable(false);
        t.setFocusable(false);
        t.setForeground(color);
        t.setOpaque(false);
        t.setSize(454, Short.MAX_VALUE);
        t.setPreferredSize(t.getPreferredSize());
        return t;
    }
}
