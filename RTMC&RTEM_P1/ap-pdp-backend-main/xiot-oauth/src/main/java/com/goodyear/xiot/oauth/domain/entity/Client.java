package com.goodyear.xiot.oauth.domain.entity;

import lombok.*;

import java.io.Serializable;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class Client implements Serializable {

  private String clientId;
  private String resourceIds;
  private Boolean secretRequire;
  private String clientSecret;
  private Boolean scopeRequire;
  private String scope;
  private String authorizedGrantTypes;
  private String webServerRedirectUri;
  private String authorities;
  private Integer accessTokenValidity;
  private Integer refreshTokenValidity;
}
