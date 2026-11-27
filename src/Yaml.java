import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/** Writes YAML flow collections. Identifier keys always use single quotes. */
final class Yaml {
    private Yaml() {}

    static String format(Object value) {
        if (value instanceof Map<?, ?> map) {
            StringJoiner entries = new StringJoiner(", ", "{", "}");
            map.forEach((key, item) -> entries.add("'" + key + "': " + format(item)));
            return entries.toString();
        }
        if (value instanceof List<?> list) {
            StringJoiner items = new StringJoiner(", ", "[", "]");
            list.forEach(item -> items.add(format(item)));
            return items.toString();
        }
        return value.toString();
    }
}
