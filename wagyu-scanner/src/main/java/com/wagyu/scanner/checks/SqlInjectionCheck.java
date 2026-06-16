package com.wagyu.scanner.checks;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;

import java.util.regex.Pattern;

public class SqlInjectionCheck implements VulnerabilityCheck {

    private static final Pattern[] SQL_ERROR_PATTERNS = {
            Pattern.compile("SQL syntax.*MySQL", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Warning.*mysql_", Pattern.CASE_INSENSITIVE),
            Pattern.compile("valid MySQL result", Pattern.CASE_INSENSITIVE),
            Pattern.compile("MySqlClient\\.", Pattern.CASE_INSENSITIVE),
            Pattern.compile("com\\.mysql\\.jdbc", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Oracle error", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Oracle.*Driver", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Warning.*oci_", Pattern.CASE_INSENSITIVE),
            Pattern.compile("quoted string not properly terminated", Pattern.CASE_INSENSITIVE),
            Pattern.compile("SQL error.*POS\\d+", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Error.*ODBC SQL Server", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Driver.*SQL[-_ ]Server", Pattern.CASE_INSENSITIVE),
            Pattern.compile("OLE DB.*SQL Server", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\[SQL Server\\]", Pattern.CASE_INSENSITIVE),
            Pattern.compile("PostgreSQL", Pattern.CASE_INSENSITIVE),
            Pattern.compile("PSQLException", Pattern.CASE_INSENSITIVE),
            Pattern.compile("ERROR:\\s+syntax error at or near", Pattern.CASE_INSENSITIVE),
            Pattern.compile("org\\.postgresql\\.util\\.PSQLException", Pattern.CASE_INSENSITIVE),
            Pattern.compile("SQLite3::", Pattern.CASE_INSENSITIVE),
            Pattern.compile("SQLITE_ERROR", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Warning.*sqlite_", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Warning.*SQLite3::", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Microsoft Access Driver", Pattern.CASE_INSENSITIVE),
            Pattern.compile("JET Database Engine", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Unclosed quotation mark after the character string", Pattern.CASE_INSENSITIVE),
            Pattern.compile("'\\s*8\\s*select.*from", Pattern.CASE_INSENSITIVE),
            Pattern.compile("Incorrect syntax near", Pattern.CASE_INSENSITIVE),
    };

    private static final String[] SQLI_PAYLOADS = {
            "' OR '1'='1",
            "' OR '1'='1' --",
            "' OR '1'='1' /*",
            "1' ORDER BY 1--",
            "1' ORDER BY 10--",
            "' UNION SELECT NULL--",
            "' UNION SELECT NULL,NULL--",
            "1; SELECT 1--",
            "WAITFOR DELAY '0:0:5'--",
            "' AND SLEEP(5)--",
            "' AND 1=CONVERT(int,(SELECT @@version))--",
    };

    @Override
    public String getName() { return "SQL Injection"; }

    @Override
    public String getSeverity() { return "HIGH"; }

    @Override
    public String getDescription() { return "Application may be vulnerable to SQL injection attacks"; }

    @Override
    public String getRemediation() { return "Use parameterized queries, stored procedures, and input validation"; }

    @Override
    public CheckResult check(HttpRequest request, HttpResponse response) {
        if (response == null || response.getBodyAsString() == null) return CheckResult.notFound();

        String body = response.getBodyAsString();
        for (Pattern pattern : SQL_ERROR_PATTERNS) {
            if (pattern.matcher(body).find()) {
                return CheckResult.found(
                        pattern.pattern(),
                        "HIGH",
                        "SQL error message detected in response body"
                );
            }
        }

        if (response.getHeaderValue("X-Powered-By") != null &&
                response.getHeaderValue("X-Powered-By").toLowerCase().contains("php") &&
                body.contains("mysql")) {
            return CheckResult.found(
                    "MySQL reference in PHP application",
                    "MEDIUM",
                    "Application exposes database technology information"
            );
        }

        return CheckResult.notFound();
    }

    public String[] getPayloads() {
        return SQLI_PAYLOADS.clone();
    }
}
