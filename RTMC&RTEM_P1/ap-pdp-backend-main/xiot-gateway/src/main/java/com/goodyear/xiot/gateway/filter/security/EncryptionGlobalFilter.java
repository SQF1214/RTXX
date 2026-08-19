package com.goodyear.xiot.gateway.filter.security;

import com.goodyear.xiot.gateway.config.IgnoreUrlsConfig;
import com.goodyear.xiot.base.utils.AESUtils;
import com.goodyear.xiot.gateway.config.IgnoreUrlsConfig;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.Charset;

/**
 * <p>
 * TODO
 * </p>
 * 返回值统一加密处理
 *
 * @author 15382
 * @since 2022/6/30
 */
@Slf4j
public class EncryptionGlobalFilter implements GlobalFilter, Ordered {
    private final IgnoreUrlsConfig ignoreUrlsConfig;

    public EncryptionGlobalFilter(IgnoreUrlsConfig ignoreUrlsConfig) {
        this.ignoreUrlsConfig = ignoreUrlsConfig;
    }

    /***
     * <p>
     *     TODO
     * </p>
     * @author 15382
     * @date 2022/7/4 13:51
     * @param    exchange
     * @param    chain
     * @return reactor.core.publisher.Mono<java.lang.Void>
     */
    @Override
    @SneakyThrows
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        //文件流排除
        if (!ignoreUrlsConfig.getEncryptedUrls().contains(path)) {
            ServerHttpResponse originalResponse = exchange.getResponse();
            DataBufferFactory bufferFactory = originalResponse.bufferFactory();
            ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
                @Override
                public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                    if (body instanceof Flux) {
                        Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;

                        return super.writeWith(fluxBody.buffer().map(dataBuffers -> {

                            DataBufferFactory dataBufferFactory = new DefaultDataBufferFactory();
                            DataBuffer join = dataBufferFactory.join(dataBuffers);

                            byte[] content = new byte[join.readableByteCount()];

                            join.read(content);
                            // 释放掉内存
                            DataBufferUtils.release(join);
                            // 返回值得字符串
                            String str = new String(content, Charset.forName("UTF-8"));
                            log.info(str);
                            // 加密方法
                            String data = null;
                            try {
                                data = AESUtils.AESencrypt(str, "qwertyuiopasdfgh");
                            } catch (Exception e) {
                                log.error(e.toString());
                                
                            }
                            String newKey = "qwertyuiopasdfgh";
                            //  String newKey = RsaUtil.encryptByPrivateKey("qwertyuiopasdfgh");
                            originalResponse.getHeaders().setContentLength(data.getBytes().length);
                            originalResponse.getHeaders().set("Key", newKey);
                            return bufferFactory.wrap(data.getBytes());
                        }));
                    }
                    // if body is not a flux. never got there.
                    return super.writeWith(body);
                }
            };
            // replace response with decorator
            return chain.filter(exchange.mutate().response(decoratedResponse).build());
        }
        return chain.filter(exchange);
    }


    @Override
    public int getOrder() {
        return -1;
    }

}
