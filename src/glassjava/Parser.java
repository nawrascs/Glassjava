package glassjava;

import java.util.ArrayList;
import java.util.List;

import static glassjava.TokenType.*;

/** Recursive descent parser: one method for each grammar rule. It builds the AST. */
public class Parser {
    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) { this.tokens = tokens; }

    /** program = { method_decl | statement } */
    public List<Stmt> parse() {
        List<Stmt> program = new ArrayList<>();
        while (!check(END_OF_FILE)) {
            boolean isMethod = (isType(peek().type()) || check(VOID))
                    && typeAt(1) == IDENTIFIER && typeAt(2) == LEFT_PAREN;
            program.add(isMethod ? method() : statement());
        }
        return program;
    }

    private Stmt.Method method() {
        Type returnType = type(advance());
        Token name = expect(IDENTIFIER, "a method name");
        expect(LEFT_PAREN, "'('");
        List<Stmt.Param> params = new ArrayList<>();
        if (!check(RIGHT_PAREN)) {
            do {
                if (!isType(peek().type())) throw error("Expected a parameter type");
                Type paramType = type(advance());
                params.add(new Stmt.Param(paramType, expect(IDENTIFIER, "a parameter name")));
            } while (match(COMMA));
        }
        expect(RIGHT_PAREN, "')'");
        return new Stmt.Method(returnType, name, params, block());
    }

    private Stmt statement() {
        TokenType next = peek().type();
        if (isType(next)) return varDecl();
        switch (next) {
            case IF: return ifStatement();
            case WHILE: return whileStatement();
            case FOR: return forStatement();
            case PRINT: return printStatement();
            case RETURN: return returnStatement();
            case LEFT_BRACE: return block();
            case IDENTIFIER: {
                if (typeAt(1) == LEFT_PAREN) {
                    Expr.Call call = call(advance());
                    expectSemicolon();
                    return new Stmt.CallStmt(call);
                }
                Stmt.Assign assign = assignment();
                expectSemicolon();
                return assign;
            }
            case RESERVED: throw error("'" + peek().lexeme() + "' is a reserved word and is not supported");
            default: throw error("Expected a statement but found " + describe(peek()));
        }
    }

    private Stmt.VarDecl varDecl() {
        Type type = type(advance());
        Token name = expect(IDENTIFIER, "a variable name");
        Expr initializer = match(ASSIGN) ? expression() : null;
        expectSemicolon();
        return new Stmt.VarDecl(type, name, initializer);
    }

    /** identifier "=" expression (the caller handles the ';'). */
    private Stmt.Assign assignment() {
        Token name = expect(IDENTIFIER, "a variable name");
        expect(ASSIGN, "'='");
        return new Stmt.Assign(name, expression());
    }

    private Stmt.Block block() {
        expect(LEFT_BRACE, "'{'");
        List<Stmt> statements = new ArrayList<>();
        while (!check(RIGHT_BRACE) && !check(END_OF_FILE)) statements.add(statement());
        expect(RIGHT_BRACE, "'}'");
        return new Stmt.Block(statements);
    }

    private Expr condition() {
        expect(LEFT_PAREN, "'('");
        Expr condition = expression();
        expect(RIGHT_PAREN, "')'");
        return condition;
    }

    private Stmt ifStatement() {
        Token keyword = advance();
        Expr condition = condition();
        Stmt.Block thenBranch = block();
        Stmt elseBranch = null;
        if (match(ELSE)) elseBranch = check(IF) ? ifStatement() : block();
        return new Stmt.If(keyword, condition, thenBranch, elseBranch);
    }

    private Stmt whileStatement() {
        Token keyword = advance();
        Expr condition = condition();
        return new Stmt.While(keyword, condition, block());
    }

    private Stmt forStatement() {
        Token keyword = advance();
        expect(LEFT_PAREN, "'('");
        Stmt initializer = null;
        if (isType(peek().type())) {
            initializer = varDecl();
        } else if (!match(SEMICOLON)) {
            initializer = assignment();
            expectSemicolon();
        }
        Expr condition = check(SEMICOLON) ? null : expression();
        expectSemicolon();
        Stmt.Assign update = check(RIGHT_PAREN) ? null : assignment();
        expect(RIGHT_PAREN, "')'");
        return new Stmt.For(keyword, initializer, condition, update, block());
    }

    private Stmt printStatement() {
        Token keyword = advance();
        Expr value = condition();
        expectSemicolon();
        return new Stmt.Print(keyword, value);
    }

    private Stmt returnStatement() {
        Token keyword = advance();
        Expr value = check(SEMICOLON) ? null : expression();
        expectSemicolon();
        return new Stmt.Return(keyword, value);
    }

    // ----- expressions, from lowest to highest precedence -----

    private Expr expression() { return logicalOr(); }

    private Expr logicalOr() {
        Expr expr = logicalAnd();
        while (check(OR_OR)) expr = new Expr.Binary(expr, advance(), logicalAnd());
        return expr;
    }

    private Expr logicalAnd() {
        Expr expr = equality();
        while (check(AND_AND)) expr = new Expr.Binary(expr, advance(), equality());
        return expr;
    }

    private Expr equality() {
        Expr expr = relational();
        while (check(EQUAL_EQUAL) || check(BANG_EQUAL)) expr = new Expr.Binary(expr, advance(), relational());
        return expr;
    }

    private Expr relational() {
        Expr expr = additive();
        while (check(LESS) || check(LESS_EQUAL) || check(GREATER) || check(GREATER_EQUAL)) {
            expr = new Expr.Binary(expr, advance(), additive());
        }
        return expr;
    }

    private Expr additive() {
        Expr expr = multiplicative();
        while (check(PLUS) || check(MINUS)) expr = new Expr.Binary(expr, advance(), multiplicative());
        return expr;
    }

    private Expr multiplicative() {
        Expr expr = unary();
        while (check(STAR) || check(SLASH) || check(PERCENT)) expr = new Expr.Binary(expr, advance(), unary());
        return expr;
    }

    private Expr unary() {
        if (check(PLUS) || check(MINUS) || check(BANG)) return new Expr.Unary(advance(), unary());
        return primary();
    }

    private Expr primary() {
        Token token = peek();
        switch (token.type()) {
            case INT_LITERAL: advance(); return new Expr.Literal(token.value(), Type.INT);
            case DOUBLE_LITERAL: advance(); return new Expr.Literal(token.value(), Type.DOUBLE);
            case BOOL_LITERAL: advance(); return new Expr.Literal(token.value(), Type.BOOLEAN);
            case CHAR_LITERAL: advance(); return new Expr.Literal(token.value(), Type.CHAR);
            case STRING_LITERAL: advance(); return new Expr.Literal(token.value(), Type.STRING);
            case IDENTIFIER:
                advance();
                return check(LEFT_PAREN) ? call(token) : new Expr.Variable(token);
            case LEFT_PAREN:
                advance();
                Expr inner = expression();
                expect(RIGHT_PAREN, "')'");
                return inner;
            default:
                throw error("Expected a value but found " + describe(token));
        }
    }

    private Expr.Call call(Token name) {
        expect(LEFT_PAREN, "'('");
        List<Expr> arguments = new ArrayList<>();
        if (!check(RIGHT_PAREN)) {
            do {
                arguments.add(expression());
            } while (match(COMMA));
        }
        expect(RIGHT_PAREN, "')'");
        return new Expr.Call(name, arguments);
    }

    // ----- helpers -----

    private static boolean isType(TokenType t) {
        return t == INT || t == DOUBLE || t == BOOLEAN || t == CHAR || t == STRING;
    }

    private static Type type(Token token) {
        return switch (token.type()) {
            case INT -> Type.INT;
            case DOUBLE -> Type.DOUBLE;
            case BOOLEAN -> Type.BOOLEAN;
            case CHAR -> Type.CHAR;
            case STRING -> Type.STRING;
            default -> Type.VOID;
        };
    }

    private Token peek() { return tokens.get(current); }
    private TokenType typeAt(int offset) {
        return tokens.get(Math.min(current + offset, tokens.size() - 1)).type();
    }
    private boolean check(TokenType type) { return peek().type() == type; }
    private Token advance() { return tokens.get(current++); }

    private boolean match(TokenType type) {
        if (!check(type)) return false;
        current++;
        return true;
    }

    private Token expect(TokenType type, String what) {
        if (check(type)) return advance();
        throw error("Expected " + what + " but found " + describe(peek()));
    }

    /** A missing ';' is reported on the line of the statement that needs it. */
    private void expectSemicolon() {
        if (match(SEMICOLON)) return;
        int line = current > 0 ? tokens.get(current - 1).line() : peek().line();
        throw new GlassError(GlassError.Kind.SYNTAX, line, "Missing ';' before " + describe(peek()));
    }

    private static String describe(Token token) {
        return token.type() == END_OF_FILE ? "end of file" : "'" + token.lexeme() + "'";
    }

    private GlassError error(String message) {
        return new GlassError(GlassError.Kind.SYNTAX, peek().line(), message);
    }
}
