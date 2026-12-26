package glassjava;

/** One token: its kind, the exact text (lexeme), its literal value and its line. */
public record Token(TokenType type, String lexeme, Object value, int line) { }
