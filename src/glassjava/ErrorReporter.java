package glassjava;

import java.io.PrintStream;

public class ErrorReporter {
    private final PrintStream out;

    public ErrorReporter(PrintStream out) { this.out = out; }

    public void report(GlassError error) {
        out.println("[line " + error.line() + "] " + error.kind().label() + ": " + error.getMessage());
    }
}
