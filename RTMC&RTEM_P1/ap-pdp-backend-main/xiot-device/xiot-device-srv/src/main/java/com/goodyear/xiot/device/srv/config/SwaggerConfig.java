package com.goodyear.xiot.device.srv.config;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.Contact;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2WebMvc;


/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2021-2-22 14:08
 **/
@Configuration
@EnableSwagger2WebMvc
public class SwaggerConfig {
    @Bean
    public Docket createRestApi() {
        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(new ApiInfoBuilder()
                        .title("设备端接口")
                        .description("设备端接口。。。不做解释")
                        .termsOfServiceUrl("http://www.xxx.com/")
                        .contact(new Contact("Yu", "http://xxx.xx.com", "xxx@qq.com"))
                        .version("1.0")
                        .build())
                .groupName("xiot-device")
                .select()
                //apis() 控制哪些接口暴露给swagger，不指定默认是类和方法被ApiIgnore.class修饰的都排除
                .apis(RequestHandlerSelectors.basePackage("com.goodyear.xiot.device.srv.web.frontend"))
                .build()
                ;
    }




}
