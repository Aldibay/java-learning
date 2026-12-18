package kz.damdi.swing;

import static kz.damdi.swing.Ui.*;

import kz.damdi.application.*;
import kz.damdi.application.PlaceRepository.Entry;
import kz.damdi.domain.*;
import kz.damdi.presentation.Display;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

final class CatalogPanel extends JPanel {
    private enum Tab {
        BROWSE,
        SAVED,
        MANAGE
    }

    private final Catalog catalog;
    private final CardGrid grid = new CardGrid();
    private final JScrollPane scroll = new JScrollPane(grid);
    private final JLabel title = label("", 30, true, INK);
    private final JLabel count = label("", 14, false, MUTED);
    private final JTextField text = new JTextField();
    private final JButton more = button("Фильтры", this::filter);
    private final JButton reset = button("Сбросить", this::clearFilters);
    private final JButton add = primary("Добавить", () -> edit(null));
    private final JComboBox<Search.Order> order = new JComboBox<>(Search.Order.values());
    private final List<JButton> tabs = new ArrayList<>(), kinds = new ArrayList<>();
    private final Timer debounce = new Timer(190, e -> refresh(true));
    private final Timer timeRefresh = new Timer(60_000, e -> refresh(false));
    private Catalog.Results results;
    private Tab tab = Tab.BROWSE;
    private Place.Kind kind;
    private Search filters = Search.ALL;
    private int generation;
    private long revealId;

    CatalogPanel(Catalog catalog, Runnable site) {
        super(new BorderLayout());
        this.catalog = catalog;
        setBackground(BG);
        var top = panel(new BorderLayout());
        top.add(header(site), BorderLayout.NORTH);
        top.add(controls());
        add(top, BorderLayout.NORTH);
        scroll.setBorder(pad(0, PAD, 0, PAD - 9));
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBackground(BG);
        scroll.getViewport().setBackground(BG);
        add(scroll);
        debounce.setRepeats(false);
        refresh(true);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timeRefresh.start();
    }

    @Override
    public void removeNotify() {
        timeRefresh.stop();
        debounce.stop();
        super.removeNotify();
    }

    private JPanel header(Runnable site) {
        var bar = new JPanel(new BorderLayout(20, 0));
        bar.setBackground(WHITE);
        bar.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, EDGE), pad(17, PAD, 17, PAD)));
        var logo = label("Dämdi", 25, true, INK);
        logo.setIcon(Glyph.BRAND.icon(38, RED));
        logo.setIconTextGap(10);
        bar.add(logo, BorderLayout.WEST);
        String[] names = {"Каталог", "Избранное", "Управление"};
        var nav = panel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        for (Tab t : Tab.values()) {
            var b =
                    button(
                            names[t.ordinal()],
                            () -> {
                                tab = t;
                                clearFilters();
                            });
            b.setMargin(new Insets(8, 11, 8, 11));
            b.setName(t.name());
            tabs.add(b);
            nav.add(b);
        }
        bar.add(nav);
        var city = label("Алматы", 14, true, INK);
        city.setIcon(Glyph.PIN.icon(18, RED));
        var web = button("Сайт", site);
        web.setIcon(Glyph.GLOBE.icon(17, INK));
        web.setToolTipText("Запустить локальный сайт");
        bar.add(line(12, city, web), BorderLayout.EAST);
        return bar;
    }

    private JPanel controls() {
        var box = panel(new BorderLayout(0, 19));
        box.setBorder(pad(28, PAD, 22, PAD));
        var h = panel(new BorderLayout(10, 0));
        h.add(line(0, title, count), BorderLayout.WEST);
        add.setIcon(Glyph.PLUS.icon(16, WHITE));
        add.setName("create");
        order.setFont(font(13, false));
        order.setName("sort");
        order.addActionListener(e -> refresh(true));
        h.add(line(6, add, reset, order), BorderLayout.EAST);
        box.add(h, BorderLayout.NORTH);
        var row = panel(new BorderLayout(16, 0));
        text.putClientProperty("JTextField.placeholderText", "Название, кухня, блюдо или адрес");
        text.putClientProperty("JTextField.leadingIcon", Glyph.SEARCH.icon(20, MUTED));
        text.putClientProperty("JTextField.showClearButton", true);
        text.setName("search");
        text.setFont(font(15, false));
        text.setMargin(new Insets(10, 13, 10, 13));
        text.getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            private void changed() {
                                generation++;
                                debounce.restart();
                            }

                            public void insertUpdate(DocumentEvent e) {
                                changed();
                            }

                            public void removeUpdate(DocumentEvent e) {
                                changed();
                            }

                            public void changedUpdate(DocumentEvent e) {
                                changed();
                            }
                        });
        text.addActionListener(e -> refresh(true));
        row.add(text);
        var types = panel(new GridLayout(1, 3, 5, 0));
        int i = 0;
        for (String type : new String[] {"Все", "Рестораны", "Кафе"}) {
            Place.Kind choice = i == 0 ? null : Place.Kind.values()[i - 1];
            var b =
                    button(
                            type,
                            () -> {
                                kind = choice;
                                refresh(true);
                            });
            b.setName("kind-" + i++);
            b.setMargin(new Insets(10, 11, 10, 11));
            kinds.add(b);
            types.add(b);
        }
        var right = panel(new BorderLayout(16, 0));
        right.add(types);
        right.add(more, BorderLayout.EAST);
        row.add(right, BorderLayout.EAST);
        box.add(row);
        return box;
    }

    private void clearFilters() {
        text.setText("");
        filters = Search.ALL;
        kind = null;
        if (order.getSelectedItem() != Search.Order.RATING)
            order.setSelectedItem(Search.Order.RATING);
        else refresh(true);
    }

    private void syncButtons() {
        boolean manage = tab == Tab.MANAGE;
        title.setText(
                switch (tab) {
                    case BROWSE -> "Рестораны и кафе";
                    case SAVED -> "Избранное";
                    case MANAGE -> "Управление";
                });
        add.setVisible(manage);
        Glyph[] icons = {Glyph.GRID, Glyph.HEART, Glyph.EDIT};
        for (int i = 0; i < tabs.size(); i++) {
            boolean on = tab.ordinal() == i;
            var b = tabs.get(i);
            tint(b, on ? TINT : WHITE, on ? RED : MUTED);
            b.setIcon(icons[i].icon(17, b.getForeground()));
        }
        for (int i = 0; i < kinds.size(); i++) {
            boolean on = i == (kind == null ? 0 : kind.ordinal() + 1);
            tint(kinds.get(i), on ? INK : WHITE, on ? WHITE : INK);
        }
        boolean active = !filters.equals(Search.ALL);
        more.setText(active ? "Фильтры •" : "Фильтры");
        more.setIcon(Glyph.FILTER.icon(18, active ? RED : INK));
        more.setForeground(active ? RED : INK);
        more.setEnabled(results != null);
        reset.setVisible(active || kind != null || !text.getText().isBlank());
        tint(reset, BG, RED);
    }

    private void filter() {
        Search selected = Dialogs.filters(this, results, filters);
        if (selected != null) {
            filters = selected;
            refresh(true);
        }
    }

    private void refresh(boolean toTop) {
        debounce.stop();
        syncButtons();
        Search q =
                new Search(
                        text.getText(),
                        kind,
                        filters.cuisine(),
                        filters.district(),
                        filters.budget(),
                        filters.minRating(),
                        filters.openOnly(),
                        tab == Tab.SAVED,
                        (Search.Order) order.getSelectedItem());
        // Запрос, завершившийся после более нового, не должен перезаписать его результат.
        int token = ++generation;
        if (results == null) count.setText("    Загрузка…");
        task(
                () -> catalog.search(q),
                r -> {
                    if (token != generation) return;
                    results = r;
                    more.setEnabled(true);
                    count.setText("    " + Display.count(r.places().size()));
                    grid.removeAll();
                    grid.empty = r.places().isEmpty();
                    if (grid.empty) {
                        boolean noneSaved = tab == Tab.SAVED && r.savedCount() == 0;
                        String hint =
                                noneSaved
                                        ? "В избранном пока нет мест"
                                        : r.total() == 0 ? "Каталог пуст" : "Ничего не найдено";
                        var action =
                                button(
                                        noneSaved
                                                ? "Перейти в каталог"
                                                : r.total() == 0
                                                        ? "Добавить заведение"
                                                        : "Сбросить фильтры",
                                        () -> {
                                            if (noneSaved) tab = Tab.BROWSE;
                                            else if (r.total() == 0) {
                                                tab = Tab.MANAGE;
                                                edit(null);
                                            }
                                            clearFilters();
                                        });
                        placeholder(hint, action);
                    }
                    boolean manage = tab == Tab.MANAGE;
                    for (Entry entry : r.places()) {
                        PlaceCard card =
                                new PlaceCard(
                                        entry,
                                        r.now(),
                                        manage,
                                        () ->
                                                Dialogs.details(
                                                        this,
                                                        entry,
                                                        r.now(),
                                                        manage,
                                                        () -> edit(entry.place()),
                                                        () -> toggle(entry)),
                                        () -> {
                                            if (manage) edit(entry.place());
                                            else toggle(entry);
                                        });
                        grid.add(card);
                        if (entry.place().id() == revealId)
                            SwingUtilities.invokeLater(
                                    () -> {
                                        if (card.getParent() == grid)
                                            grid.scrollRectToVisible(card.getBounds());
                                    });
                    }
                    grid.revalidate();
                    grid.repaint();
                    revealId = 0;
                    if (toTop) scroll.getViewport().setViewPosition(new Point());
                },
                ex -> {
                    if (token != generation) return;
                    count.setText("    Ошибка загрузки");
                    grid.removeAll();
                    grid.empty = true;
                    placeholder(ex.getMessage(), button("Повторить", () -> refresh(true)));
                    grid.revalidate();
                    grid.repaint();
                });
    }

    private void placeholder(String hint, JButton action) {
        var p = panel(new BorderLayout(0, 18));
        var l = label(hint, 18, true, MUTED);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(l);
        var actions = panel(new FlowLayout(FlowLayout.CENTER));
        actions.add(action);
        p.add(actions, BorderLayout.SOUTH);
        grid.add(p);
    }

    private void toggle(Entry entry) {
        task(
                () -> {
                    catalog.favorite(entry.place().id(), !entry.saved());
                    return true;
                },
                ok -> refresh(false),
                ex -> error(this, ex));
    }

    private void edit(Place place) {
        new Editor(
                        this,
                        catalog,
                        place,
                        id -> {
                            revealId = id;
                            clearFilters();
                        })
                .showForm();
    }
}
