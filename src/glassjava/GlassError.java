package glassjava;


public class GlassError extends RuntimeException {
    public enum Kind {
        LEXICAL("Lexical Error"), SYNTAX("Syntax Error"),
        SEMANTIC("Static Semantic Error"), RUNTIME("Runtime Error");

        private final String label;
        Kind(String label) { this.label = label; }
        public String label() { return label; }
    }

    private static final long serialVersionUID = 1L;
    private final Kind kind;
    private final int line;

    public GlassError(Kind kind, int line, String message) {
        super(message);
        this.kind = kind;
        this.line = line;
    }

    public Kind kind() { return kind; }
    public int line() { return line; }
}
