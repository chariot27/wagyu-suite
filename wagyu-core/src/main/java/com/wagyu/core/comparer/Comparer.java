package com.wagyu.core.comparer;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class Comparer {

    private Comparer() {}

    public static DiffResult diff(String left, String right) {
        String[] leftLines = left.split("\n", -1);
        String[] rightLines = right.split("\n", -1);
        List<DiffLine> lines = new ArrayList<>();

        int maxLen = Math.max(leftLines.length, rightLines.length);
        int leftPos = 0;
        int rightPos = 0;

        while (leftPos < leftLines.length || rightPos < rightLines.length) {
            if (leftPos < leftLines.length && rightPos < rightLines.length) {
                String l = leftLines[leftPos];
                String r = rightLines[rightPos];
                if (l.equals(r)) {
                    lines.add(new DiffLine(DiffType.EQUAL, leftPos + 1, rightPos + 1, l));
                } else {
                    lines.add(new DiffLine(DiffType.REMOVED, leftPos + 1, -1, l));
                    lines.add(new DiffLine(DiffType.ADDED, -1, rightPos + 1, r));
                }
                leftPos++;
                rightPos++;
            } else if (leftPos < leftLines.length) {
                lines.add(new DiffLine(DiffType.REMOVED, leftPos + 1, -1, leftLines[leftPos]));
                leftPos++;
            } else {
                lines.add(new DiffLine(DiffType.ADDED, -1, rightPos + 1, rightLines[rightPos]));
                rightPos++;
            }
        }

        long equalCount = lines.stream().filter(l -> l.type() == DiffType.EQUAL).count();
        long addedCount = lines.stream().filter(l -> l.type() == DiffType.ADDED).count();
        long removedCount = lines.stream().filter(l -> l.type() == DiffType.REMOVED).count();

        return new DiffResult(lines, (int) equalCount, (int) addedCount, (int) removedCount);
    }

    public static int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= s2.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        return dp[s1.length()][s2.length()];
    }

    public static double similarity(String s1, String s2) {
        int distance = levenshteinDistance(s1, s2);
        int maxLen = Math.max(s1.length(), s2.length());
        return maxLen == 0 ? 1.0 : 1.0 - ((double) distance / maxLen);
    }

    public enum DiffType { EQUAL, ADDED, REMOVED }

    public record DiffLine(DiffType type, int leftLine, int rightLine, String content) {}

    public record DiffResult(List<DiffLine> lines, int equalCount, int addedCount, int removedCount) {
        public String toUnifiedDiff() {
            StringBuilder sb = new StringBuilder();
            sb.append("--- left\n+++ right\n");
            for (DiffLine line : lines) {
                switch (line.type()) {
                    case EQUAL -> sb.append("  ").append(line.content());
                    case ADDED -> sb.append("+ ").append(line.content());
                    case REMOVED -> sb.append("- ").append(line.content());
                }
                sb.append("\n");
            }
            return sb.toString();
        }

        public boolean hasDifferences() {
            return addedCount > 0 || removedCount > 0;
        }
    }
}
