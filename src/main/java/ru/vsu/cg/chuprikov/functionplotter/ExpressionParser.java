package ru.vsu.cg.chuprikov.functionplotter;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class ExpressionParser {

    private final String text;
    private final Map<String, Double> parameters;
    private int position;

    private ExpressionParser(String text, Map<String, Double> parameters) {
        this.text = text;
        this.parameters = parameters;
    }

    public interface DoubleUnaryOperator {
        double apply(double x);
    }

    private interface Operation {
        double apply(double a, double b);
    }

    public static DoubleUnaryOperator parse(String expression) {
        return parse(expression, new LinkedHashMap<>());
    }

    public static DoubleUnaryOperator parse(
            String expression, Map<String, Double> parameters) {

        ExpressionParser parser =
                new ExpressionParser(expression, parameters);

        DoubleUnaryOperator result = parser.expression();

        parser.spaces();

        if (parser.position != parser.text.length()) {
            throw parser.error("Неожиданный символ");
        }

        return result;
    }

    private DoubleUnaryOperator expression() {
        DoubleUnaryOperator left = term();

        while (true) {
            spaces();

            if (take('+')) {
                left = binary(left, term(), (a, b) -> a + b);
            } else if (take('-')) {
                left = binary(left, term(), (a, b) -> a - b);
            } else {
                return left;
            }
        }
    }

    private DoubleUnaryOperator term() {
        DoubleUnaryOperator left = unary();

        while (true) {
            spaces();

            if (take('*')) {
                left = binary(left, unary(), (a, b) -> a * b);
            } else if (take('/')) {
                left = binary(left, unary(), (a, b) -> a / b);
            } else if (implicitMultiplication()) {
                left = binary(left, unary(), (a, b) -> a * b);
            } else {
                return left;
            }
        }
    }

    private boolean implicitMultiplication() {
        if (position >= text.length()) {
            return false;
        }

        char c = text.charAt(position);

        return c == '(' || Character.isLetter(c);
    }

    private DoubleUnaryOperator power() {
        DoubleUnaryOperator left = primary();

        spaces();

        if (take('^')) {
            return binary(left, unary(), Math::pow);
        }

        return left;
    }

    private DoubleUnaryOperator unary() {
        spaces();

        if (take('+')) {
            return unary();
        }

        if (take('-')) {
            DoubleUnaryOperator value = unary();
            return x -> -value.apply(x);
        }

        return power();
    }

    private DoubleUnaryOperator primary() {
        spaces();

        if (take('(')) {
            DoubleUnaryOperator value = expression();
            expect(')');
            return value;
        }

        if (position >= text.length()) {
            throw error("Ожидалось выражение");
        }

        char c = text.charAt(position);

        if (Character.isDigit(c) || c == '.') {
            return number();
        }

        if (Character.isLetter(c)) {
            return identifier();
        }

        throw error("Ожидалось число или переменная");
    }

    private DoubleUnaryOperator number() {
        int start = position;

        while (position < text.length()
                && Character.isDigit(text.charAt(position))) {
            position++;
        }

        if (take('.')) {
            while (position < text.length()
                    && Character.isDigit(text.charAt(position))) {
                position++;
            }
        }

        // Научная запись: 1e-3, 2.5E4.
        if (position < text.length()
                && (text.charAt(position) == 'e'
                || text.charAt(position) == 'E')) {

            int exponentStart = position;
            position++;

            if (!take('+')) {
                take('-');
            }

            int digitsStart = position;

            while (position < text.length()
                    && Character.isDigit(text.charAt(position))) {
                position++;
            }

            if (position == digitsStart) {
                position = exponentStart;
            }
        }

        try {
            double value =
                    Double.parseDouble(text.substring(start, position));

            return x -> value;

        } catch (NumberFormatException e) {
            throw error("Некорректное число");
        }
    }

    private DoubleUnaryOperator identifier() {
        int start = position;

        while (position < text.length()
                && Character.isLetter(text.charAt(position))) {
            position++;
        }

        String name = text.substring(start, position)
                .toLowerCase(Locale.ROOT);

        if (name.equals("x")) {
            return x -> x;
        }

        if (name.equals("pi")) {
            return x -> Math.PI;
        }

        if (name.equals("e")) {
            return x -> Math.E;
        }

        if (isFunction(name)) {
            expect('(');
            DoubleUnaryOperator argument = expression();
            expect(')');

            return function(name, argument);
        }

        // Однобуквенные параметры: a, b, k, m и т.д.
        if (name.length() == 1) {
            parameters.putIfAbsent(name, 1.0);
            return x -> parameters.get(name);
        }

        // Неявное умножение: ax, bx, abc.
        if (name.matches("[a-z]+")
                && name.chars().allMatch(ch -> ch != 'e')) {

            DoubleUnaryOperator result = x -> 1.0;

            for (char letter : name.toCharArray()) {
                String parameter = String.valueOf(letter);

                DoubleUnaryOperator value;

                if (letter == 'x') {
                    value = x -> x;
                } else {
                    parameters.putIfAbsent(parameter, 1.0);
                    value = x -> parameters.get(parameter);
                }

                result = binary(result, value, (a, b) -> a * b);
            }

            return result;
        }

        throw error("Неизвестное имя: " + name);
    }

    private boolean isFunction(String name) {
        return switch (name) {
            case "sin", "cos", "tan", "cot",
                 "asin", "acos", "atan",
                 "sqrt", "abs", "ln", "log",
                 "exp", "floor", "ceil",
                 "sinh", "cosh", "tanh" -> true;

            default -> false;
        };
    }

    private DoubleUnaryOperator function(
            String name, DoubleUnaryOperator argument) {

        return switch (name) {
            case "sin" -> x -> Math.sin(argument.apply(x));
            case "cos" -> x -> Math.cos(argument.apply(x));
            case "tan" -> x -> Math.tan(argument.apply(x));
            case "cot" -> x -> 1.0 / Math.tan(argument.apply(x));

            case "asin" -> x -> Math.asin(argument.apply(x));
            case "acos" -> x -> Math.acos(argument.apply(x));
            case "atan" -> x -> Math.atan(argument.apply(x));

            case "sqrt" -> x -> Math.sqrt(argument.apply(x));
            case "abs" -> x -> Math.abs(argument.apply(x));
            case "ln" -> x -> Math.log(argument.apply(x));
            case "log" -> x -> Math.log10(argument.apply(x));
            case "exp" -> x -> Math.exp(argument.apply(x));

            case "floor" -> x -> Math.floor(argument.apply(x));
            case "ceil" -> x -> Math.ceil(argument.apply(x));

            case "sinh" -> x -> Math.sinh(argument.apply(x));
            case "cosh" -> x -> Math.cosh(argument.apply(x));
            case "tanh" -> x -> Math.tanh(argument.apply(x));

            default -> throw error("Неизвестная функция: " + name);
        };
    }

    private DoubleUnaryOperator binary(
            DoubleUnaryOperator a,
            DoubleUnaryOperator b,
            Operation operation) {

        return x -> operation.apply(a.apply(x), b.apply(x));
    }

    private boolean take(char c) {
        if (position < text.length()
                && text.charAt(position) == c) {

            position++;
            return true;
        }

        return false;
    }

    private void expect(char c) {
        spaces();

        if (!take(c)) {
            throw error("Ожидался символ '" + c + "'");
        }
    }

    private void spaces() {
        while (position < text.length()
                && Character.isWhitespace(text.charAt(position))) {
            position++;
        }
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException(
                message + ", позиция " + (position + 1));
    }
}
