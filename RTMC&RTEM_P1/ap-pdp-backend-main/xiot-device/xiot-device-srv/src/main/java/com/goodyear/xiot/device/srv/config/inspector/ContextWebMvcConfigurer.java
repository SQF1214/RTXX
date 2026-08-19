package com.goodyear.xiot.device.srv.config.inspector;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;

/**
 * @Author 肖扬
 * @Date 2021-11-15 10:31
 **/
@Configuration
public class ContextWebMvcConfigurer implements WebMvcConfigurer {
    @Resource(name = "contextInterceptor")
    private HandlerInterceptor interceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/doc.html", "/favicon.ico", "/webjars/**", "/service-worker.js",
                        "/precache-manifest.*.js", "/swagger-resources", "/swagger-resources/**", "/error");
        WebMvcConfigurer.super.addInterceptors(registry);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        //添加资源位置指定
    }

}
