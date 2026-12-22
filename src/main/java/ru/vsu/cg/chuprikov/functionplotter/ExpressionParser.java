package ru.vsu.cg.chuprikov.functionplotter;

import java.util.Locale;

public final class ExpressionParser {
    private final String text;
    private int position;

    private ExpressionParser(String text) { this.text = text; }

    public static DoubleUnaryOperator parse(String expression) {
        ExpressionParser parser = new ExpressionParser(expression);
        DoubleUnaryOperator result = parser.expression();
        parser.spaces();
        if (parser.position != parser.text.length()) throw parser.error("Unexpected symbol");
        return result;
    }

    public interface DoubleUnaryOperator { double apply(double x); }
    private interface Operation { double apply(double a, double b); }

    private DoubleUnaryOperator expression() {
        DoubleUnaryOperator left = term();
        while (true) {
            spaces();
            if (take('+')) left = binary(left, term(), (a, b) -> a + b);
            else if (take('-')) left = binary(left, term(), (a, b) -> a - b);
            else return left;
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
            } else {
                return left;
            }
        }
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
        if (take('(')) { DoubleUnaryOperator value = expression(); expect(')'); return value; }
        if (position < text.length() && (Character.isDigit(text.charAt(position)) || text.charAt(position) == '.')) {
            int start = position;
            while (position < text.length() && (Character.isDigit(text.charAt(position)) || text.charAt(position) == '.')) position++;
            final double value;
            try { value = Double.parseDouble(text.substring(start, position)); }
            catch (NumberFormatException e) { throw error("Invalid number"); }
            return x -> value;
        }
        if (position < text.length() && Character.isLetter(text.charAt(position))) {
            int start = position++;
            while (position < text.length() && Character.isLetter(text.charAt(position))) position++;
            String name = text.substring(start, position).toLowerCase(Locale.ROOT);
            if (name.equals("x")) return x -> x;
            if (name.equals("pi")) return x -> Math.PI;
            if (name.equals("e")) return x -> Math.E;
            expect('(');
            DoubleUnaryOperator argument = expression();
            expect(')');
            return function(name, argument);
        }
        throw error("Expected value");
    }

    private DoubleUnaryOperator function(String name, DoubleUnaryOperator argument) {
        return switch (name) {
            case "sin" -> x -> Math.sin(argument.apply(x));
            case "cos" -> x -> Math.cos(argument.apply(x));
            case "tan" -> x -> Math.tan(argument.apply(x));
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
            default -> throw error("Unknown function: " + name);
        };
    }

    private DoubleUnaryOperator binary(DoubleUnaryOperator a, DoubleUnaryOperator b, Operation op) { return x -> op.apply(a.apply(x), b.apply(x)); }
    private boolean take(char c) { if (position < text.length() && text.charAt(position) == c) { position++; return true; } return false; }
    private void expect(char c) { spaces(); if (!take(c)) throw error("Expected '" + c + "'"); }
    private void spaces() { while (position < text.length() && Character.isWhitespace(text.charAt(position))) position++; }
    private IllegalArgumentException error(String message) { return new IllegalArgumentException(message + " at position " + position); }
}
