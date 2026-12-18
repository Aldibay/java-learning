package kz.damdi.domain;

public final class Restaurant extends Place {
    public Restaurant(long id, Info info) {
        super(id, info);
    }

    @Override
    public Kind kind() {
        return Kind.RESTAURANT;
    }

    @Override
    public String specialLabel() {
        return "Фирменное блюдо";
    }
}
