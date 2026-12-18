package kz.damdi.domain;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/** Ежедневный график. Интервал включает открытие, но исключает момент закрытия. */
public record Hours(LocalTime from, LocalTime until) {
    public Hours {
        Objects.requireNonNull(from);
        Objects.requireNonNull(until);
        if (from.getSecond() != 0
                || until.getSecond() != 0
                || from.getNano() != 0
                || until.getNano() != 0)
            throw new IllegalArgumentException("Время задаётся с точностью до минуты.");
    }

    public static Hours parse(String from, String until) {
        try {
            if (!from.strip().matches("[0-9]{2}:[0-9]{2}")
                    || !until.strip().matches("[0-9]{2}:[0-9]{2}"))
                throw new IllegalArgumentException("Укажите часы и минуты в формате 09:30.");
            return new Hours(LocalTime.parse(from.strip()), LocalTime.parse(until.strip()));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Укажите часы и минуты в формате 09:30.", e);
        }
    }

    public boolean alwaysOpen() {
        return from.equals(until);
    }

    public boolean isOpen(LocalTime time) {
        if (alwaysOpen()) return true;
        boolean afterStart = !time.isBefore(from);
        boolean beforeEnd = time.isBefore(until);
        return from.isBefore(until) ? afterStart && beforeEnd : afterStart || beforeEnd;
    }

    @Override
    public String toString() {
        return alwaysOpen() ? "Круглосуточно" : from + " – " + until;
    }
}
