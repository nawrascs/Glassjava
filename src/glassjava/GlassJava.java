package glassjava;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;


public class GlassJava {
    public static void main(String[] args) {
        if (args.length == 0) {
            REPL.start();
            return;
        }
        if (args.length != 1) {
            System.out.println("Usage: java -cp out glassjava.GlassJava [<program.txt>]");
            System.exit(64);
        }
        try {
            String source = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
            if (!run(source, System.out)) System.exit(1);
        } catch (IOException e) {
            System.out.println("Cannot read file: " + args[0]);
            System.exit(66);
        }
    }


    public static boolean run(String source, PrintStream out) {
        try {
            List<Token> tokens = new Lexer(source).scan();
            List<Stmt> program = new Parser(tokens).parse();
            new TypeChecker().check(program);
            new Interpreter(out).run(program);
            return true;
        } catch (GlassError error) {
            new ErrorReporter(out).report(error);
            return false;
        } catch (StackOverflowError e) {
            out.println("Error: the program is nested too deeply");
            return false;
        }
    }
}
