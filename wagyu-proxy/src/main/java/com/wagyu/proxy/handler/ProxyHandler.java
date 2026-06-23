package com.wagyu.proxy.handler;

import com.wagyu.core.model.HttpHeader;
import com.wagyu.core.model.HttpMethod;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.proxy.intercept.InterceptManager;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.handler.codec.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Handles incoming HTTP requests from the browser:
 * <ol>
 *   <li>Converts Netty request to Wagyu model.</li>
 *   <li>Consults the {@link InterceptManager} for FORWARD / INTERCEPT / DROP.</li>
 *   <li>If FORWARD: actually forwards the request to the target server via
 *       {@link HttpURLConnection} and relays the response back.</li>
 *   <li>If INTERCEPT: parks the transaction in the intercept queue and sends a
 *       "pending" response to the browser (the UI can then forward/drop).</li>
 *   <li>If DROP: closes the connection silently.</li>
 * </ol>
 */
public class ProxyHandler extends SimpleChannelInboundHandler<FullHttpRequest> {
    private static final Logger logger = LoggerFactory.getLogger(ProxyHandler.class);

    private static final Set<String> HOP_BY_HOP_HEADERS = Set.of(
            "connection", "proxy-connection", "keep-alive",
            "proxy-authenticate", "proxy-authorization",
            "te", "trailers", "transfer-encoding", "upgrade"
    );

    private final ProxyServer proxyServer;
    private final Executor proxyExecutor;

    public ProxyHandler(ProxyServer proxyServer, Executor proxyExecutor) {
        this.proxyServer = proxyServer;
        this.proxyExecutor = proxyExecutor;
    }

    // ── Main entry point ─────────────────────────────────────
    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest nettyRequest) {
        if (io.netty.handler.codec.http.HttpMethod.CONNECT.equals(nettyRequest.method())) {
            handleConnect(ctx, nettyRequest);
            return;
        }

        String hostHeader = nettyRequest.headers().get("Host");
        if (nettyRequest.uri().endsWith("/wagyu-ca.pem") || (hostHeader != null && hostHeader.startsWith("wagyu"))) {
            serveCertificate(ctx);
            return;
        }

        com.wagyu.core.model.HttpRequest request = convertRequest(nettyRequest);
        ProxyTransaction transaction = new ProxyTransaction(request);

        InterceptManager.Decision decision = proxyServer.getInterceptManager().decide(transaction);

        switch (decision) {
            case FORWARD -> {
                proxyServer.notifyTransaction(transaction);
                forwardToTarget(ctx, transaction);
            }
            case INTERCEPT -> {
                Runnable onForward = () -> forwardToTarget(ctx, transaction);
                Runnable onDrop = ctx::close;
                proxyServer.getInterceptManager().interceptRequestAsync(transaction, onForward, onDrop);
                proxyServer.notifyTransaction(transaction);
            }
            case DROP -> ctx.close();
        }
    }

    private void handleConnect(ChannelHandlerContext ctx, FullHttpRequest request) {
        String hostPort = request.uri();
        String host = hostPort.split(":")[0];
        
        // Respond with 200 Connection Established
        io.netty.handler.codec.http.FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, HttpResponseStatus.OK);
        ctx.writeAndFlush(response).addListener(future -> {
            if (future.isSuccess()) {
                try {
                    java.security.KeyStore ks = proxyServer.getCertificateManager().createKeyStoreForHost(host);
                    javax.net.ssl.KeyManagerFactory kmf = javax.net.ssl.KeyManagerFactory.getInstance(javax.net.ssl.KeyManagerFactory.getDefaultAlgorithm());
                    kmf.init(ks, "".toCharArray());
                    javax.net.ssl.SSLContext sslCtx = javax.net.ssl.SSLContext.getInstance("TLS");
                    sslCtx.init(kmf.getKeyManagers(), null, new java.security.SecureRandom());
                    javax.net.ssl.SSLEngine engine = sslCtx.createSSLEngine();
                    engine.setUseClientMode(false);
                    ctx.pipeline().addFirst("ssl", new io.netty.handler.ssl.SslHandler(engine));
                } catch (Exception e) {
                    logger.error("Failed to generate/inject SSL for {}", host, e);
                    ctx.close();
                }
            } else {
                ctx.close();
            }
        });
    }

    // ── Convert Netty → Wagyu model ──────────────────────────
    private com.wagyu.core.model.HttpRequest convertRequest(FullHttpRequest nr) {
        List<HttpHeader> headers = new ArrayList<>();
        nr.headers().forEach(e -> headers.add(HttpHeader.parse(e.getKey() + ": " + e.getValue())));

        byte[] body = null;
        if (nr.content().isReadable()) {
            body = new byte[nr.content().readableBytes()];
            nr.content().readBytes(body);
        }

        String rawLine = nr.method().name() + " " + nr.uri() + " HTTP/1.1";
        return com.wagyu.core.model.HttpRequest.builder()
                .id(UUID.randomUUID().toString())
                .method(HttpMethod.parse(rawLine))
                .headers(headers)
                .body(body)
                .timestamp(Instant.now())
                .build();
    }

    // ── Real HTTP forwarding via HttpURLConnection (uses thread pool) ────
    private void forwardToTarget(ChannelHandlerContext ctx, ProxyTransaction transaction) {
        String uri = transaction.getRequest().getMethod().getUri();
        if (uri == null || uri.isBlank()) {
            sendError(ctx, HttpResponseStatus.BAD_REQUEST, "Missing URI");
            return;
        }

        CompletableFuture.runAsync(() -> {
            try {
                // Build target URL (reconstruct scheme+host if the proxy receives a path-only URI)
                URL targetUrl = resolveUrl(ctx, uri, transaction.getRequest().getHeaders());
                logger.info("Forwarding {} {} → {}", transaction.getRequest().getMethod().getName(),
                        uri, targetUrl);

                HttpURLConnection conn = (HttpURLConnection) targetUrl.openConnection(proxyServer.getUpstreamProxyManager().getProxy());
                conn.setRequestMethod(transaction.getRequest().getMethod().getName());
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(30_000);
                conn.setInstanceFollowRedirects(false);

                // Copy request headers (skip hop-by-hop)
                if (transaction.getRequest().getHeaders() != null) {
                    for (HttpHeader h : transaction.getRequest().getHeaders()) {
                        if (!HOP_BY_HOP_HEADERS.contains(h.getName().toLowerCase())) {
                            conn.addRequestProperty(h.getName(), h.getValue());
                        }
                    }
                }

                // Send body
                if (transaction.getRequest().getBody() != null
                        && transaction.getRequest().getBody().length > 0) {
                    conn.setDoOutput(true);
                    conn.getOutputStream().write(transaction.getRequest().getBody());
                    conn.getOutputStream().flush();
                }

                // Read response
                long startMs = System.currentTimeMillis();
                int statusCode = conn.getResponseCode();
                InputStream is = statusCode >= 400 ? conn.getErrorStream() : conn.getInputStream();
                byte[] responseBody = (is != null) ? is.readAllBytes() : new byte[0];
                long elapsed = System.currentTimeMillis() - startMs;

                // Convert response headers
                List<HttpHeader> respHeaders = new ArrayList<>();
                conn.getHeaderFields().forEach((name, values) -> {
                    if (name != null) {
                        for (String value : values) {
                            respHeaders.add(HttpHeader.parse(name + ": " + value));
                        }
                    }
                });

                // Store response in transaction
                HttpResponse wagResponse = HttpResponse.builder()
                        .statusCode(statusCode)
                        .headers(respHeaders)
                        .body(responseBody)
                        .responseTimeMs(elapsed)
                        .build();
                transaction.setResponse(wagResponse);

                // Build Netty response
                byte[] bodyToSend = responseBody;
                FullHttpResponse nettyResponse = new DefaultFullHttpResponse(
                        io.netty.handler.codec.http.HttpVersion.HTTP_1_1,
                        HttpResponseStatus.valueOf(statusCode),
                        Unpooled.copiedBuffer(bodyToSend)
                );

                // Copy response headers to Netty
                for (HttpHeader h : respHeaders) {
                    if (!HOP_BY_HOP_HEADERS.contains(h.getName().toLowerCase())) {
                        nettyResponse.headers().add(h.getName(), h.getValue());
                    }
                }
                nettyResponse.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, bodyToSend.length);
                nettyResponse.headers().set(HttpHeaderNames.CONNECTION, "close");

                ctx.writeAndFlush(nettyResponse).addListener(ChannelFutureListener.CLOSE);
                logger.info("Response {} relayed ({} bytes, {} ms)", statusCode, bodyToSend.length, elapsed);

            } catch (Exception ex) {
                logger.error("Forward error for {}: {}", uri, ex.getMessage());
                sendError(ctx, HttpResponseStatus.BAD_GATEWAY,
                        "Wagyu Proxy: " + ex.getMessage());
            }
        }, proxyExecutor);
    }

    /** Try to build a full URL; handle absolute URIs, CONNECT tunnels, path-only. */
    private URL resolveUrl(ChannelHandlerContext ctx, String uri, List<HttpHeader> headers) throws Exception {
        if (uri.startsWith("http://") || uri.startsWith("https://")) {
            return new URI(uri).toURL();
        }
        // Extract host from Host header
        String host = (headers == null) ? null : headers.stream()
                .filter(h -> "host".equalsIgnoreCase(h.getName()))
                .map(HttpHeader::getValue)
                .findFirst().orElse(null);

        boolean isHttps = ctx.pipeline().get(io.netty.handler.ssl.SslHandler.class) != null;
        String scheme = isHttps ? "https://" : "http://";

        if (host != null) {
            return new URI(scheme + host + uri).toURL();
        }
        return new URI(uri).toURL();
    }

    private void sendError(ChannelHandlerContext ctx, HttpResponseStatus status, String msg) {
        byte[] body = msg.getBytes(StandardCharsets.UTF_8);
        FullHttpResponse response = new DefaultFullHttpResponse(
                io.netty.handler.codec.http.HttpVersion.HTTP_1_1, status,
                Unpooled.copiedBuffer(body)
        );
        response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, body.length);
        response.headers().set(HttpHeaderNames.CONTENT_TYPE, "text/plain");
        response.headers().set(HttpHeaderNames.CONNECTION, "close");
        ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
    }

    private void serveCertificate(ChannelHandlerContext ctx) {
        try {
            java.nio.file.Path certPath = java.nio.file.Path.of(System.getProperty("user.home"), ".wagyu", "wagyu-ca-cert.pem");
            if (!java.nio.file.Files.exists(certPath)) {
                sendError(ctx, HttpResponseStatus.NOT_FOUND, "Certificate not found");
                return;
            }
            byte[] certBytes = java.nio.file.Files.readAllBytes(certPath);
            FullHttpResponse response = new DefaultFullHttpResponse(
                    io.netty.handler.codec.http.HttpVersion.HTTP_1_1, HttpResponseStatus.OK,
                    Unpooled.copiedBuffer(certBytes)
            );
            response.headers().set(HttpHeaderNames.CONTENT_TYPE, "application/x-x509-ca-cert");
            response.headers().set(HttpHeaderNames.CONTENT_DISPOSITION, "attachment; filename=\"wagyu-ca-cert.pem\"");
            response.headers().setInt(HttpHeaderNames.CONTENT_LENGTH, certBytes.length);
            response.headers().set(HttpHeaderNames.CONNECTION, "close");
            ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
        } catch (Exception e) {
            logger.error("Failed to serve certificate", e);
            sendError(ctx, HttpResponseStatus.INTERNAL_SERVER_ERROR, "Failed to read certificate");
        }
    }

    // ── Exception handler ────────────────────────────────────
    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("ProxyHandler error", cause);
        ctx.close();
    }
}
