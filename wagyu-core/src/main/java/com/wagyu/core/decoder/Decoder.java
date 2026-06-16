package com.wagyu.core.decoder;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Decoder {

    private Decoder() {}

    public static String base64Encode(String input) {
        return Base64.getEncoder().encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }

    public static String base64Decode(String input) {
        return new String(Base64.getDecoder().decode(input), StandardCharsets.UTF_8);
    }

    public static String base64UrlEncode(String input) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(input.getBytes(StandardCharsets.UTF_8));
    }

    public static String base64UrlDecode(String input) {
        return new String(Base64.getUrlDecoder().decode(input), StandardCharsets.UTF_8);
    }

    public static String urlEncode(String input) {
        try {
            return java.net.URLEncoder.encode(input, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String urlDecode(String input) {
        try {
            return java.net.URLDecoder.decode(input, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String htmlEntityEncode(String input) {
        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            switch (c) {
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '&' -> sb.append("&amp;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> {
                    if (c > 127) {
                        sb.append("&#").append((int) c).append(";");
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String htmlEntityDecode(String input) {
        String result = input;
        result = result.replace("&lt;", "<");
        result = result.replace("&gt;", ">");
        result = result.replace("&amp;", "&");
        result = result.replace("&quot;", "\"");
        result = result.replace("&#39;", "'");

        java.util.regex.Matcher decimalMatcher = java.util.regex.Pattern.compile("&#(\\d+);").matcher(result);
        StringBuilder sb = new StringBuilder();
        while (decimalMatcher.find()) {
            decimalMatcher.appendReplacement(sb, String.valueOf((char) Integer.parseInt(decimalMatcher.group(1))));
        }
        decimalMatcher.appendTail(sb);
        result = sb.toString();

        java.util.regex.Matcher hexMatcher = java.util.regex.Pattern.compile("&#x([0-9a-fA-F]+);").matcher(result);
        sb = new StringBuilder();
        while (hexMatcher.find()) {
            hexMatcher.appendReplacement(sb, String.valueOf((char) Integer.parseInt(hexMatcher.group(1), 16)));
        }
        hexMatcher.appendTail(sb);
        return sb.toString();
    }

    public static String hexEncode(String input) {
        StringBuilder sb = new StringBuilder();
        for (byte b : input.getBytes(StandardCharsets.UTF_8)) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public static String hexDecode(String input) {
        int len = input.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(input.charAt(i), 16) << 4)
                    + Character.digit(input.charAt(i + 1), 16));
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    public static String octalEncode(String input) {
        StringBuilder sb = new StringBuilder();
        for (byte b : input.getBytes(StandardCharsets.UTF_8)) {
            sb.append(String.format("\\%03o", b & 0xFF));
        }
        return sb.toString();
    }

    public static String binaryEncode(String input) {
        StringBuilder sb = new StringBuilder();
        for (byte b : input.getBytes(StandardCharsets.UTF_8)) {
            sb.append(String.format("%8s", Integer.toBinaryString(b & 0xFF)).replace(' ', '0')).append(" ");
        }
        return sb.toString().trim();
    }

    public static String md5Hash(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String sha1Hash(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String sha256Hash(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public enum Encoding {
        BASE64, BASE64_URL, URL, HTML_ENTITY, HEX, OCTAL, BINARY, MD5, SHA1, SHA256
    }

    public static String encode(String input, Encoding type) {
        return switch (type) {
            case BASE64 -> base64Encode(input);
            case BASE64_URL -> base64UrlEncode(input);
            case URL -> urlEncode(input);
            case HTML_ENTITY -> htmlEntityEncode(input);
            case HEX -> hexEncode(input);
            case OCTAL -> octalEncode(input);
            case BINARY -> binaryEncode(input);
            case MD5 -> md5Hash(input);
            case SHA1 -> sha1Hash(input);
            case SHA256 -> sha256Hash(input);
        };
    }

    public static String decode(String input, Encoding type) {
        return switch (type) {
            case BASE64 -> base64Decode(input);
            case BASE64_URL -> base64UrlDecode(input);
            case URL -> urlDecode(input);
            case HTML_ENTITY -> htmlEntityDecode(input);
            case HEX -> hexDecode(input);
            default -> throw new IllegalArgumentException("Cannot decode: " + type);
        };
    }
}
