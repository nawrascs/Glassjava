package glassjava;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static glassjava.TokenType.*;


public class Lexer {
    private static final Map<String, TokenType> KEYWORDS = Map.ofEntries(
            Map.entry("int", INT), Map.entry("double", DOUBLE),
            Map.entry("boolean", BOOLEAN), Map.entry("bool", BOOLEAN),
            Map.entry("char", CHAR), Map.entry("String", STRING), Map.entry("void", VOID),
            Map.entry("if", IF), Map.entry("else", ELSE), Map.entry("while", WHILE),
            Map.entry("for", FOR), Map.entry("return", RETURN), Map.entry("print", PRINT),
            Map.entry("class", RESERVED), Map.entry("public", RESERVED),
            Map.entry("static", RESERVED), Map.entry("new", RESERVED));

    private final String source;
    private final List<Token> tokens = new ArrayList<>();
    private int start = 0;    // first character of the current token
    private int current = 0;  // next character to read
    private int line = 1;

    public Lexer(String source) { this.source = source; }

    public List<Token> scan() {
        while (!atEnd()) {
            start = current;
            scanToken();
        }
        tokens.add(new Token(END_OF_FILE, "", null, line));
        return tokens;
    }

    private void scanToken() {
        char c = advance();
        switch (c) {
            case ' ', '\t', '\r', '\uFEFF' -> { }
            case '\n' -> line++;
            case '+' -> add(PLUS);
            case '-' -> add(MINUS);
            case '*' -> add(STAR);
            case '%' -> add(PERCENT);
            case ';' -> add(SEMICOLON);
            case ',' -> add(COMMA);
            case '(' -> add(LEFT_PAREN);
            case ')' -> add(RIGHT_PAREN);
            case '{' -> add(LEFT_BRACE);
            case '}' -> add(RIGHT_BRACE);
            case '=' -> add(match('=') ? EQUAL_EQUAL : ASSIGN);
            case '!' -> add(match('=') ? BANG_EQUAL : BANG);
            case '<' -> add(match('=') ? LESS_EQUAL : LESS);
            case '>' -> add(match('=') ? GREATER_EQUAL : GREATER);
            case '&' -> { if (match('&')) add(AND_AND); else throw error("Invalid character '&' (did you mean '&&'?)"); }
            case '|' -> { if (match('|')) add(OR_OR); else throw error("Invalid character '|' (did you mean '||'?)"); }
            case '/' -> slash();
            case '"' -> string();
            case '\'' -> character();
            default -> {
                if (isDigit(c)) number();
                else if (isIdentifierStart(c)) word();
                else throw error("Invalid character '" + c + "'");
            }
        }
    }

    private void slash() {
        if (match('/')) {
            while (!atEnd() && peek() != '\n') advance();
        } else if (match('*')) {
            int startLine = line;
            while (!(peek() == '*' && peekNext() == '/')) {
                if (atEnd()) throw new GlassError(GlassError.Kind.LEXICAL, startLine, "Comment is never closed");
                if (advance() == '\n') line++;
            }
            current += 2;
        } else {
            add(SLASH);
        }
    }

    private void string() {
        StringBuilder text = new StringBuilder();
        while (peek() != '"') {
            if (atEnd() || peek() == '\n') throw error("String is missing its closing quote");
            text.append(readCharacter());
        }
        advance();
        add(STRING_LITERAL, text.toString());
    }

    private void character() {
        if (atEnd() || peek() == '\'' || peek() == '\n') throw error("A char must hold exactly one character");
        char value = readCharacter();
        if (!match('\'')) throw error("A char must hold exactly one character");
        add(CHAR_LITERAL, value);
    }

    /** Reads one character of a string or char, handling escapes such as \n. */
    private char readCharacter() {
        char c = advance();
        if (c != '\\') return c;
        if (atEnd()) throw error("Unfinished escape sequence");
        char escaped = advance();
        return switch (escaped) {
            case 'n' -> '\n';
            case 't' -> '\t';
            case '\\', '"', '\'' -> escaped;
            default -> throw error("Unknown escape sequence '\\" + escaped + "'");
        };
    }

    private void number() {
        while (isDigit(peek())) advance();
        boolean isDouble = peek() == '.' && isDigit(peekNext());
        if (isDouble) {
            advance();
            while (isDigit(peek())) advance();
        }
        if (isIdentifierStart(peek())) throw error("A name cannot start with a digit");
        String text = source.substring(start, current);
        if (isDouble) {
            add(DOUBLE_LITERAL, Double.parseDouble(text));
            return;
        }
        try {
            add(INT_LITERAL, Integer.parseInt(text));
        } catch (NumberFormatException e) {
            throw error("Integer " + text + " is too large for int");
        }
    }

    private void word() {
        while (isIdentifierStart(peek()) || isDigit(peek())) advance();
        String text = source.substring(start, current);
        if (text.equals("true") || text.equals("false")) add(BOOL_LITERAL, Boolean.parseBoolean(text));
        else add(KEYWORDS.getOrDefault(text, IDENTIFIER));
    }

    private static boolean isDigit(char c) { return c >= '0' && c <= '9'; }

    private static boolean isIdentifierStart(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_' || c == '$';
    }

    private boolean atEnd() { return current >= source.length(); }
    private char advance() { return source.charAt(current++); }
    private char peek() { return atEnd() ? '\0' : source.charAt(current); }
    private char peekNext() { return current + 1 >= source.length() ? '\0' : source.charAt(current + 1); }

    private boolean match(char expected) {
        if (peek() != expected) return false;
        current++;
        return true;
    }

    private void add(TokenType type) { add(type, null); }

    private void add(TokenType type, Object value) {
        tokens.add(new Token(type, source.substring(start, current), value, line));
    }

    private GlassError error(String message) {
        return new GlassError(GlassError.Kind.LEXICAL, line, message);
    }
}
