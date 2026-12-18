package kz.damdi.web;

import kz.damdi.application.*;
import kz.damdi.domain.*;
import kz.damdi.presentation.Display;

import java.time.LocalTime;
import java.util.List;

final class Page {
    private static String esc(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String option(String value, String name, boolean on) {
        return "<option value=\""
                + esc(value)
                + "\""
                + (on ? " selected" : "")
                + ">"
                + esc(name)
                + "</option>";
    }

    private static String options(String title, List<String> items, String current) {
        var html = new StringBuilder(option("", title, current.isEmpty()));
        items.forEach(v -> html.append(option(v, v, v.equalsIgnoreCase(current))));
        return html.toString();
    }

    static String render(Search q, Catalog.Results r) {
        var orders = new StringBuilder();
        for (var order : Search.Order.values())
            orders.append(option(order.name(), order.toString(), q.order() == order));
        var ratings = new StringBuilder(option("", "Любой рейтинг", q.minRating() == 0));
        for (double n : new double[] {4, 4.5, 4.7, 4.8, 4.9})
            ratings.append(
                    option(Display.rating(n), "От " + Display.rating(n), q.minRating() == n));
        var html =
                new StringBuilder(
                        """
<!doctype html><html lang="ru"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Dämdi — рестораны и кафе Алматы</title>
<link rel="stylesheet" href="/style.css"><script src="/site.js" defer></script></head>
<body><header><div class="wrap bar">
<a href="/" class="brand"><svg width="38" height="38" viewBox="0 0 24 24" aria-hidden="true">
<rect width="24" height="24" rx="6" fill="#d84828"/>
<path d="M6 5v5q2 4 4 0V5M8 5v14M16 11v8" stroke="white" stroke-width="1.5" stroke-linecap="round" fill="none"/>
<ellipse cx="16" cy="8" rx="2.6" ry="4.5" fill="white"/></svg>Dämdi</a>
<span class="city">Алматы</span></div></header>
<main class="wrap">
<form id="search" action="/" method="get">
<div class="title"><h1>Рестораны и кафе</h1><span>%s</span>
<select name="sort" aria-label="Сортировка">%s</select></div>
<div class="search"><input type="search" name="q" maxlength="120" value="%s"
placeholder="Поиск мест и блюд" aria-label="Название, кухня, блюдо или адрес">
<button class="submit">Найти</button></div>
<div class="filters">
<select name="kind" aria-label="Тип заведения"><option value="">Все места</option>%s%s</select>
<select name="cuisine" aria-label="Кухня">%s</select>
<select name="district" aria-label="Район">%s</select>
<select name="rating" aria-label="Минимальный рейтинг">%s</select>
<input name="budget" type="number" min="0" max="1000000" value="%s" placeholder="Чек до, ₸" aria-label="Чек до, тенге">
<label><input type="checkbox" name="open" %s> Открыто сейчас</label><a href="/">Сбросить</a>
</div></form><section class="grid" aria-label="Заведения">
"""
                                .formatted(
                                        Display.count(r.places().size()),
                                        orders,
                                        esc(q.text()),
                                        option(
                                                "RESTAURANT",
                                                "Рестораны",
                                                q.kind() == Place.Kind.RESTAURANT),
                                        option("CAFE", "Кафе", q.kind() == Place.Kind.CAFE),
                                        options("Любая кухня", r.cuisines(), q.cuisine()),
                                        options("Все районы", r.districts(), q.district()),
                                        ratings,
                                        q.budget() == 0 ? "" : Integer.toString(q.budget()),
                                        q.openOnly() ? "checked" : ""));
        for (var e : r.places()) html.append(card(e.place(), r.now()));
        if (r.places().isEmpty())
            html.append(
                    "<p class=\"empty\">Ничего не найдено. <a href=\"/\">Показать все"
                        + " места</a></p>");
        return html.append(
                        "</section></main><footer class=\"wrap\">Dämdi · Учебный каталог"
                            + " Алматы</footer></body></html>")
                .toString();
    }

    private static String card(Place p, LocalTime now) {
        var v = p.info();
        return """
<article><button class="card" data-target="p%d" aria-haspopup="dialog">
<span class="cover"><img src="/photos/%d.jpg" alt="" loading="lazy"><span>%s</span></span>
<span class="copy"><span class="row"><strong>%s</strong><b>★ <em>%s</em></b></span>
<span>%s &nbsp;·&nbsp; %s</span>
<span class="row bottom"><span>%s</span><small class="%s">%s</small></span></span></button>
<dialog id="p%d" aria-labelledby="name%d">
<button class="close" aria-label="Закрыть">×</button><img src="/photos/%d.jpg" alt="" loading="lazy">
<div><h2 id="name%d">%s</h2><p>%s кухня · Средний чек %s · ★ %s</p>
<p>%s район, %s</p><p>%s</p><p>%s</p><strong>%s</strong><p>%s</p></div></dialog></article>
"""
                .formatted(
                        p.id(),
                        v.photo(),
                        p.kind(),
                        esc(v.name()),
                        Display.rating(v.rating()),
                        esc(v.cuisine()),
                        Display.price(v.price()),
                        esc(v.address()),
                        v.hours().isOpen(now) ? "open" : "",
                        v.hours().isOpen(now) ? "Открыто" : "Закрыто",
                        p.id(),
                        p.id(),
                        v.photo(),
                        p.id(),
                        esc(v.name()),
                        esc(v.cuisine()),
                        Display.price(v.price()),
                        Display.rating(v.rating()),
                        esc(v.district()),
                        esc(v.address()),
                        v.hours().alwaysOpen()
                                ? v.hours()
                                : Display.status(v.hours(), now) + " · " + v.hours(),
                        esc(v.description()),
                        p.specialLabel(),
                        esc(v.special()));
    }
}
