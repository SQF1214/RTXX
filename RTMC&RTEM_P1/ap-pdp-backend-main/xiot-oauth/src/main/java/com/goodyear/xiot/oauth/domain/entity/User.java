package com.goodyear.xiot.oauth.domain.entity;

import lombok.*;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class User {
  private Long userId;
  private String userName;
  private String password;
  private Boolean status;
  private Long tenantId;
  private List<String> roleList;
  private List<Long> groupIdList;
}
