package com.goodyear.xiot.oauth.service.impl;

import com.goodyear.xiot.oauth.constant.MessageConstant;
import com.goodyear.xiot.oauth.constant.OauthErrorCodeEnum;
import com.goodyear.xiot.oauth.domain.entity.User;
import com.goodyear.xiot.oauth.service.UserService;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.base.exception.BusinessException;
import com.goodyear.xiot.oauth.client.SystemClient;
import com.goodyear.xiot.oauth.service.principal.UserPrincipal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户管理业务类
 */
@Service
public class UserServiceImpl implements UserService {

  @Autowired // NOSONAR
  SystemClient systemClient;

  @Override
  public UserDetails loadUserByUsername(String userName) throws UsernameNotFoundException {

    XiotSystemUserDto userDto = systemClient.getUserByUsername(userName);
    if (null == userDto) {
      throw new UsernameNotFoundException(MessageConstant.USERNAME_PASS_ERROR);
    }
    User user = new User(userDto.getUserId(), userDto.getUsername(), new BCryptPasswordEncoder().encode(userDto.getPassword())
            , userDto.getStatus(), userDto.getTenantId(), userDto.getRoleList(), userDto.getGroupIdList());
    UserPrincipal userPrincipal = new UserPrincipal(user);


    if (!userPrincipal.isEnabled()) {
      throw new BusinessException(OauthErrorCodeEnum.ACCOUNT_DISABLED);
    } else if (!userPrincipal.isAccountNonLocked()) {
      throw new LockedException(MessageConstant.ACCOUNT_LOCKED);
    } else if (!userPrincipal.isAccountNonExpired()) {
      throw new AccountExpiredException(MessageConstant.ACCOUNT_EXPIRED);
    } else if (!userPrincipal.isCredentialsNonExpired()) {
      throw new CredentialsExpiredException(MessageConstant.CREDENTIALS_EXPIRED);
    }
    return userPrincipal;
  }
}
