package com.goodyear.xiot.gateway.filter;

import com.goodyear.xiot.gateway.config.IgnoreUrlsConfig;
import com.nimbusds.jose.JWSObject;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.gateway.api.GatewayErrorCodeEnum;
import com.goodyear.xiot.gateway.config.IgnoreUrlsConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.text.ParseException;
import java.util.function.Consumer;

/**
 * 将登录用户的JWT转化成用户信息的全局过滤器
 */
@Component
@Slf4j
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    @Autowired // NOSONAR
    IgnoreUrlsConfig ignoreUrlsConfig;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String path = exchange.getRequest().getURI().getRawPath();
        log.info("gateway收到请求，请求路径为：{}", path);

        if (ignoreUrlsConfig.getUrls().contains(path)) {
            return chain.filter(exchange);
        }

        String token = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (!StringUtils.hasLength(token)) {
            throw new BusinessException(GatewayErrorCodeEnum.TOKEN_ERROR);
        }

        try {
            // 从token中解析用户信息并设置到Header中去
            String realToken = token.replace("Bearer ", "");
            JWSObject jwsObject = JWSObject.parse(realToken);
            String userStr = jwsObject.getPayload().toString();
            log.info("向HTTP-Head中添加参数：user:{}", userStr);

            Consumer<HttpHeaders> httpHeaders = httpHeader -> {
                httpHeader.set("user", userStr);
            };

            ServerHttpRequest request = exchange.getRequest().mutate().headers(httpHeaders).build();
            exchange = exchange.mutate().request(request).build();
        } catch (ParseException e) {
            log.error(e.toString());
            
            throw new BusinessException(GatewayErrorCodeEnum.TOKEN_ERROR);
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return 2;
    }
}