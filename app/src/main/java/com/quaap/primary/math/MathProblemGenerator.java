package com.quaap.primary.math;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Shared offline arithmetic question generator for Custom Drill, Timed Sprint, and A4 PDF Worksheets.
 */
public final class MathProblemGenerator {

    public enum OpType {
        ADD, SUB, MUL, DIV, BLANK, COMPARE
    }

    public static class Question {
        public final String prompt;
        public final String worksheetText;
        public final String answer;
        public final boolean isCompare;
        public final List<String> choices;

        public Question(String prompt, String worksheetText, String answer, boolean isCompare, List<String> choices) {
            this.prompt = prompt;
            this.worksheetText = worksheetText;
            this.answer = answer;
            this.isCompare = isCompare;
            this.choices = choices;
        }
    }

    private MathProblemGenerator() {
    }

    public static List<Question> generateBatch(List<OpType> ops, int maxNum, boolean allowNegatives, int count) {
        Random rnd = new Random();
        List<OpType> activeOps = (ops == null || ops.isEmpty())
                ? Collections.singletonList(OpType.ADD)
                : ops;
        List<Question> out = new ArrayList<>(count);
        Set<String> seen = new LinkedHashSet<>();

        for (int i = 0; i < count; i++) {
            Question q = null;
            for (int tries = 0; tries < 25; tries++) {
                OpType op = activeOps.get(rnd.nextInt(activeOps.size()));
                Question cand = generateOne(rnd, op, maxNum, allowNegatives);
                q = cand;
                if (seen.add(cand.prompt)) {
                    break;
                }
            }
            if (q != null) {
                out.add(q);
            }
        }
        return out;
    }

    public static Question generateOne(Random rnd, OpType op, int maxNum, boolean allowNegatives) {
        int max = Math.max(5, maxNum);
        int mulCap = Math.min(12, Math.max(5, max / 2));

        switch (op) {
            case ADD: {
                int a = randRange(rnd, allowNegatives ? -max : 1, max);
                int b = randRange(rnd, allowNegatives ? -max : 1, max);
                int ans = a + b;
                String expr = fmtSigned(a) + " + " + fmtSigned(b);
                return new Question(expr + " = ?", expr + " = ____", String.valueOf(ans), false,
                        buildIntChoices(rnd, ans, allowNegatives));
            }
            case SUB: {
                int a = randRange(rnd, allowNegatives ? -max : 1, max);
                int b = randRange(rnd, allowNegatives ? -max : 1, max);
                if (!allowNegatives && a < b) {
                    int t = a;
                    a = b;
                    b = t;
                }
                int ans = a - b;
                String expr = fmtSigned(a) + " − " + fmtSigned(b);
                return new Question(expr + " = ?", expr + " = ____", String.valueOf(ans), false,
                        buildIntChoices(rnd, ans, allowNegatives));
            }
            case MUL: {
                int a = randRange(rnd, allowNegatives ? -mulCap : 2, mulCap);
                int b = randRange(rnd, allowNegatives ? -mulCap : 2, mulCap);
                if (a == 0) a = 2;
                if (b == 0) b = 3;
                int ans = a * b;
                String expr = fmtSigned(a) + " × " + fmtSigned(b);
                return new Question(expr + " = ?", expr + " = ____", String.valueOf(ans), false,
                        buildIntChoices(rnd, ans, allowNegatives));
            }
            case DIV: {
                int divisor = randRange(rnd, 2, mulCap);
                int quotient = randRange(rnd, allowNegatives ? -mulCap : 1, mulCap);
                if (allowNegatives && rnd.nextBoolean()) {
                    divisor = -divisor;
                }
                int dividend = divisor * quotient;
                String expr = fmtSigned(dividend) + " ÷ " + fmtSigned(divisor);
                return new Question(expr + " = ?", expr + " = ____", String.valueOf(quotient), false,
                        buildIntChoices(rnd, quotient, allowNegatives));
            }
            case BLANK: {
                int a = randRange(rnd, 1, Math.max(4, max / 2));
                int b = randRange(rnd, 1, Math.max(4, max / 2));
                int sum = a + b;
                boolean hideFirst = rnd.nextBoolean();
                String expr = hideFirst
                        ? ("( ) + " + b + " = " + sum)
                        : (a + " + ( ) = " + sum);
                int ans = hideFirst ? a : b;
                return new Question(expr, expr, String.valueOf(ans), false,
                        buildIntChoices(rnd, ans, false));
            }
            case COMPARE:
            default: {
                int a = randRange(rnd, allowNegatives ? -max : 1, max);
                int b = randRange(rnd, allowNegatives ? -max : 1, max);
                int leftVal = a + b;
                String leftExpr = fmtSigned(a) + " + " + fmtSigned(b);
                int rightVal = rnd.nextInt(4) == 0 ? leftVal : (leftVal + randRange(rnd, -6, 6));
                String rightExpr = String.valueOf(rightVal);
                String ans = leftVal < rightVal ? "<" : (leftVal > rightVal ? ">" : "=");
                List<String> ops = new ArrayList<>();
                ops.add("<");
                ops.add("=");
                ops.add(">");
                return new Question(leftExpr + " ○ " + rightExpr, leftExpr + " ( ) " + rightExpr, ans, true, ops);
            }
        }
    }

    private static String fmtSigned(int v) {
        return v < 0 ? ("(" + v + ")") : String.valueOf(v);
    }

    private static int randRange(Random rnd, int low, int high) {
        if (high <= low) return low;
        return low + rnd.nextInt(high - low + 1);
    }

    private static List<String> buildIntChoices(Random rnd, int ans, boolean allowNegatives) {
        Set<Integer> set = new LinkedHashSet<>();
        set.add(ans);
        int spread = Math.max(4, Math.abs(ans) / 5);
        for (int i = 0; i < 60 && set.size() < 4; i++) {
            int cand = ans + randRange(rnd, -spread, spread);
            if (allowNegatives || cand >= 0) {
                set.add(cand);
            }
        }
        int step = 1;
        while (set.size() < 4) {
            set.add(ans + step++);
        }
        List<String> out = new ArrayList<>();
        for (int v : set) {
            out.add(String.valueOf(v));
        }
        Collections.shuffle(out, rnd);
        return out;
    }
}
