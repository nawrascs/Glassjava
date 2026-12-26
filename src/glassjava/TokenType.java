package glassjava;

/** Every kind of token the lexer can produce. */
public enum TokenType {
    // type keywords
    INT, DOUBLE, BOOLEAN, CHAR, STRING, VOID,
    // control and output keywords
    IF, ELSE, WHILE, FOR, RETURN, PRINT,
    // words reserved to avoid conflicts with Java
    RESERVED,
    // names and literals
    IDENTIFIER, INT_LITERAL, DOUBLE_LITERAL, BOOL_LITERAL, CHAR_LITERAL, STRING_LITERAL,
    // operators
    PLUS, MINUS, STAR, SLASH, PERCENT,
    EQUAL_EQUAL, BANG_EQUAL, LESS, LESS_EQUAL, GREATER, GREATER_EQUAL,
    AND_AND, OR_OR, BANG, ASSIGN,
    // punctuation
    SEMICOLON, COMMA, LEFT_PAREN, RIGHT_PAREN, LEFT_BRACE, RIGHT_BRACE,
    END_OF_FILE
}
