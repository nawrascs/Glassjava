package glassjava;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static glassjava.TokenType.*;

/** Checks declarations, initialization and types before anything is executed. */
public class TypeChecker implements Expr.Visitor<Type>, Stmt.Visitor {
    private final Map<String, Stmt.Method> methods = new HashMap<>();
    private SymbolTable scope = new SymbolTable();
    private Set<String> initialized = new HashSet<>();  // variables that surely have a value
    private Stmt.Method currentMethod = null;

    public void check(List<Stmt> program) {
        // Pass 1: record every method so it can be called before its declaration.
        for (Stmt stmt : program) {
            if (stmt instanceof Stmt.Method m && methods.put(m.name().lexeme(), m) != null) {
                throw error(m.name(), "Method '" + m.name().lexeme() + "' is declared twice");
            }
        }
        // Pass 2: global statements in order, then each method body.
        for (Stmt stmt : program) {
            if (!(stmt instanceof Stmt.Method)) stmt.accept(this);
        }
        for (Stmt stmt : program) {
            if (stmt instanceof Stmt.Method) stmt.accept(this);
        }
    }

    @Override
    public void visitMethod(Stmt.Method method) {
        currentMethod = method;
        scope = new SymbolTable();
        initialized = new HashSet<>();
        for (Stmt.Param param : method.params()) {
            declare(param.name(), param.type());
            initialized.add(param.name().lexeme());
        }
        method.body().accept(this);
        if (method.returnType() != Type.VOID && !alwaysReturns(method.body())) {
            throw error(method.name(), "Method '" + method.name().lexeme() + "' must return a value of type "
                    + method.returnType() + " on every path");
        }
    }

    private static boolean alwaysReturns(Stmt stmt) {
        if (stmt instanceof Stmt.Return) return true;
        if (stmt instanceof Stmt.Block b) return b.statements().stream().anyMatch(TypeChecker::alwaysReturns);
        if (stmt instanceof Stmt.If i) {
            return i.elseBranch() != null && alwaysReturns(i.thenBranch()) && alwaysReturns(i.elseBranch());
        }
        return false;
    }

    @Override
    public void visitVarDecl(Stmt.VarDecl stmt) {
        Type valueType = stmt.initializer() == null ? null : typeOf(stmt.initializer());
        declare(stmt.name(), stmt.type());
        if (valueType != null) {
            requireAssignable(stmt.type(), valueType, stmt.name());
            initialized.add(stmt.name().lexeme());
        }
    }

    private void declare(Token name, Type type) {
        if (scope.lookup(name.lexeme()) != null) {
            throw error(name, "Variable '" + name.lexeme() + "' is already declared");
        }
        scope.declare(name.lexeme(), type);
    }

    @Override
    public void visitAssign(Stmt.Assign stmt) {
        SymbolTable.Symbol symbol = require(stmt.name());
        requireAssignable(symbol.type(), typeOf(stmt.value()), stmt.name());
        initialized.add(stmt.name().lexeme());
    }

    @Override
    public void visitIf(Stmt.If stmt) {
        requireCondition(stmt.condition(), stmt.keyword());
        Set<String> before = initialized;
        initialized = new HashSet<>(before);
        stmt.thenBranch().accept(this);
        Set<String> afterThen = initialized;
        initialized = new HashSet<>(before);
        if (stmt.elseBranch() != null) stmt.elseBranch().accept(this);
        initialized.retainAll(afterThen);  // only what BOTH paths assigned
        initialized.addAll(before);
    }

    @Override
    public void visitWhile(Stmt.While stmt) {
        requireCondition(stmt.condition(), stmt.keyword());
        checkMayBeSkipped(stmt.body(), null);
    }

    @Override
    public void visitFor(Stmt.For stmt) {
        Set<String> outer = scope.names();
        if (stmt.initializer() != null) stmt.initializer().accept(this);
        if (stmt.condition() != null) requireCondition(stmt.condition(), stmt.keyword());
        checkMayBeSkipped(stmt.body(), stmt.update());
        closeScope(outer);  // the loop variable ends with the loop
    }

    /** A loop body may run zero times, so its assignments do not count afterwards. */
    private void checkMayBeSkipped(Stmt body, Stmt update) {
        Set<String> before = new HashSet<>(initialized);
        body.accept(this);
        if (update != null) update.accept(this);
        initialized = before;
    }

    @Override
    public void visitPrint(Stmt.Print stmt) {
        if (typeOf(stmt.value()) == Type.VOID) throw error(stmt.keyword(), "Cannot print a void method");
    }

    @Override
    public void visitReturn(Stmt.Return stmt) {
        if (currentMethod == null) throw error(stmt.keyword(), "'return' can only be used inside a method");
        Type expected = currentMethod.returnType();
        Type actual = stmt.value() == null ? Type.VOID : typeOf(stmt.value());
        boolean valid = expected == Type.VOID ? stmt.value() == null : expected.accepts(actual);
        if (!valid) {
            throw error(stmt.keyword(), "Type mismatch: method returns " + expected + " but got " + actual);
        }
    }

    @Override
    public void visitCall(Stmt.CallStmt stmt) { typeOf(stmt.call()); }

    @Override
    public void visitBlock(Stmt.Block stmt) {
        Set<String> outer = scope.names();
        stmt.statements().forEach(s -> s.accept(this));
        closeScope(outer);
    }

    /** Variables declared inside a block cannot be used after it, as in Java. */
    private void closeScope(Set<String> outer) {
        scope.keepOnly(outer);
        initialized.retainAll(outer);
    }

    // ----- expressions: each returns its static type -----

    private Type typeOf(Expr expr) { return expr.accept(this); }

    @Override
    public Type visitLiteral(Expr.Literal expr) { return expr.type(); }

    @Override
    public Type visitVariable(Expr.Variable expr) {
        SymbolTable.Symbol symbol = require(expr.name());
        if (!initialized.contains(expr.name().lexeme())) {
            throw error(expr.name(), "Variable '" + expr.name().lexeme() + "' may not have a value yet");
        }
        return symbol.type();
    }

    @Override
    public Type visitUnary(Expr.Unary expr) {
        Type type = typeOf(expr.operand());
        boolean valid = expr.operator().type() == BANG ? type == Type.BOOLEAN : type.isNumeric();
        if (!valid) throw error(expr.operator(), "Operator '" + expr.operator().lexeme() + "' cannot be used on " + type);
        return type;
    }

    @Override
    public Type visitBinary(Expr.Binary expr) {
        Type left = typeOf(expr.left());
        Type right = typeOf(expr.right());
        Token op = expr.operator();
        boolean numbers = left.isNumeric() && right.isNumeric();
        Type result = null;
        switch (op.type()) {
            case PLUS -> {
                boolean text = (left == Type.STRING || right == Type.STRING)
                        && left != Type.VOID && right != Type.VOID;
                if (text) result = Type.STRING;
                else if (numbers) result = widest(left, right);
            }
            case MINUS, STAR, SLASH, PERCENT -> { if (numbers) result = widest(left, right); }
            case LESS, LESS_EQUAL, GREATER, GREATER_EQUAL -> { if (numbers) result = Type.BOOLEAN; }
            case EQUAL_EQUAL, BANG_EQUAL -> {
                if (numbers || (left == right && left != Type.VOID)) result = Type.BOOLEAN;
            }
            case AND_AND, OR_OR -> {
                if (left == Type.BOOLEAN && right == Type.BOOLEAN) result = Type.BOOLEAN;
            }
            default -> { }
        }
        if (result == null) {
            throw error(op, "Operator '" + op.lexeme() + "' cannot be used on " + left + " and " + right);
        }
        return result;
    }

    @Override
    public Type visitCall(Expr.Call expr) {
        String name = expr.name().lexeme();
        Stmt.Method method = methods.get(name);
        if (method == null) throw error(expr.name(), "Method '" + name + "' is not declared");
        if (method.params().size() != expr.arguments().size()) {
            throw error(expr.name(), "Method '" + name + "' needs " + method.params().size()
                    + " argument(s) but got " + expr.arguments().size());
        }
        for (int i = 0; i < expr.arguments().size(); i++) {
            requireAssignable(method.params().get(i).type(), typeOf(expr.arguments().get(i)), expr.name());
        }
        return method.returnType();
    }

    private static Type widest(Type a, Type b) {
        return a == Type.DOUBLE || b == Type.DOUBLE ? Type.DOUBLE : Type.INT;
    }

    private SymbolTable.Symbol require(Token name) {
        SymbolTable.Symbol symbol = scope.lookup(name.lexeme());
        if (symbol == null) throw error(name, "Variable '" + name.lexeme() + "' is not declared");
        return symbol;
    }

    private void requireAssignable(Type target, Type value, Token where) {
        if (!target.accepts(value)) {
            throw error(where, "Type mismatch: cannot use " + value + " where " + target + " is expected");
        }
    }

    private void requireCondition(Expr condition, Token keyword) {
        Type type = typeOf(condition);
        if (type != Type.BOOLEAN) {
            throw error(keyword, "The condition of '" + keyword.lexeme() + "' must be boolean, not " + type);
        }
    }

    private static GlassError error(Token token, String message) {
        return new GlassError(GlassError.Kind.SEMANTIC, token.line(), message);
    }
}
