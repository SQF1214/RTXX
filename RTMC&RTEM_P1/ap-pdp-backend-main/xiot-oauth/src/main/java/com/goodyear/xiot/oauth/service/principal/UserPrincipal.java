package com.goodyear.xiot.oauth.service.principal;

import com.goodyear.xiot.oauth.domain.entity.User;
import com.goodyear.xiot.oauth.domain.entity.User;
import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 登录用户信息
 */
@Data
public class UserPrincipal implements UserDetails {

  /**
   * ID
   */
  private Long userId;
  /**
   * 用户名
   */
  private String userName;
  /**
   * 用户密码
   */
  private String password;
  /**
   * 用户状态
   */
  private Boolean enabled;

  private Long tenantId;

  private List<Long> groupIdList;

  /**
   * 权限数据
   */
  private Collection<SimpleGrantedAuthority> authorities;

  public UserPrincipal(User user) {
    this.setUserId(user.getUserId());
    this.setUserName(user.getUserName());
    this.setPassword(user.getPassword());
    this.setEnabled(user.getStatus());
    this.setTenantId(user.getTenantId());
    groupIdList = new ArrayList<>();
    groupIdList.addAll(user.getGroupIdList());
    if (user.getRoleList() != null) {
      authorities = new ArrayList<>();
      user.getRoleList().forEach(item -> authorities.add(new SimpleGrantedAuthority(item)));
    }
  }

  public Collection<? extends GrantedAuthority> getAuthorities() {
    return this.authorities;
  }

  @Override
  public String getPassword() {
    return this.password;
  }

  @Override
  public String getUsername() {
    return this.userName;
  }

  @Override
  public boolean isAccountNonExpired() {
    return true;
  }

  @Override
  public boolean isAccountNonLocked() {
    return true;
  }

  @Override
  public boolean isCredentialsNonExpired() {
    return true;
  }

  @Override
  public boolean isEnabled() {
    return this.enabled;
  }

}
