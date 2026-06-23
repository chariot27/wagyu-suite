package com.wagyu.proxy.handler;

import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.proxy.intercept.InterceptManager;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

@Component
public class ProxyServer {
    private static final Logger logger = LoggerFactory.getLogger(ProxyServer.class);

    private final InterceptManager interceptManager;
    private final Executor proxyExecutor;
    private final com.wagyu.core.proxy.CertificateManager certificateManager;
    private final com.wagyu.core.proxy.UpstreamProxyManager upstreamProxyManager;
    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private int port;
    private final List<Consumer<ProxyTransaction>> transactionListeners = new CopyOnWriteArrayList<>();
    private boolean running = false;

    public ProxyServer(InterceptManager interceptManager,
                       @org.springframework.beans.factory.annotation.Qualifier("proxyExecutor") Executor proxyExecutor,
                       com.wagyu.core.proxy.CertificateManager certificateManager,
                       com.wagyu.core.proxy.UpstreamProxyManager upstreamProxyManager) {
        this.interceptManager = interceptManager;
        this.proxyExecutor = proxyExecutor;
        this.certificateManager = certificateManager;
        this.upstreamProxyManager = upstreamProxyManager;
    }

    public com.wagyu.core.proxy.UpstreamProxyManager getUpstreamProxyManager() {
        return upstreamProxyManager;
    }

    public void start(int port) throws InterruptedException {
        this.port = port;
        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        ServerBootstrap bootstrap = new ServerBootstrap();
        bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ChannelPipeline pipeline = ch.pipeline();
                        pipeline.addLast(new HttpServerCodec());
                        pipeline.addLast(new HttpObjectAggregator(65536));
                        pipeline.addLast(new ProxyHandler(ProxyServer.this, proxyExecutor));
                    }
                })
                .option(ChannelOption.SO_BACKLOG, 128)
                .childOption(ChannelOption.SO_KEEPALIVE, true)
                .childOption(ChannelOption.TCP_NODELAY, true);

        ChannelFuture future = bootstrap.bind(port).sync();
        serverChannel = future.channel();
        running = true;
        logger.info("Proxy server started on port {}", port);
    }

    public void stop() {
        running = false;
        if (serverChannel != null) serverChannel.close();
        if (bossGroup != null) bossGroup.shutdownGracefully();
        if (workerGroup != null) workerGroup.shutdownGracefully();
        logger.info("Proxy server stopped");
    }

    public boolean isRunning() { return running; }
    public int getPort() { return port; }
    public InterceptManager getInterceptManager() { return interceptManager; }
    public com.wagyu.core.proxy.CertificateManager getCertificateManager() { return certificateManager; }

    public void addTransactionListener(Consumer<ProxyTransaction> listener) {
        this.transactionListeners.add(listener);
    }

    void notifyTransaction(ProxyTransaction transaction) {
        transactionListeners.forEach(l -> l.accept(transaction));
    }
}
