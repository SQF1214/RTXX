package com.goodyear.xiot.oauth.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.oauth.constant.MessageConstant;
import com.goodyear.xiot.oauth.domain.entity.Client;
import com.goodyear.xiot.oauth.service.ClientService;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import com.goodyear.xiot.oauth.client.SystemClient;
import com.goodyear.xiot.oauth.constant.MessageConstant;
import com.goodyear.xiot.oauth.domain.entity.Client;
import com.goodyear.xiot.oauth.service.ClientService;
import com.goodyear.xiot.oauth.service.principal.ClientPrincipal;
import com.goodyear.xiot.system.api.model.dto.XiotSystemTenantDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.provider.ClientDetails;
import org.springframework.security.oauth2.provider.ClientRegistrationException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 客户端管理业务类
 */
@Service
@Slf4j
public class ClientServiceImpl implements ClientService {
    @Autowired // NOSONAR
    SystemClient systemClient;
    @Value("${token.access-token-validity}")
    Integer accessTokenValidity;
    @Value("${token.refresh-token-validity}")
    Integer refreshTokenValidity;

    @Override
    @Cacheable("oauth2ClientCache#10")
    public ClientDetails loadClientByClientId(String clientId) throws ClientRegistrationException {

        XiotSystemTenantDto tenantDto = systemClient.getTenantByTenantId(Long.valueOf(clientId));
        if(null == tenantDto){
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, MessageConstant.NOT_FOUND_CLIENT);
        }

        //封装密码模式
        Client client = Client.builder()
                .clientId(tenantDto.getTenantId().toString())
                .resourceIds("oauth2-resource")
                .secretRequire(false)
                .clientSecret(new BCryptPasswordEncoder().encode(tenantDto.getSecret()))
                .scopeRequire(false)
                .scope("all")
                .authorizedGrantTypes("password,refresh_token,custom,custom2")
                .authorities("ADMIN,USER")
                .accessTokenValidity(accessTokenValidity)
                .refreshTokenValidity(refreshTokenValidity).build();

//        //封装授权码模式
//        Client client = Client.builder()
//                .clientId(tenantDto.getTenantId().toString())
//                .resourceIds("oauth2-resource2")
//                .secretRequire(false)
//                .clientSecret(new BCryptPasswordEncoder().encode(tenantDto.getSecret()))
//                .scopeRequire(false)
//                .scope("all")
//                .authorizedGrantTypes("authorization_code,refresh_token")
//                .webServerRedirectUri("https://www.gathub.cn,https://www.baidu.com")
//                .authorities("ADMIN,USER")
//                .accessTokenValidity(accessTokenValidity)
//                .refreshTokenValidity(refreshTokenValidity).build();

        return new ClientPrincipal(client);
    }
}
