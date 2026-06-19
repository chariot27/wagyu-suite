package com.wagyu.repeater;

import com.wagyu.core.model.HttpHeader;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.core.model.ProxyTransaction;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.*;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.net.ssl.SSLException;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

@Component
public class RepeaterEngine {
    private static final Logger logger = LoggerFactory.getLogger(RepeaterEngine.class);
    private final Executor executor;
    private final EventLoopGroup group;

    public RepeaterEngine(@org.springframework.beans.factory.annotation.Qualifier("intruderExecutor") Executor executor) {
        this.executor = executor;
        this.group = new NioEventLoopGroup();
    }

    public CompletableFuture<ProxyTransaction> sendRequest(HttpRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                URI uri = URI.create(request.getMethod().getUri());
                String host = uri.getHost();
                int port = uri.getPort() != -1 ? uri.getPort() : ("https".equals(uri.getScheme()) ? 443 : 80);
                boolean useSsl = "https".equals(uri.getScheme());

                // Create a CompletableFuture that the handler will complete with the real response
                CompletableFuture<FullHttpResponse> responseFuture = new CompletableFuture<>();
                RepeaterClientHandler handler = new RepeaterClientHandler(responseFuture);

                Bootstrap bootstrap = new Bootstrap();
                bootstrap.group(group).channel(NioSocketChannel.class)
                        .handler(new ChannelInitializer<SocketChannel>() {
                            @Override
                            protected void initChannel(SocketChannel ch) {
                                ChannelPipeline p = ch.pipeline();
                                if (useSsl) {
                                    try {
                                        SslContext sslCtx = SslContextBuilder.forClient()
                                                .trustManager(io.netty.handler.ssl.util.InsecureTrustManagerFactory.INSTANCE)
                                                .build();
                                        p.addLast("ssl", sslCtx.newHandler(ch.alloc(), host, port));
                                    } catch (SSLException e) {
                                        throw new RuntimeException(e);
                                    }
                                }
                                p.addLast(new HttpClientCodec());
                                p.addLast(new HttpObjectAggregator(1048576)); // 1 MB max
                                p.addLast(handler);
                            }
                        });

                long startMs = System.currentTimeMillis();
                ChannelFuture connectFuture = bootstrap.connect(host, port).sync();
                Channel channel = connectFuture.channel();

                io.netty.handler.codec.http.HttpMethod method =
                        io.netty.handler.codec.http.HttpMethod.valueOf(request.getMethod().getName());
                String path = uri.getRawPath() != null ? uri.getRawPath() : "/";
                if (uri.getRawQuery() != null) path += "?" + uri.getRawQuery();

                FullHttpRequest nettyReq = new DefaultFullHttpRequest(
                        io.netty.handler.codec.http.HttpVersion.HTTP_1_1,
                        method, path,
                        request.getBody() != null ? Unpooled.wrappedBuffer(request.getBody()) : Unpooled.EMPTY_BUFFER
                );
                nettyReq.headers().set(HttpHeaderNames.HOST, host);
                nettyReq.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.CLOSE);
                if (request.getHeaders() != null) {
                    for (HttpHeader h : request.getHeaders()) {
                        nettyReq.headers().set(h.getName(), h.getValue());
                    }
                }

                channel.writeAndFlush(nettyReq).sync();

                // Wait for the REAL response from the server (up to 30 seconds)
                FullHttpResponse nettyResponse = responseFuture.get(30, TimeUnit.SECONDS);
                long elapsed = System.currentTimeMillis() - startMs;

                // Convert Netty response to Wagyu model
                List<HttpHeader> respHeaders = new ArrayList<>();
                nettyResponse.headers().forEach(e ->
                        respHeaders.add(new HttpHeader(e.getKey(), e.getValue())));

                byte[] respBody = new byte[nettyResponse.content().readableBytes()];
                nettyResponse.content().readBytes(respBody);
                nettyResponse.release();

                HttpResponse response = HttpResponse.builder()
                        .httpVersion("HTTP/1.1")
                        .statusCode(nettyResponse.status().code())
                        .statusText(nettyResponse.status().reasonPhrase())
                        .headers(respHeaders)
                        .body(respBody)
                        .timestamp(Instant.now())
                        .responseTimeMs(elapsed)
                        .build();

                ProxyTransaction transaction = new ProxyTransaction(request);
                transaction.setResponse(response);
                channel.close();
                return transaction;
            } catch (Exception e) {
                logger.error("Failed to send request", e);
                throw new RuntimeException(e);
            }
        }, executor);
    }

    public void shutdown() { group.shutdownGracefully(); }
}
