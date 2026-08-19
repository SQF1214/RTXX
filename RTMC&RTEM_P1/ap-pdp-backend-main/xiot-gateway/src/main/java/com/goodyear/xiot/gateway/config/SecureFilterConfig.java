package com.goodyear.xiot.gateway.config;

import com.goodyear.xiot.gateway.filter.security.DecryptionGlobalFilter;
import com.goodyear.xiot.gateway.filter.security.EncryptionGlobalFilter;
import org.springframework.context.annotation.Bean;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/8/24 13:53
 **/
//@Configuration
//@ConditionalOnProperty(name = "mode", havingValue = "prod")
public class SecureFilterConfig {

    @Bean
    public DecryptionGlobalFilter decryptionGlobalFilter(IgnoreUrlsConfig ignoreUrlsConfig) {
        return new DecryptionGlobalFilter(ignoreUrlsConfig);

    }

    @Bean
    public EncryptionGlobalFilter encryptionGlobalFilter(IgnoreUrlsConfig ignoreUrlsConfig) {
        return new EncryptionGlobalFilter(ignoreUrlsConfig);
    }

}
