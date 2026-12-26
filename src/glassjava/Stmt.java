package glassjava;

import java.util.List;

/** AST nodes for statements and method declarations. */
public interface Stmt {
    void accept(Visitor visitor);

    interface Visitor {
        void visitVarDecl(VarDecl stmt);
        void visitAssign(Assign stmt);
        void visitIf(If stmt);
        void visitWhile(While stmt);
        void visitFor(For stmt);
        void visitPrint(Print stmt);
        void visitReturn(Return stmt);
        void visitCall(CallStmt stmt);
        void visitBlock(Block stmt);
        void visitMethod(Method stmt);
    }

    /** initializer is null when the variable is only declared. */
    record VarDecl(Type type, Token name, Expr initializer) implements Stmt {
        public void accept(Visitor v) { v.visitVarDecl(this); }
    }

    record Assign(Token name, Expr value) implements Stmt {
        public void accept(Visitor v) { v.visitAssign(this); }
    }

    /** elseBranch is null, a Block, or another If (for "else if"). */
    record If(Token keyword, Expr condition, Block thenBranch, Stmt elseBranch) implements Stmt {
        public void accept(Visitor v) { v.visitIf(this); }
    }

    record While(Token keyword, Expr condition, Block body) implements Stmt {
        public void accept(Visitor v) { v.visitWhile(this); }
    }

    /** initializer, condition and update may each be null. */
    record For(Token keyword, Stmt initializer, Expr condition, Assign update, Block body) implements Stmt {
        public void accept(Visitor v) { v.visitFor(this); }
    }

    record Print(Token keyword, Expr value) implements Stmt {
        public void accept(Visitor v) { v.visitPrint(this); }
    }

    record Return(Token keyword, Expr value) implements Stmt {
        public void accept(Visitor v) { v.visitReturn(this); }
    }

    record CallStmt(Expr.Call call) implements Stmt {
        public void accept(Visitor v) { v.visitCall(this); }
    }

    record Block(List<Stmt> statements) implements Stmt {
        public void accept(Visitor v) { v.visitBlock(this); }
    }

    record Param(Type type, Token name) { }

    record Method(Type returnType, Token name, List<Param> params, Block body) implements Stmt {
        public void accept(Visitor v) { v.visitMethod(this); }
    }
}
