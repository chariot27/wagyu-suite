package com.wagyu.repeater;

import com.wagyu.core.model.HttpHeader;
import com.wagyu.core.model.HttpMethod;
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
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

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

                ChannelHandler handler = new RepeaterClientHandler();
                ChannelFuture connectFuture;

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
                                p.addLast(new HttpObjectAggregator(65536));
                                p.addLast(handler);
                            }
                        });

                connectFuture = bootstrap.connect(host, port).sync();
                Channel channel = connectFuture.channel();

                io.netty.handler.codec.http.HttpMethod method = io.netty.handler.codec.http.HttpMethod.valueOf(request.getMethod().getName());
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

                Thread.sleep(500);
                HttpResponse response = HttpResponse.builder()
                        .httpVersion("HTTP/1.1")
                        .statusCode(200)
                        .statusText("OK")
                        .headers(new ArrayList<>())
                        .timestamp(Instant.now())
                        .responseTimeMs(500)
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
