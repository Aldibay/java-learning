package kz.damdi.swing;

import static kz.damdi.swing.Dialogs.field;
import static kz.damdi.swing.Ui.*;

import kz.damdi.application.Catalog;
import kz.damdi.domain.*;
import kz.damdi.presentation.Display;

import java.awt.*;
import java.util.concurrent.Callable;

import javax.swing.*;

final class Editor {
    private final Component parent;
    private final Catalog catalog;
    private final Place original;
    private final java.util.function.LongConsumer changed;
    private final JDialog dialog;
    private final JComboBox<Place.Kind> kind = new JComboBox<>(Place.Kind.values());
    private final JTextField title = new JTextField(),
            cuisine = new JTextField(),
            district = new JTextField(),
            address = new JTextField(),
            price = new JTextField(),
            rating = new JTextField("0"),
            opens = new JTextField("09:00"),
            closes = new JTextField("22:00"),
            special = new JTextField();
    private final JTextArea description = new JTextArea(3, 25);
    private final JButton submit = primary("Сохранить", this::save),
            delete = button("Удалить", this::remove);
    private final JLabel note = label(" ", 12, false, RED);
    private int photo = 1;
    private boolean writing;

    Editor(
            Component parent,
            Catalog catalog,
            Place original,
            java.util.function.LongConsumer changed) {
        this.parent = parent;
        this.catalog = catalog;
        this.original = original;
        this.changed = changed;
        dialog =
                Dialogs.dialog(parent, original == null ? "Новое заведение" : "Изменить заведение");
        if (original != null) {
            var v = original.info();
            kind.setSelectedItem(original.kind());
            title.setText(v.name());
            address.setText(v.address());
            district.setText(v.district());
            cuisine.setText(v.cuisine());
            price.setText("" + v.price());
            rating.setText(Display.rating(v.rating()));
            opens.setText(v.hours().from().toString());
            closes.setText(v.hours().until().toString());
            special.setText(v.special());
            description.setText(v.description());
            photo = v.photo();
        }
    }

    private JPanel pair(JComponent left, JComponent right) {
        var p = panel(new GridLayout(1, 2, 14, 0));
        p.add(left);
        p.add(right);
        return p;
    }

    void showForm() {
        var form = panel(new GridBagLayout());
        form.setBorder(pad(15, 24, 6, 24));
        var c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(4, 0, 4, 0);
        title.setName("name");
        form.add(pair(field("Название", title), field("Тип", kind)), c);
        form.add(pair(field("Район Алматы", district), field("Улица и дом", address)), c);
        var signature = field("", special);
        Runnable update =
                () ->
                        ((JLabel) signature.getComponent(0))
                                .setText(
                                        kind.getSelectedItem() == Place.Kind.CAFE
                                                ? "Фирменный напиток"
                                                : "Фирменное блюдо");
        kind.addActionListener(e -> update.run());
        update.run();
        form.add(pair(field("Кухня", cuisine), signature), c);
        form.add(pair(field("Средний чек, ₸", price), field("Рейтинг от 0 до 5", rating)), c);
        form.add(pair(field("Открытие", opens), field("Закрытие", closes)), c);
        form.add(
                label("Для круглосуточной работы укажите 00:00 в обоих полях.", 12, false, MUTED),
                c);
        description.setWrapStyleWord(true);
        description.setLineWrap(true);
        form.add(field("Описание", new JScrollPane(description)), c);
        form.add(field("Обложка", chooser()), c);
        var scroll =
                new JScrollPane(
                        form,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        dialog.add(scroll);
        var bottom = panel(new BorderLayout(0, 6));
        bottom.setBorder(pad(0, 24, 18, 24));
        bottom.add(note, BorderLayout.NORTH);
        if (original != null) {
            delete.setForeground(RED);
            bottom.add(delete, BorderLayout.WEST);
        }
        var cancel =
                button(
                        "Отмена",
                        () -> {
                            if (!writing) dialog.dispose();
                        });
        bottom.add(line(6, cancel, submit), BorderLayout.EAST);
        dialog.add(bottom, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(submit);
        dialog.getRootPane()
                .registerKeyboardAction(
                        e -> cancel.doClick(),
                        KeyStroke.getKeyStroke("ESCAPE"),
                        JComponent.WHEN_IN_FOCUSED_WINDOW);
        Dialogs.show(dialog, parent, 640);
    }

    private JPanel chooser() {
        var strip = panel(new GridLayout(2, 8, 5, 5));
        for (int i = 1; i <= Place.PHOTO_COUNT; i++) {
            int index = i;
            var b =
                    new JButton() {
                        @Override
                        protected void paintComponent(Graphics g) {
                            Graphics2D gg = (Graphics2D) g.create();
                            smooth(gg);
                            Photos.draw(gg, index, getWidth(), getHeight());
                            if (photo == index || isFocusOwner()) {
                                gg.setColor(photo == index ? RED : WHITE);
                                gg.setStroke(new BasicStroke(4));
                                gg.drawRect(2, 2, getWidth() - 4, getHeight() - 4);
                            }
                            gg.dispose();
                        }
                    };
            b.setCursor(HAND);
            b.setToolTipText("Фото " + i);
            b.setPreferredSize(new Dimension(60, 42));
            b.addActionListener(
                    e -> {
                        photo = index;
                        strip.repaint();
                    });
            strip.add(b);
        }
        return strip;
    }

    private void save() {
        try {
            Place.Info info =
                    new Place.Info(
                            title.getText(),
                            cuisine.getText(),
                            district.getText(),
                            address.getText(),
                            Integer.parseInt(price.getText().strip().replace(" ", "")),
                            Double.parseDouble(rating.getText().strip().replace(',', '.')),
                            Hours.parse(opens.getText(), closes.getText()),
                            special.getText(),
                            description.getText(),
                            photo);
            Place p =
                    Place.create(
                            original == null ? 0 : original.id(),
                            (Place.Kind) kind.getSelectedItem(),
                            info);
            write(() -> catalog.save(p));
        } catch (NumberFormatException e) {
            note.setText("Укажите чек целым числом и рейтинг от 0 до 5.");
        } catch (IllegalArgumentException e) {
            note.setText(e.getMessage());
        }
    }

    private void remove() {
        int choice =
                JOptionPane.showOptionDialog(
                        dialog,
                        "Удалить «" + original.info().name() + "» из каталога и избранного?",
                        "Подтверждение",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE,
                        null,
                        new String[] {"Удалить", "Отмена"},
                        "Отмена");
        if (choice == 0)
            write(
                    () -> {
                        catalog.remove(original.id());
                        return original.id();
                    });
    }

    private void write(Callable<Long> action) {
        if (writing) return;
        busy(true);
        task(
                action,
                id -> {
                    dialog.dispose();
                    changed.accept(id);
                },
                error -> {
                    busy(false);
                    note.setText(error.getMessage());
                });
    }

    private void busy(boolean value) {
        writing = value;
        dialog.setDefaultCloseOperation(
                value ? WindowConstants.DO_NOTHING_ON_CLOSE : WindowConstants.DISPOSE_ON_CLOSE);
        submit.setEnabled(!value);
        delete.setEnabled(!value);
        note.setText(value ? "Сохранение…" : " ");
    }
}
