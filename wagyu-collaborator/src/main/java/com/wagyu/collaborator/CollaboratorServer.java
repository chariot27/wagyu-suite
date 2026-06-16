package com.wagyu.collaborator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

@Component
public class CollaboratorServer {
    private static final Logger logger = LoggerFactory.getLogger(CollaboratorServer.class);

    private final Executor executor;
    private DnsServer dnsServer;
    private HttpServer httpServer;
    private final List<Interaction> interactions = new CopyOnWriteArrayList<>();
    private final Map<String, String> pendingTokens = new ConcurrentHashMap<>();
    private volatile boolean running = false;
    private int dnsPort = 5399;
    private int httpPort = 8888;

    public CollaboratorServer(@org.springframework.beans.factory.annotation.Qualifier("collaboratorExecutor") Executor executor) {
        this.executor = executor;
    }

    public void start() throws Exception {
        running = true;
        dnsServer = new DnsServer(dnsPort, this);
        httpServer = new HttpServer(httpPort, this);

        CompletableFuture.runAsync(dnsServer::start, executor);
        CompletableFuture.runAsync(httpServer::start, executor);

        logger.info("Collaborator server started (DNS:{}, HTTP:{})", dnsPort, httpPort);
    }

    public void stop() {
        running = false;
        if (dnsServer != null) dnsServer.stop();
        if (httpServer != null) httpServer.stop();
        logger.info("Collaborator server stopped");
    }

    public String generatePayload() {
        String token = UUID.randomUUID().toString().substring(0, 16);
        String subdomain = token + ".wagyu-collab.local";
        pendingTokens.put(token, subdomain);
        return subdomain;
    }

    public void registerInteraction(String sourceIp, String type, String data) {
        Interaction interaction = new Interaction(
                UUID.randomUUID().toString(),
                sourceIp,
                type,
                data,
                Instant.now()
        );
        interactions.add(interaction);
        logger.info("Interaction received: {} from {} - {}", type, sourceIp, data);
    }

    public List<Interaction> getInteractions() { return new ArrayList<>(interactions); }
    public List<Interaction> getInteractionsForToken(String token) {
        return interactions.stream()
                .filter(i -> i.data().contains(token))
                .toList();
    }
    public void clearInteractions() { interactions.clear(); }
    public boolean isRunning() { return running; }
    public void setDnsPort(int port) { this.dnsPort = port; }
    public void setHttpPort(int port) { this.httpPort = port; }

    public record Interaction(String id, String sourceIp, String type, String data, Instant timestamp) {}

    static class DnsServer {
        private final int port;
        private final CollaboratorServer collaborator;
        private DatagramSocket socket;

        DnsServer(int port, CollaboratorServer collaborator) {
            this.port = port;
            this.collaborator = collaborator;
        }

        void start() {
            try {
                socket = new DatagramSocket(port);
                byte[] buffer = new byte[512];

                while (collaborator.running) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);

                    byte[] data = Arrays.copyOf(packet.getData(), packet.getLength());
                    String queryName = parseDnsQueryName(data);

                    collaborator.registerInteraction(
                            packet.getAddress().getHostAddress(),
                            "DNS",
                            queryName
                    );

                    byte[] response = createDnsResponse(data, packet.getAddress());
                    DatagramPacket responsePacket = new DatagramPacket(
                            response, response.length, packet.getAddress(), packet.getPort()
                    );
                    socket.send(responsePacket);
                }
            } catch (Exception e) {
                if (collaborator.running) logger.error("DNS server error", e);
            }
        }

        void stop() {
            if (socket != null && !socket.isClosed()) socket.close();
        }

        private String parseDnsQueryName(byte[] data) {
            StringBuilder name = new StringBuilder();
            int i = 12;
            while (i < data.length && data[i] != 0) {
                int len = data[i] & 0xFF;
                if (len > 0) {
                    if (name.length() > 0) name.append(".");
                    for (int j = 1; j <= len && i + j < data.length; j++) {
                        name.append((char) (data[i + j] & 0xFF));
                    }
                }
                i += len + 1;
            }
            return name.toString();
        }

        private byte[] createDnsResponse(byte[] query, InetAddress clientAddr) {
            byte[] response = new byte[query.length + 16];
            System.arraycopy(query, 0, response, 0, query.length);

            response[2] = (byte) 0x81;
            response[3] = (byte) 0x80;
            response[6] = 0;
            response[7] = 1;
            response[10] = 0;
            response[11] = 1;

            int offset = query.length;
            response[offset] = (byte) 0xC0;
            response[offset + 1] = 12;
            response[offset + 2] = 0;
            response[offset + 3] = 1;
            response[offset + 4] = 0;
            response[offset + 5] = 1;
            response[offset + 6] = 0;
            response[offset + 7] = 0;
            response[offset + 8] = 0;
            response[offset + 9] = 30;
            response[offset + 10] = 0;
            response[offset + 11] = 4;
            byte[] addr = clientAddr.getAddress();
            System.arraycopy(addr, 0, response, offset + 12, 4);

            return response;
        }
    }

    static class HttpServer {
        private final int port;
        private final CollaboratorServer collaborator;
        private com.sun.net.httpserver.HttpServer server;

        HttpServer(int port, CollaboratorServer collaborator) {
            this.port = port;
            this.collaborator = collaborator;
        }

        void start() {
            try {
                server = com.sun.net.httpserver.HttpServer.create(new InetSocketAddress(port), 0);
                server.createContext("/", exchange -> {
                    String remoteAddr = exchange.getRemoteAddress().getAddress().getHostAddress();
                    String requestLine = exchange.getRequestMethod() + " " + exchange.getRequestURI() + " HTTP/1.1";

                    collaborator.registerInteraction(remoteAddr, "HTTP", requestLine);

                    byte[] response = "Wagyu Collaborator".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "text/plain");
                    exchange.sendResponseHeaders(200, response.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(response);
                    }
                });
                server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(5));
                server.start();
                logger.info("Collaborator HTTP server started on port {}", port);
            } catch (Exception e) {
                logger.error("HTTP server error", e);
            }
        }

        void stop() {
            if (server != null) server.stop(0);
        }
    }
}
