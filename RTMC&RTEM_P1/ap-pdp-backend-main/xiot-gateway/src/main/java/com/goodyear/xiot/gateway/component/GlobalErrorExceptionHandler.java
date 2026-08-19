package com.goodyear.xiot.gateway.component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.base.exception.ErrorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Order;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 全局异常处理
 **/
//@Order(-1)
@Slf4j
@Configuration
public class GlobalErrorExceptionHandler implements ErrorWebExceptionHandler {

    private final ObjectMapper objectMapper=new ObjectMapper();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {

        log.info("全局异常处理器捕捉到异常：" + ex.toString());

        R<Object> result = new R<>();

        if(ex instanceof BusinessException) {//自定义异常
            String errcode = ((BusinessException) ex).getErrCode().getCode();
            String errmsg  = ((BusinessException) ex).getErrCode().getMsg();

            result.setCode(errcode);
            result.setMsg(errmsg);
        }else{//未知异常，统一返回系统错误
            result.setCode(ErrorCodeEnum.SYS_ERR.getCode());
            result.setMsg(ErrorCodeEnum.SYS_ERR.getMsg());
        }

        ServerHttpResponse response = exchange.getResponse();

        //设置返回ContentType
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        if (ex instanceof ResponseStatusException) {
            response.setStatusCode(((ResponseStatusException) ex).getStatus());
        }

        return response.writeWith(Mono.fromSupplier(() -> {
            DataBufferFactory bufferFactory = response.bufferFactory();
            try {
                return bufferFactory.wrap(objectMapper.writeValueAsBytes(result));
            }
            catch (JsonProcessingException e) {
                return bufferFactory.wrap(new byte[0]);
            }
        }));
    }
}
