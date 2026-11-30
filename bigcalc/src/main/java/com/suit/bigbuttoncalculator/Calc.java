package com.suit.bigbuttoncalculator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** A simple, predictable calculator: type a number, an operator, a number, then "=". */
final class Calc {

    static final int MAX_DIGITS = 15;
    private static final MathContext MC = MathContext.DECIMAL64;

    String entry = "";          // the number being typed
    BigDecimal acc = null;      // the number before the operator, or the last result
    char op = 0;                // '+', '−', '×', '÷'
    boolean justEvaluated = false;
    String expression = "";     // the small line above the number
    static final String DIVIDE_BY_ZERO = "div0";
    String error = null;

    void clear() {
        entry = ""; acc = null; op = 0; justEvaluated = false; expression = ""; error = null;
    }

    void digit(char d) {
        if (justEvaluated || error != null) clear();
        if (digitCount(entry) >= MAX_DIGITS) return;
        if (entry.equals("0")) entry = "";
        if (entry.equals("-0")) entry = "-";
        entry += d;
        refreshExpression();
    }

    void dot() {
        if (justEvaluated || error != null) clear();
        if (entry.isEmpty() || entry.equals("-")) entry += "0";
        if (!entry.contains(".")) entry += ".";
        refreshExpression();
    }

    void backspace() {
        if (justEvaluated || error != null) { clear(); return; }
        if (!entry.isEmpty()) entry = entry.substring(0, entry.length() - 1);
        if (entry.equals("-")) entry = "";
        refreshExpression();
    }

    void operator(char o) {
        if (error != null) clear();
        if (justEvaluated) { justEvaluated = false; }
        if (!entry.isEmpty() && !entry.equals("-")) {
            BigDecimal x = new BigDecimal(entry);
            if (acc == null || op == 0) acc = x;
            else {
                BigDecimal r = apply(acc, op, x);
                if (r == null) return;
                acc = r;
            }
            entry = "";
        }
        if (acc == null) acc = BigDecimal.ZERO;
        op = o;
        refreshExpression();
    }

    /** @return the result, or null if there was nothing to work out. */
    BigDecimal equals() {
        if (error != null) { clear(); return null; }
        if (op == 0 || acc == null) return null;
        BigDecimal x = (entry.isEmpty() || entry.equals("-")) ? acc : new BigDecimal(entry);
        BigDecimal r = apply(acc, op, x);
        if (r == null) return null;
        expression = format(acc) + " " + op + " " + format(x) + " =";
        acc = r; op = 0; entry = ""; justEvaluated = true;
        return r;
    }

    void negate() {
        if (error != null) return;
        if (!entry.isEmpty()) {
            entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
        } else if (justEvaluated && acc != null) {
            acc = acc.negate();
        } else {
            entry = "-";
        }
        refreshExpression();
    }

    void percent() {
        if (error != null || entry.isEmpty() || entry.equals("-")) return;
        BigDecimal x = new BigDecimal(entry);
        // 200 + 10% means "200 plus 10% of 200"; on its own, 10% is 0.1.
        if (acc != null && (op == '+' || op == '−')) x = acc.multiply(x).divide(BigDecimal.valueOf(100), MC);
        else x = x.divide(BigDecimal.valueOf(100), MC);
        entry = x.stripTrailingZeros().toPlainString();
        refreshExpression();
    }

    private BigDecimal apply(BigDecimal a, char o, BigDecimal b) {
        switch (o) {
            case '+': return a.add(b, MC);
            case '−': return a.subtract(b, MC);
            case '×': return a.multiply(b, MC);
            case '÷':
                if (b.signum() == 0) { error = DIVIDE_BY_ZERO; expression = ""; entry = ""; acc = null; op = 0; return null; }
                return a.divide(b, MC);
            default: return b;
        }
    }

    private void refreshExpression() {
        expression = (acc != null && op != 0) ? format(acc) + " " + op : "";
    }

    /** The big number on screen. */
    String display() {
        if (error != null) return error;
        if (!entry.isEmpty()) return groupEntry(entry);
        if (acc != null) return format(acc);
        return "0";
    }

    static int digitCount(String s) {
        int n = 0;
        for (char c : s.toCharArray()) if (Character.isDigit(c)) n++;
        return n;
    }

    /** Adds thousands separators to the number being typed, keeping what was typed after the point. */
    static String groupEntry(String e) {
        boolean neg = e.startsWith("-");
        String body = neg ? e.substring(1) : e;
        if (body.isEmpty()) return e;
        int dot = body.indexOf('.');
        String intPart = dot < 0 ? body : body.substring(0, dot);
        String frac = dot < 0 ? "" : body.substring(dot);
        StringBuilder g = new StringBuilder();
        for (int i = 0; i < intPart.length(); i++) {
            if (i > 0 && (intPart.length() - i) % 3 == 0) g.append(',');
            g.append(intPart.charAt(i));
        }
        return (neg ? "-" : "") + g + frac;
    }

    static String format(BigDecimal v) {
        BigDecimal abs = v.abs();
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(Locale.US);
        DecimalFormat f;
        if (abs.signum() != 0 && (abs.compareTo(new BigDecimal("1e15")) >= 0 || abs.compareTo(new BigDecimal("1e-9")) < 0)) {
            f = new DecimalFormat("0.#########E0", sym);
        } else {
            f = new DecimalFormat("#,##0.##########", sym);
        }
        f.setRoundingMode(RoundingMode.HALF_UP);
        String s = f.format(v);
        return s.equals("-0") ? "0" : s;
    }
}
