import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Regression tests for grammar, evaluation, diagnostics and both complete examples. */
public final class TranslatorTest {
    private TranslatorTest() {}

    public static void main(String[] args) throws Exception {
        values();
        expressions();
        invalidInputs();
        commandLine();
        examples(Path.of(args[0], "examples"));
        System.out.println("All translator tests passed.");
    }

    private static void values() throws Exception {
        translates("+0", "0");
        translates("-9999999999999999999999", "-9999999999999999999999");
        translates("#(begin end, #(), #(#(-2)))", "[{}, [], [[-2]]]");
        translates("begin _a := {{! first\nsecond }} begin end := 1; end; end", "{'_a': {'end': 1}}");
        translates("begin true := 0; null := +7; end", "{'true': 0, 'null': 7}");
    }

    private static void expressions() throws Exception {
        translates("5 -> n; $[- n 2] -> smaller; $[+ smaller $[mod n 3]]", "5");
        translates("#(1) -> a; #($[concat a $[concat a #(2)]], $[concat a #()])", "[[1, 1, 2], [1]]");
        translates("$[mod -7 3]", "-1");
        translates("$[+ 9999999999999999999999 1]", "10000000000000000000000");
        translates("begin a := 1; end -> m; #($[concat #(0) #(begin a := 1; end)])", "[[0, {'a': 1}]]");
    }

    private static void invalidInputs() throws Exception {
        String[] cases = {
            "", "01", "-01", "3 4", "1 -> A; 0", "2 -> x1; 0", "1 -> a;",
            "begin a := 1 end", "begin a = 1; end", "#(1,)", "#(1 2)", "#(begin a := #(; end)",
            "{{! unfinished", "begin a := 1; a := 2; end", "1 -> a; 2 -> a; 0",
            "$[+ missing 1]", "$[mod 5 0]", "$[+ 1]", "$[- 1 2 3]", "$[concat #(1) 2]",
            "begin end -> m; $[+ m 1]", "$[+ begin end 1]", "$[* 2 3]", "1 -> n; n"
        };
        for (String source : cases) {
            try {
                translate(source);
                throw new AssertionError("Accepted invalid input: " + source);
            } catch (ParseException | TokenMgrError expected) {
                require(!expected.getMessage().isBlank(), "Missing diagnostic: " + source);
            }
        }
    }

    private static String translate(String source) throws ParseException {
        return Yaml.format(new ConfigParser(new StringReader(source)).document());
    }

    private static void translates(String source, String expected) throws ParseException {
        String actual = translate(source);
        require(expected.equals(actual), source + "\nExpected " + expected + "\nReceived " + actual);
    }

    private static void examples(Path directory) throws Exception {
        for (String name : new String[] {"greenhouse", "sequencer"}) {
            translates(Files.readString(directory.resolve(name + ".conf")),
                    Files.readString(directory.resolve(name + ".yaml")).strip());
        }
    }

    private static int run(String source, ByteArrayOutputStream errors, String... args) {
        var input = new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8));
        return Main.run(args, input, new PrintStream(errors));
    }

    private static void commandLine() throws Exception {
        var errors = new ByteArrayOutputStream();
        Path file = Files.createTempFile("variant17-", ".yaml");
        try {
            String[] args = {"--output", file.toString()};
            require(run("{{! пример }} #(1)", errors, args) == 0, "CLI failed");
            require(Files.readString(file).strip().equals("[1]"), "Wrong file contents");
            require(run("begin", errors, args) != 0, "Missing parse failure");
            require(Files.readString(file).strip().equals("[1]"), "Invalid input overwrote the result");
            require(errors.size() > 0, "Missing stderr diagnostic");
            require(run("0", errors) != 0, "Accepted missing --output");
            require(run("0", errors, "--unknown", file.toString()) != 0, "Accepted unknown option");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
