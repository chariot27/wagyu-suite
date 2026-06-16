package com.wagyu.scanner.checks;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;

import java.util.regex.Pattern;

public class PathTraversalCheck implements VulnerabilityCheck {

    private static final Pattern[] TRAVERSAL_PATTERNS = {
            Pattern.compile("root:", Pattern.CASE_INSENSITIVE),
            Pattern.compile("daemon:", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\[boot loader\\]", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\[fonts\\]", Pattern.CASE_INSENSITIVE),
            Pattern.compile("C:\\\\Windows", Pattern.CASE_INSENSITIVE),
            Pattern.compile("/etc/passwd", Pattern.CASE_INSENSITIVE),
            Pattern.compile("/etc/shadow", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\[extensions\\]", Pattern.CASE_INSENSITIVE),
    };

    private static final String[] TRAVERSAL_PAYLOADS = {
            "../../../etc/passwd",
            "..\\..\\..\\windows\\win.ini",
            "....//....//....//etc/passwd",
            "%2e%2e%2f%2e%2e%2f%2e%2e%2fetc%2fpasswd",
            "..%252f..%252f..%252fetc/passwd",
            "..%c0%af..%c0%af..%c0%afetc/passwd",
    };

    @Override
    public String getName() { return "Path Traversal"; }

    @Override
    public String getSeverity() { return "HIGH"; }

    @Override
    public String getDescription() { return "Application may be vulnerable to path traversal attacks"; }

    @Override
    public String getRemediation() { return "Validate and sanitize file paths, use chroot jails, restrict file system access"; }

    @Override
    public CheckResult check(HttpRequest request, HttpResponse response) {
        if (response == null || response.getBodyAsString() == null) return CheckResult.notFound();

        String body = response.getBodyAsString();

        if (request.getMethod().getUri() != null) {
            String uri = request.getMethod().getUri();
            for (String payload : TRAVERSAL_PAYLOADS) {
                if (uri.contains(payload)) {
                    for (Pattern pattern : TRAVERSAL_PATTERNS) {
                        if (pattern.matcher(body).find()) {
                            return CheckResult.found(
                                    "Traversal payload reflected sensitive file content",
                                    "CRITICAL",
                                    "Path traversal confirmed via: " + payload
                            );
                        }
                    }
                }
            }
        }

        for (Pattern pattern : TRAVERSAL_PATTERNS) {
            if (pattern.matcher(body).find() && request.getMethod().getUri() != null &&
                    request.getMethod().getUri().contains("..")) {
                return CheckResult.found(
                        pattern.pattern(),
                        "HIGH",
                        "Sensitive file content detected in response"
                );
            }
        }

        return CheckResult.notFound();
    }

    public String[] getPayloads() {
        return TRAVERSAL_PAYLOADS.clone();
    }
}
