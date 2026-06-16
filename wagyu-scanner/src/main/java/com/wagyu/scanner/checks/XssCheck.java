package com.wagyu.scanner.checks;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;

import java.util.regex.Pattern;

public class XssCheck implements VulnerabilityCheck {

    private static final Pattern[] XSS_PATTERNS = {
            Pattern.compile("<script[^>]*>", Pattern.CASE_INSENSITIVE),
            Pattern.compile("javascript:", Pattern.CASE_INSENSITIVE),
            Pattern.compile("on\\w+\\s*=", Pattern.CASE_INSENSITIVE),
            Pattern.compile("eval\\s*\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("expression\\s*\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("alert\\s*\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("document\\.cookie", Pattern.CASE_INSENSITIVE),
            Pattern.compile("document\\.write", Pattern.CASE_INSENSITIVE),
            Pattern.compile("window\\.location", Pattern.CASE_INSENSITIVE),
    };

    private static final String[] XSS_PAYLOADS = {
            "<script>alert(1)</script>",
            "<img src=x onerror=alert(1)>",
            "<svg onload=alert(1)>",
            "'-alert(1)-'",
            "\"><script>alert(1)</script>",
            "javascript:alert(1)",
            "<body onload=alert(1)>",
            "<iframe src=\"javascript:alert(1)\">",
    };

    @Override
    public String getName() { return "Cross-Site Scripting (XSS)"; }

    @Override
    public String getSeverity() { return "MEDIUM"; }

    @Override
    public String getDescription() { return "Application may be vulnerable to XSS attacks"; }

    @Override
    public String getRemediation() { return "Encode output, implement CSP, validate input"; }

    @Override
    public CheckResult check(HttpRequest request, HttpResponse response) {
        if (response == null || response.getBodyAsString() == null) return CheckResult.notFound();

        String body = response.getBodyAsString();

        if (request.getBodyAsString() != null) {
            String reqBody = request.getBodyAsString();
            for (String payload : XSS_PAYLOADS) {
                if (reqBody.contains(payload) && body.contains(payload)) {
                    return CheckResult.found(
                            "Reflected payload: " + payload,
                            "HIGH",
                            "User input reflected in response without encoding"
                    );
                }
            }
        }

        String contentType = response.getHeaderValue("Content-Type");
        if (contentType != null && !contentType.contains("text/html")) {
            return CheckResult.notFound();
        }

        if (response.getHeaderValue("X-XSS-Protection") == null) {
            return CheckResult.found(
                    "Missing X-XSS-Protection header",
                    "LOW",
                    "Browser XSS protection header not set"
            );
        }

        if (response.getHeaderValue("Content-Security-Policy") == null) {
            return CheckResult.found(
                    "Missing Content-Security-Policy header",
                    "LOW",
                    "No CSP header configured"
            );
        }

        return CheckResult.notFound();
    }

    public String[] getPayloads() {
        return XSS_PAYLOADS.clone();
    }
}
