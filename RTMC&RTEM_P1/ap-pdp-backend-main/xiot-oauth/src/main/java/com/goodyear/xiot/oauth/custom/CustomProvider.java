package com.goodyear.xiot.oauth.custom;

import com.goodyear.xiot.oauth.service.UserService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

@Data
//@Component
public class CustomProvider implements AuthenticationProvider {

    // 依赖用户服务（用于加载用户信息）
//    private final UserDetailsService userDetailsService;
    private final UserService userDetailsService;
    // 依赖密码编码器（用于密码比对）
    private final PasswordEncoder passwordEncoder;
//    // 依赖验证码服务（用于验证验证码）
//    private final CaptchaService captchaService;

    // 构造函数注入依赖
//    public CustomProvider(UserDetailsService userDetailsService,
//                                        PasswordEncoder passwordEncoder,
//                                        CaptchaService captchaService) {

//    public CustomProvider(UserDetailsService userDetailsService,
//                PasswordEncoder passwordEncoder) {

    public CustomProvider(UserService userDetailsService,
                PasswordEncoder passwordEncoder) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 核心认证逻辑
     */
    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        // 1. 从Authentication对象中获取认证信息（用户名、密码、验证码等）
        String username = authentication.getName();
        String password = authentication.getCredentials().toString();
//        String captchaCode = (String) authentication.getDetails(); // 假设验证码存储在details中

//        // 2. 验证验证码（自定义逻辑）
//        boolean isCaptchaValid = captchaService.validateCaptcha(username, captchaCode);
//        if (!isCaptchaValid) {
//            throw new BadCredentialsException("验证码错误或已过期");
//        }

        // 3. 加载用户信息（通过UserDetailsService）
        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException e) {
            throw new BadCredentialsException("用户名不存在");
        }

        // 4. 验证密码（使用PasswordEncoder比对）
        if (!passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new BadCredentialsException("密码错误");
        }

        // 5. 验证用户状态（如是否锁定、过期等）
        if (!userDetails.isEnabled()) {
            throw new BadCredentialsException("用户已被禁用");
        }

        // 6. 认证成功：返回包含用户信息和权限的Authentication对象
        return new UsernamePasswordAuthenticationToken(
                userDetails,
                userDetails.getPassword(),
                userDetails.getAuthorities()
        );
    }

    /**
     * 指定当前Provider支持处理的Authentication类型
     * 这里支持默认的UsernamePasswordAuthenticationToken（用户名密码令牌）
     */
    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
