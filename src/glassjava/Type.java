package glassjava;

/** The static types of GlassJava. */
public enum Type {
    INT("int"), DOUBLE("double"), BOOLEAN("boolean"), CHAR("char"), STRING("String"), VOID("void");

    private final String label;
    Type(String label) { this.label = label; }

    public boolean isNumeric() { return this == INT || this == DOUBLE; }

    /** True if a value of type 'from' may be stored in this type (int widens to double). */
    public boolean accepts(Type from) {
        return this == from || (this == DOUBLE && from == INT);
    }

    @Override
    public String toString() { return label; }
}
