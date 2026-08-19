package com.goodyear.xiot.device.srv.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
@Data
@Component
@ConfigurationProperties(prefix = "spring.redis")
public class RedisProperties {
    // 移除所有默认值，完全从配置文件读取
    private String host;
    private Integer port; // 改为包装类型，未配置时为null
    private String password;
    private Integer database;
    private Duration timeout; // 直接对应配置文件中的timeout.ms
    private Boolean ssl; // 使用包装类型

    // 必须添加的getter/setter
    public String getHost() {
        return host;
    }
    public void setHost(String host) {
        this.host = host;
    }
    // 其他属性的getter/setter...

    // 安全访问方法（推荐）
    public int getPortOrDefault() {
        return port != null ? port : 6379; // 仅在调用时提供默认值
    }

    public boolean isSslEnabled() {
        return Boolean.TRUE.equals(ssl); // 安全处理null
    }
}