package glassjava;

import java.io.PrintStream;
import java.util.Scanner;

/** Interactive terminal: type a GlassJava program, press Enter on a blank line to run it. */
public class REPL {

    public static void start() {
        PrintStream out = System.out;

        out.println("============================================");
        out.println("       GlassJava Interactive Shell          ");
        out.println("============================================");
        out.println("  Write your program, then press ENTER on");
        out.println("  an empty line to compile and run it.");
        out.println("  Type 'help' for commands, 'exit' to quit.");
        out.println("============================================");
        out.println();

        StringBuilder buffer = new StringBuilder();

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                // Show >>> for a fresh start, ... for continuation lines
                String prompt = buffer.length() == 0 ? ">>> " : "... ";
                out.print(prompt);
                out.flush();

                // Ctrl+Z on Windows (EOF) ends the session
                if (!scanner.hasNextLine()) {
                    out.println();
                    out.println("Goodbye!");
                    break;
                }

                String line = scanner.nextLine();

                // Commands are only recognised at the start of a new program (empty buffer)
                if (buffer.length() == 0) {
                    switch (line.trim().toLowerCase()) {
                        case "exit", "quit" -> {
                            out.println("Goodbye!");
                            return;
                        }
                        case "clear", "reset" -> {
                            out.println("[Buffer cleared]");
                            continue;
                        }
                        case "help" -> {
                            printHelp(out);
                            continue;
                        }
                        case "" -> { continue; }  // blank line with nothing typed — re-prompt
                    }
                }

                if (line.isBlank()) {
                    // Blank line triggers compilation and execution
                    String code = buffer.toString();
                    buffer.setLength(0);
                    out.println();
                    GlassJava.run(code, out);
                    out.println();
                } else {
                    buffer.append(line).append("\n");
                }
            }
        }
    }

    private static void printHelp(PrintStream out) {
        out.println();
        out.println("  exit  / quit   - close the shell");
        out.println("  clear / reset  - discard what you have typed so far");
        out.println("  (blank line)   - compile and run your program");
        out.println();
        out.println("  Example:");
        out.println("    >>> int x = 5;");
        out.println("    ... print(x);");
        out.println("    ...            <- press Enter on this blank line to run");
        out.println("    5");
        out.println();
    }
}
