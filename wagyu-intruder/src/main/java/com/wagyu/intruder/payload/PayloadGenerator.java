package com.wagyu.intruder.payload;

import java.util.ArrayList;
import java.util.List;

public class PayloadGenerator {

    public static List<String> generateNumbers(int start, int end, int step) {
        List<String> payloads = new ArrayList<>();
        for (int i = start; i <= end; i += step) {
            payloads.add(String.valueOf(i));
        }
        return payloads;
    }

    public static List<String> generateCharacters(String charset, int length) {
        List<String> payloads = new ArrayList<>();
        generateCombinations(charset, length, "", payloads);
        return payloads;
    }

    private static void generateCombinations(String charset, int length, String current, List<String> results) {
        if (current.length() == length) {
            results.add(current);
            return;
        }
        for (char c : charset.toCharArray()) {
            generateCombinations(charset, length, current + c, results);
        }
    }

    public static List<String> generateFromWordlist(String wordlistPath) {
        List<String> payloads = new ArrayList<>();
        try {
            java.nio.file.Files.lines(java.nio.file.Paths.get(wordlistPath))
                    .forEach(payloads::add);
        } catch (java.io.IOException e) {
            throw new RuntimeException("Failed to read wordlist: " + wordlistPath, e);
        }
        return payloads;
    }

    public static List<String> generateNullBytes(int count) {
        List<String> payloads = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append("%00");
            payloads.add(sb.toString());
        }
        return payloads;
    }

    public static List<String> generateUnicodeFuzz() {
        List<String> payloads = new ArrayList<>();
        payloads.add("\\u0000");
        payloads.add("\\u0001");
        payloads.add("\\u0002");
        payloads.add("\\u0003");
        payloads.add("\\u0004");
        payloads.add("\\u0005");
        payloads.add("\\u0006");
        payloads.add("\\u0007");
        payloads.add("\\u0008");
        payloads.add("\\u0009");
        payloads.add("\\u000A");
        payloads.add("\\u000B");
        payloads.add("\\u000C");
        payloads.add("\\u000D");
        payloads.add("\\u000E");
        payloads.add("\\u000F");
        return payloads;
    }
}
