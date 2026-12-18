package kz.damdi.domain;

import java.util.Objects;

/** Заведение и принадлежащие ему сведения. Нулевой id означает новую карточку. */
public abstract sealed class Place permits Restaurant, Cafe {
    public enum Kind {
        RESTAURANT("Ресторан"),
        CAFE("Кафе");
        private final String title;

        Kind(String title) {
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    public static final int PHOTO_COUNT = 15;

    public record Info(
            String name,
            String cuisine,
            String district,
            String address,
            int price,
            double rating,
            Hours hours,
            String special,
            String description,
            int photo) {
        public Info {
            name = text(name, "Название", 60);
            cuisine = text(cuisine, "Кухня", 40);
            district = text(district, "Район", 40);
            address = text(address, "Адрес", 100);
            special = text(special, "Фирменная позиция", 80);
            description = text(description, "Описание", 400);
            Objects.requireNonNull(hours);
            if (price < 1 || price > 1_000_000)
                throw new IllegalArgumentException("Средний чек должен быть от 1 до 1 000 000 ₸.");
            if (!Double.isFinite(rating)
                    || rating < 0
                    || rating > 5
                    || Math.rint(rating * 10) != rating * 10)
                throw new IllegalArgumentException(
                        "Рейтинг от 0 до 5, не больше одного знака после запятой.");
            if (photo < 1 || photo > PHOTO_COUNT)
                throw new IllegalArgumentException("Выберите снимок из каталога.");
        }

        private static String text(String value, String label, int max) {
            String clean = value == null ? "" : value.strip().replaceAll("\\s+", " ");
            if (clean.isBlank() || clean.length() > max)
                throw new IllegalArgumentException(
                        "Поле «" + label + "» должно содержать от 1 до " + max + " символов.");
            return clean;
        }
    }

    private final long id;
    private final Info info;

    protected Place(long id, Info info) {
        if (id < 0) throw new IllegalArgumentException("Некорректный номер заведения.");
        this.id = id;
        this.info = Objects.requireNonNull(info);
    }

    public static Place create(long id, Kind kind, Info info) {
        return switch (kind) {
            case RESTAURANT -> new Restaurant(id, info);
            case CAFE -> new Cafe(id, info);
        };
    }

    public final long id() {
        return id;
    }

    public final Info info() {
        return info;
    }

    public abstract Kind kind();

    public abstract String specialLabel();

    public final String searchText() {
        return String.join(
                " ",
                info.name(),
                kind().toString(),
                info.cuisine(),
                info.district(),
                info.address(),
                info.special(),
                info.description());
    }
}
