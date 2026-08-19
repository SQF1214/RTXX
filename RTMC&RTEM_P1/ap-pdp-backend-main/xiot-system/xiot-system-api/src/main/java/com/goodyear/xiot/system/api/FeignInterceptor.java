package com.goodyear.xiot.system.api;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.Enumeration;

/**
 * @Author 肖扬
 * @Date 2022-01-12 15:39
 **/
@Component
public class FeignInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate requestTemplate) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                .getRequestAttributes();
        if (attributes == null) {
            // 设置非Web环境默认请求头
            requestTemplate.header("Authorization", "Bearer default-token");
            requestTemplate.header("X-Request-Source", "non-web");
        }else{
            HttpServletRequest request = attributes.getRequest(); // NOSONAR
            Enumeration<String> headerNames = request.getHeaderNames();
            if (headerNames != null) {
                while (headerNames.hasMoreElements()) {
                    String name = headerNames.nextElement();
                    String values = request.getHeader(name);
                    // 跳过 content-length，解决 too many bytes written executing
                    if (name.equals("content-length")){
                        continue;
                    }
                    // 跳过 accept，避免透传accept设置的content-type优先级，导致feign返回值异常
                    if (name.equals("accept")){
                        continue;
                    }
                    requestTemplate.header(name, values);
                }
            }
        }

    }
}
