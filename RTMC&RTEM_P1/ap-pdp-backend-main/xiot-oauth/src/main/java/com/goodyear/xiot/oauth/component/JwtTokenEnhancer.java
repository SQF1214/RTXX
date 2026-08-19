package com.goodyear.xiot.oauth.component;

import com.goodyear.xiot.oauth.service.principal.UserPrincipal;
import org.springframework.security.oauth2.common.DefaultOAuth2AccessToken;
import org.springframework.security.oauth2.common.OAuth2AccessToken;
import org.springframework.security.oauth2.provider.OAuth2Authentication;
import org.springframework.security.oauth2.provider.token.TokenEnhancer;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;


/**
 * JWT内容增强器
 */
@Component
public class JwtTokenEnhancer implements TokenEnhancer {
  @Override
  public OAuth2AccessToken enhance(OAuth2AccessToken accessToken, OAuth2Authentication authentication) {
    UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
    Map<String, Object> info = new HashMap<>();
    //设置到JWT中
    info.put("userId", userPrincipal.getUserId());
    info.put("username", userPrincipal.getUsername());
    info.put("tenantId", userPrincipal.getTenantId());
//    info.put("roleList", userPrincipal.getRoleList().toArray());
    info.put("groupIdList", userPrincipal.getGroupIdList());
    ((DefaultOAuth2AccessToken) accessToken).setAdditionalInformation(info);
    return accessToken;
  }
}
