package kz.damdi.domain;

public final class Cafe extends Place {
    public Cafe(long id, Info info) {
        super(id, info);
    }

    @Override
    public Kind kind() {
        return Kind.CAFE;
    }

    @Override
    public String specialLabel() {
        return "Фирменный напиток";
    }
}
