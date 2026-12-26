package glassjava;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/** Runs every tests/*.txt program and compares its output with the matching .expected file. */
public class TestRunner {
    public static void main(String[] args) throws IOException {
        List<Path> programs;
        try (Stream<Path> files = Files.list(Path.of("tests"))) {
            programs = files.filter(p -> p.toString().endsWith(".txt")).sorted().toList();
        }
        int passed = 0;
        for (Path program : programs) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            GlassJava.run(Files.readString(program), new PrintStream(buffer, true, StandardCharsets.UTF_8));
            String actual = clean(buffer.toString(StandardCharsets.UTF_8));
            Path expectedFile = Path.of(program.toString().replace(".txt", ".expected"));
            String expected = clean(Files.readString(expectedFile));
            boolean ok = actual.equals(expected);
            if (ok) passed++;
            System.out.println((ok ? "PASS  " : "FAIL  ") + program.getFileName());
            if (!ok) System.out.println("  expected: " + expected + "\n  actual:   " + actual);
        }
        System.out.println("\n" + passed + "/" + programs.size() + " tests passed");
        if (passed != programs.size()) System.exit(1);
    }

    private static String clean(String text) { return text.replace("\r\n", "\n").strip(); }
}
