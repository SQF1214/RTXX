package com.goodyear.xiot.device.srv.config.gson;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/10/18 16:44
 **/
@Configuration
public class GsonConfig {

    @Bean
    public Gson gson(GsonBuilder gsonBuilder) {
        //解决json将int类型自动解析成double类型
        return gsonBuilder.registerTypeAdapter(new TypeToken<Map<String, Object>>() {
        }.getType(), new ObjectTypeAdapterRewrite()).create();
    }
}
