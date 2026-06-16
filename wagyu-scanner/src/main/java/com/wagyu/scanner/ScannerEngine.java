package com.wagyu.scanner;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.scanner.checks.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class ScannerEngine {
    private static final Logger logger = LoggerFactory.getLogger(ScannerEngine.class);

    private final Executor scannerExecutor;
    private final List<VulnerabilityCheck> checks = new CopyOnWriteArrayList<>();
    private volatile boolean scanning = false;

    public ScannerEngine(@org.springframework.beans.factory.annotation.Qualifier("scannerExecutor") Executor scannerExecutor) {
        this.scannerExecutor = scannerExecutor;
        checks.add(new SqlInjectionCheck());
        checks.add(new XssCheck());
        checks.add(new PathTraversalCheck());
        checks.add(new CommandInjectionCheck());
    }

    public void addCheck(VulnerabilityCheck check) {
        checks.add(check);
        logger.info("Added vulnerability check: {}", check.getName());
    }

    public CompletableFuture<ScanResult> scan(HttpRequest request, HttpResponse response) {
        return CompletableFuture.supplyAsync(() -> {
            scanning = true;
            List<VulnerabilityCheck.CheckResult> findings = new ArrayList<>();
            AtomicInteger checked = new AtomicInteger(0);

            for (VulnerabilityCheck check : checks) {
                if (!scanning) break;
                try {
                    VulnerabilityCheck.CheckResult result = check.check(request, response);
                    if (result.found()) {
                        findings.add(result);
                        logger.warn("Vulnerability found: {} - {}", check.getName(), result.evidence());
                    }
                    checked.incrementAndGet();
                } catch (Exception e) {
                    logger.error("Error running check: {}", check.getName(), e);
                }
            }

            scanning = false;
            return new ScanResult(request.getMethod().getUri(), findings, checked.get());
        }, scannerExecutor);
    }

    public void stopScan() {
        this.scanning = false;
        logger.info("Scan stopped");
    }

    public boolean isScanning() { return scanning; }
    public List<VulnerabilityCheck> getChecks() { return new ArrayList<>(checks); }

    public record ScanResult(String targetUrl, List<VulnerabilityCheck.CheckResult> findings, int checksPerformed) {
        public int getVulnerabilityCount() { return findings.size(); }
        public boolean hasVulnerabilities() { return !findings.isEmpty(); }
    }
}
