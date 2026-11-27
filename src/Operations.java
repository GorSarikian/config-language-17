import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/** Evaluates binary operators with type checks at the source location. */
final class Operations {
    private Operations() {}

    static Object apply(Token op, Object left, Object right) throws ParseException {
        if (op.kind == ConfigParserConstants.CONCAT) {
            if (!(left instanceof List<?> first) || !(right instanceof List<?> second)) {
                throw ConfigParser.error(op, "concat expects two arrays");
            }
            List<Object> result = new ArrayList<>(first);
            result.addAll(second);
            return result;
        }
        if (!(left instanceof BigInteger a) || !(right instanceof BigInteger b)) {
            throw ConfigParser.error(op, op.image + " expects two integers");
        }
        return switch (op.kind) {
            case ConfigParserConstants.PLUS -> a.add(b);
            case ConfigParserConstants.MINUS -> a.subtract(b);
            case ConfigParserConstants.MOD -> remainder(op, a, b);
            default -> throw new IllegalArgumentException(op.image);
        };
    }

    private static BigInteger remainder(Token op, BigInteger a, BigInteger b) throws ParseException {
        if (b.signum() == 0) {
            throw ConfigParser.error(op, "mod by zero");
        }
        return a.remainder(b);
    }
}
