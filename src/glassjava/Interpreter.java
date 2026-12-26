package glassjava;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static glassjava.TokenType.*;


public class Interpreter implements Expr.Visitor<Object>, Stmt.Visitor {
    private static final int MAX_CALL_DEPTH = 1000;

    /** Used only to jump out of a method body when 'return' runs. */
    private static class ReturnSignal extends RuntimeException {
        private static final long serialVersionUID = 1L;
        private final transient Object value;
        ReturnSignal(Object value) {
            super(null, null, false, false);
            this.value = value;
        }
    }

    private final PrintStream out;
    private final Map<String, Stmt.Method> methods = new HashMap<>();
    private SymbolTable scope = new SymbolTable();
    private int depth = 0;

    public Interpreter(PrintStream out) { this.out = out; }

    public void run(List<Stmt> program) {
        for (Stmt stmt : program) {
            if (stmt instanceof Stmt.Method m) methods.put(m.name().lexeme(), m);
        }
        for (Stmt stmt : program) {
            if (!(stmt instanceof Stmt.Method)) stmt.accept(this);
        }
    }

    private Object evaluate(Expr expr) { return expr.accept(this); }
    private boolean isTrue(Expr expr) { return (Boolean) evaluate(expr); }

    @Override
    public void visitMethod(Stmt.Method stmt) { }  // registered in run()

    @Override
    public void visitVarDecl(Stmt.VarDecl stmt) {
        Object value = stmt.initializer() == null ? null : evaluate(stmt.initializer());
        SymbolTable.Symbol symbol = scope.declare(stmt.name().lexeme(), stmt.type());
        if (value != null) symbol.setValue(value);
    }

    @Override
    public void visitAssign(Stmt.Assign stmt) {
        scope.lookup(stmt.name().lexeme()).setValue(evaluate(stmt.value()));
    }

    @Override
    public void visitIf(Stmt.If stmt) {
        if (isTrue(stmt.condition())) stmt.thenBranch().accept(this);
        else if (stmt.elseBranch() != null) stmt.elseBranch().accept(this);
    }

    @Override
    public void visitWhile(Stmt.While stmt) {
        while (isTrue(stmt.condition())) stmt.body().accept(this);
    }

    @Override
    public void visitFor(Stmt.For stmt) {
        if (stmt.initializer() != null) stmt.initializer().accept(this);
        while (stmt.condition() == null || isTrue(stmt.condition())) {
            stmt.body().accept(this);
            if (stmt.update() != null) stmt.update().accept(this);
        }
    }

    @Override
    public void visitPrint(Stmt.Print stmt) { out.println(String.valueOf(evaluate(stmt.value()))); }

    @Override
    public void visitReturn(Stmt.Return stmt) {
        throw new ReturnSignal(stmt.value() == null ? null : evaluate(stmt.value()));
    }

    @Override
    public void visitCall(Stmt.CallStmt stmt) { evaluate(stmt.call()); }

    @Override
    public void visitBlock(Stmt.Block stmt) {
        for (Stmt s : stmt.statements()) s.accept(this);
    }

    @Override
    public Object visitLiteral(Expr.Literal expr) { return expr.value(); }

    @Override
    public Object visitVariable(Expr.Variable expr) { return scope.lookup(expr.name().lexeme()).value(); }

    @Override
    public Object visitUnary(Expr.Unary expr) {
        Object value = evaluate(expr.operand());
        return switch (expr.operator().type()) {
            case BANG -> !(Boolean) value;
            case MINUS -> value instanceof Integer i ? (Object) (-i) : (Object) (-(Double) value);
            default -> value;
        };
    }

    @Override
    public Object visitBinary(Expr.Binary expr) {
        Token op = expr.operator();
        // && and || evaluate the right side only when needed (short circuit).
        if (op.type() == AND_AND) return isTrue(expr.left()) && isTrue(expr.right());
        if (op.type() == OR_OR) return isTrue(expr.left()) || isTrue(expr.right());

        Object left = evaluate(expr.left());
        Object right = evaluate(expr.right());

        if (op.type() == PLUS && (left instanceof String || right instanceof String)) {
            return String.valueOf(left) + right;
        }
        if (left instanceof Integer a && right instanceof Integer b) return integers(a, op, b);
        if (left instanceof Number a && right instanceof Number b) {
            return doubles(a.doubleValue(), op, b.doubleValue());
        }
        // only == and != reach this point (boolean, char, String compared by value)
        return op.type() == EQUAL_EQUAL ? left.equals(right) : !left.equals(right);
    }

    private Object integers(int a, Token op, int b) {
        if (b == 0 && (op.type() == SLASH || op.type() == PERCENT)) throw divisionByZero(op);
        return switch (op.type()) {
            case PLUS -> a + b;
            case MINUS -> a - b;
            case STAR -> a * b;
            case SLASH -> a / b;
            case PERCENT -> a % b;
            case LESS -> a < b;
            case LESS_EQUAL -> a <= b;
            case GREATER -> a > b;
            case GREATER_EQUAL -> a >= b;
            case EQUAL_EQUAL -> a == b;
            default -> a != b;
        };
    }

    private Object doubles(double a, Token op, double b) {
        if (b == 0 && (op.type() == SLASH || op.type() == PERCENT)) throw divisionByZero(op);
        return switch (op.type()) {
            case PLUS -> a + b;
            case MINUS -> a - b;
            case STAR -> a * b;
            case SLASH -> a / b;
            case PERCENT -> a % b;
            case LESS -> a < b;
            case LESS_EQUAL -> a <= b;
            case GREATER -> a > b;
            case GREATER_EQUAL -> a >= b;
            case EQUAL_EQUAL -> a == b;
            default -> a != b;
        };
    }

    @Override
    public Object visitCall(Expr.Call expr) {
        Stmt.Method method = methods.get(expr.name().lexeme());
        SymbolTable local = new SymbolTable();
        List<Object> arguments = new ArrayList<>();
        for (Expr argument : expr.arguments()) arguments.add(evaluate(argument));
        for (int i = 0; i < arguments.size(); i++) {
            Stmt.Param param = method.params().get(i);
            local.declare(param.name().lexeme(), param.type()).setValue(arguments.get(i));
        }
        if (depth == MAX_CALL_DEPTH) {
            throw new GlassError(GlassError.Kind.RUNTIME, expr.name().line(),
                    "Too many nested method calls (is the recursion missing a stop condition?)");
        }
        SymbolTable caller = scope;
        scope = local;
        depth++;
        try {
            method.body().accept(this);
            return null;
        } catch (ReturnSignal signal) {
            return Values.convert(signal.value, method.returnType());
        } finally {
            scope = caller;
            depth--;
        }
    }

    private static GlassError divisionByZero(Token op) {
        return new GlassError(GlassError.Kind.RUNTIME, op.line(), "Division by zero");
    }
}
