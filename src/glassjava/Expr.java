package glassjava;

import java.util.List;

/** AST nodes for expressions. */
public interface Expr {
    <R> R accept(Visitor<R> visitor);

    /** Each operation on expressions (type checking, evaluation) implements this. */
    interface Visitor<R> {
        R visitLiteral(Literal expr);
        R visitVariable(Variable expr);
        R visitUnary(Unary expr);
        R visitBinary(Binary expr);
        R visitCall(Call expr);
    }

    record Literal(Object value, Type type) implements Expr {
        public <R> R accept(Visitor<R> v) { return v.visitLiteral(this); }
    }

    record Variable(Token name) implements Expr {
        public <R> R accept(Visitor<R> v) { return v.visitVariable(this); }
    }

    record Unary(Token operator, Expr operand) implements Expr {
        public <R> R accept(Visitor<R> v) { return v.visitUnary(this); }
    }

    record Binary(Expr left, Token operator, Expr right) implements Expr {
        public <R> R accept(Visitor<R> v) { return v.visitBinary(this); }
    }

    record Call(Token name, List<Expr> arguments) implements Expr {
        public <R> R accept(Visitor<R> v) { return v.visitCall(this); }
    }
}
