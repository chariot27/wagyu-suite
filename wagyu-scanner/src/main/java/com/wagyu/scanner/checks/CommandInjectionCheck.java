package com.wagyu.scanner.checks;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;

import java.util.regex.Pattern;

public class CommandInjectionCheck implements VulnerabilityCheck {

    private static final Pattern[] CMD_PATTERNS = {
            Pattern.compile("uid=\\d+\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("gid=\\d+\\(", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Linux.*\\d+\\.\\d+\\.\\d+", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Windows.*\\d+\\.\\d+", Pattern.CASE_INSENSITIVE),
            Pattern.compile("bin/bash", Pattern.CASE_INSENSITIVE),
            Pattern.compile("bin/sh", Pattern.CASE_INSENSITIVE),
            Pattern.compile("cmd\\.exe", Pattern.CASE_INSENSITIVE),
            Pattern.compile("/bin/", Pattern.CASE_INSENSITIVE),
    };

    private static final String[] CMD_PAYLOADS = {
            "; id",
            "| id",
            "|| id",
            "& id",
            "&& id",
            "`id`",
            "$(id)",
            "; cat /etc/passwd",
            "| cat /etc/passwd",
            "; type C:\\Windows\\win.ini",
    };

    @Override
    public String getName() { return "Command Injection"; }

    @Override
    public String getSeverity() { return "CRITICAL"; }

    @Override
    public String getDescription() { return "Application may be vulnerable to command injection attacks"; }

    @Override
    public String getRemediation() { return "Avoid OS commands, use parameterized APIs, validate input"; }

    @Override
    public CheckResult check(HttpRequest request, HttpResponse response) {
        if (response == null || response.getBodyAsString() == null) return CheckResult.notFound();

        String body = response.getBodyAsString();

        for (Pattern pattern : CMD_PATTERNS) {
            if (pattern.matcher(body).find()) {
                if (request.getBodyAsString() != null) {
                    for (String payload : CMD_PAYLOADS) {
                        if (request.getBodyAsString().contains(payload.replace("; ", "").replace("| ", ""))) {
                            return CheckResult.found(
                                    pattern.pattern(),
                                    "CRITICAL",
                                    "Command injection confirmed via: " + payload
                            );
                        }
                    }
                }
                return CheckResult.found(
                        pattern.pattern(),
                        "HIGH",
                        "OS command output detected in response"
                );
            }
        }

        return CheckResult.notFound();
    }

    public String[] getPayloads() {
        return CMD_PAYLOADS.clone();
    }
}
