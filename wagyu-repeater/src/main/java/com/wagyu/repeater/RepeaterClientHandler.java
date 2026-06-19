package com.wagyu.repeater;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.FullHttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;

/**
 * Netty channel handler that captures the server response and completes
 * a {@link CompletableFuture} so the calling code can await the real response.
 */
public class RepeaterClientHandler extends SimpleChannelInboundHandler<FullHttpResponse> {
    private static final Logger logger = LoggerFactory.getLogger(RepeaterClientHandler.class);

    private final CompletableFuture<FullHttpResponse> responseFuture;

    public RepeaterClientHandler(CompletableFuture<FullHttpResponse> responseFuture) {
        this.responseFuture = responseFuture;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpResponse msg) {
        // Retain so the response survives after the channel read cycle
        responseFuture.complete(msg.retain());
        logger.debug("Received response: {}", msg.status());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("Repeater client error", cause);
        responseFuture.completeExceptionally(cause);
        ctx.close();
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        // If the channel closes before we got a response, complete exceptionally
        if (!responseFuture.isDone()) {
            responseFuture.completeExceptionally(
                    new RuntimeException("Channel closed before receiving response"));
        }
    }
}
