package echo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

final class Json {

    static final class ParseException extends RuntimeException {
        ParseException(String message, int pos) {
            super(message + " at position " + pos);
        }
    }

    private final String s;
    private int pos;

    private Json(String s) {
        this.s = s;
    }

    static Object parse(String text) {
        var parser = new Json(text);
        var value = parser.value();
        parser.ws();
        if (parser.pos != text.length()) throw new ParseException("Unexpected trailing content", parser.pos);
        return value;
    }

    static String stringify(Map<String, ?> map) {
        return map.entrySet().stream()
                .map(e -> quote(e.getKey()) + ":" + switch (e.getValue()) {
                    case null -> "null";
                    case Number _, Boolean _ -> e.getValue().toString();
                    case Object v -> quote(v.toString());
                })
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static String quote(String str) {
        var sb = new StringBuilder("\"");
        str.chars().forEach(c -> sb.append(switch (c) {
            case '"' -> "\\\"";
            case '\\' -> "\\\\";
            case '\n' -> "\\n";
            case '\r' -> "\\r";
            case '\t' -> "\\t";
            case '\b' -> "\\b";
            case '\f' -> "\\f";
            default -> c < 0x20 ? "\\u%04x".formatted(c) : String.valueOf((char) c);
        }));
        return sb.append('"').toString();
    }

    private void ws() {
        while (this.pos < this.s.length() && " \t\r\n".indexOf(this.s.charAt(this.pos)) >= 0) this.pos++;
    }

    private char peek() {
        if (this.pos >= this.s.length()) throw new ParseException("Unexpected end of input", this.pos);
        return this.s.charAt(this.pos);
    }

    private char next() {
        var c = this.peek();
        this.pos++;
        return c;
    }

    private void expect(char c) {
        if (this.peek() != c) throw new ParseException("Expected '" + c + "'", this.pos);
        this.pos++;
    }

    private boolean consume(char c) {
        this.ws();
        if (this.peek() != c) return false;
        this.pos++;
        return true;
    }

    private Object value() {
        this.ws();
        return switch (this.peek()) {
            case '{' -> this.object();
            case '[' -> this.array();
            case '"' -> this.string();
            case 't' -> this.literal("true", Boolean.TRUE);
            case 'f' -> this.literal("false", Boolean.FALSE);
            case 'n' -> this.literal("null", null);
            case '-', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> this.number();
            default -> throw new ParseException("Unexpected character '" + this.peek() + "'", this.pos);
        };
    }

    private Map<String, Object> object() {
        this.expect('{');
        var map = new LinkedHashMap<String, Object>();
        if (this.consume('}')) return map;
        do {
            this.ws();
            var key = this.string();
            this.ws();
            this.expect(':');
            map.put(key, this.value());
        } while (this.consume(','));
        this.expect('}');
        return map;
    }

    private List<Object> array() {
        this.expect('[');
        var list = new ArrayList<Object>();
        if (this.consume(']')) return list;
        do {
            list.add(this.value());
        } while (this.consume(','));
        this.expect(']');
        return list;
    }

    private String string() {
        this.expect('"');
        var sb = new StringBuilder();
        while (true) {
            var c = this.next();
            switch (c) {
                case '"' -> {
                    return sb.toString();
                }
                case '\\' -> sb.append(this.escape());
                default -> {
                    if (c < 0x20) throw new ParseException("Control character in string", this.pos - 1);
                    sb.append(c);
                }
            }
        }
    }

    private char escape() {
        return switch (this.next()) {
            case '"' -> '"';
            case '\\' -> '\\';
            case '/' -> '/';
            case 'b' -> '\b';
            case 'f' -> '\f';
            case 'n' -> '\n';
            case 'r' -> '\r';
            case 't' -> '\t';
            case 'u' -> {
                try {
                    var c = (char) Integer.parseInt(this.s.substring(this.pos, this.pos + 4), 16);
                    this.pos += 4;
                    yield c;
                } catch (IndexOutOfBoundsException | NumberFormatException _) {
                    throw new ParseException("Invalid unicode escape", this.pos);
                }
            }
            default -> throw new ParseException("Invalid escape '\\" + this.s.charAt(this.pos - 1) + "'", this.pos - 1);
        };
    }

    private Object literal(String word, Object value) {
        if (!this.s.startsWith(word, this.pos)) throw new ParseException("Expected '" + word + "'", this.pos);
        this.pos += word.length();
        return value;
    }

    private BigDecimal number() {
        var start = this.pos;
        while (this.pos < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.pos)) >= 0) this.pos++;
        try {
            return new BigDecimal(this.s.substring(start, this.pos));
        } catch (NumberFormatException _) {
            throw new ParseException("Invalid number", start);
        }
    }
}
