import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Reads a configuration from standard input and writes a UTF-8 YAML file. */
public final class Main {
    private static final int ARGUMENT_COUNT = 2;
    private static final int FAILURE = 1;
    private static final int USAGE_ERROR = 2;

    private Main() {}

    public static void main(String[] args) {
        System.exit(run(args, System.in, System.err));
    }

    static int run(String[] args, InputStream input, PrintStream errors) {
        if (args.length != ARGUMENT_COUNT || !"--output".equals(args[0]) || args[1].isBlank()) {
            errors.println("Usage: run.bat run --output FILE");
            return USAGE_ERROR;
        }
        try {
            ConfigParser parser = new ConfigParser(new InputStreamReader(input, StandardCharsets.UTF_8));
            String yaml = Yaml.format(parser.document());
            Files.writeString(Path.of(args[1]), yaml + System.lineSeparator(), StandardCharsets.UTF_8);
            return 0;
        } catch (ParseException | TokenMgrError | IOException | InvalidPathException error) {
            errors.println("Error: " + error.getMessage());
            return FAILURE;
        }
    }
}
