package glassjava;

/** Small helpers for runtime values. */
final class Values {
    private Values() { }

    static Object convert(Object value, Type target) {
        if (target == Type.DOUBLE && value instanceof Integer i) return i.doubleValue();
        return value;
    }
}
