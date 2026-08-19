//package com.goodyear.xiot.gateway.filter;
//
//import com.alibaba.fastjson.JSON;
//import com.goodyear.xiot.gateway.api.CommonResult;
//import com.goodyear.xiot.gateway.api.ResultCode;
//import lombok.Getter;
//import lombok.Setter;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.boot.context.properties.ConfigurationProperties;
//import org.springframework.cloud.gateway.filter.GatewayFilterChain;
//import org.springframework.cloud.gateway.filter.GlobalFilter;
//import org.springframework.core.Ordered;
//import org.springframework.core.io.buffer.DataBuffer;
//import org.springframework.data.redis.core.RedisTemplate;
//import org.springframework.http.HttpHeaders;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.MediaType;
//import org.springframework.http.server.reactive.ServerHttpResponse;
//import org.springframework.stereotype.Component;
//import org.springframework.web.server.ServerWebExchange;
//import reactor.core.publisher.Mono;
//
//import java.net.URI;
//import java.nio.charset.StandardCharsets;
//import java.time.Duration;
//import java.util.List;
//import java.util.Objects;
//
///**
// * @author 余卫青
// * @version 1.0.0
// * @date 2022/7/6 9:54
// * 设置接口的统一限流
// **/
//@Slf4j
//@Component
//@ConfigurationProperties(prefix = "limit")
//public class LimitingGlobalFilter implements GlobalFilter, Ordered {
//    private final RedisTemplate<String, Object> redisTemplate;
//    private static final int MAX_COUNT = 500;
////    private static final int MAX_COUNT = 120;
////    private static final int MAX_COUNT = 60;
//    //private static final int MAX_COUNT = 20;
//    private static final Duration EXPIRE = Duration.ofSeconds(30);
//    private static final String LIMIT_PREFIX = "LIMIT";
//    @Getter
//    @Setter
//    private List<String> ignoreUrls;
//
//
//    public LimitingGlobalFilter(RedisTemplate<String, Object> redisTemplate) {
//        this.redisTemplate = redisTemplate;
//    }
//
//    @Override
//    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
//        log.debug("-----自定义统一限流规则-----");
//        URI uri = exchange.getRequest().getURI();
//        String path = uri.getPath();
//        if (!ignoreUrls.contains(path)) {
//            String redisKey = LIMIT_PREFIX + ":" + Objects.requireNonNull(exchange.getRequest().getRemoteAddress()).getHostName() + ":" + path;
//            Object value = redisTemplate.opsForValue().get(redisKey);
//            if (value != null) {
//                int redisValue = (int) value;
//                if (redisValue < MAX_COUNT) {
//                    Long expire = redisTemplate.opsForValue().getOperations().getExpire(redisKey);
//                    //次数累加
//                    redisTemplate.opsForValue().set(redisKey, redisValue + 1, Duration.ofSeconds((expire != null && expire > 0) ? expire : EXPIRE.getSeconds()));
//                    return chain.filter(exchange);
//                } else {
//                    //超过限制次数，五秒之后重试
//                    redisTemplate.opsForValue().set(redisKey, MAX_COUNT, Duration.ofSeconds(5));
//                    ServerHttpResponse response = exchange.getResponse();
//                    response.setStatusCode(HttpStatus.OK);
//                    response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
//                    String body = JSON.toJSONString(CommonResult.failed(ResultCode.LIMITED));
//                    DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
//                    return response.writeWith(Mono.just(buffer));
//                }
//            } else {
//                //开始记录次数
//                redisTemplate.opsForValue().set(redisKey, 1, EXPIRE);
//                return chain.filter(exchange);
//            }
//        }
//        return chain.filter(exchange);
//    }
//
//    @Override
//    public int getOrder() {
//        return 0;
//    }
//}
