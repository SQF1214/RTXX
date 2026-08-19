//package com.goodyear.xiot.oauth.config;
//
//import org.opensaml.saml2.metadata.provider.MetadataProvider;
//import org.opensaml.saml2.metadata.provider.MetadataProviderException;
//import org.springframework.beans.factory.annotation.Qualifier;
//import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.core.annotation.Order;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.saml.key.EmptyKeyManager;
//import org.springframework.security.saml.key.KeyManager;
//import org.springframework.security.saml.metadata.CachingMetadataManager;
//
//import java.io.UnsupportedEncodingException;
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * SpringSecurity配置
// */
//@Configuration
//@EnableWebSecurity
//public class WebSecurityConfig extends WebSecurityConfigurerAdapter {
//
//    @Override
//    protected void configure(HttpSecurity http) throws Exception {
//        http.authorizeRequests()
//                .requestMatchers(EndpointRequest.toAnyEndpoint()).permitAll()
//                .antMatchers("/rsa/publicKey").permitAll()
//                .antMatchers("/oauth/**").permitAll()
//                .antMatchers("/api/**").permitAll()
//                .anyRequest().authenticated()
////        .and().formLogin().permitAll();
//                .and().formLogin().disable();
//    }
//
//    @Bean
//    @Override
//    public AuthenticationManager authenticationManagerBean() throws Exception {
//        return super.authenticationManagerBean();
//    }
//
//    @Bean
//    public PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//
//
//    @Bean
//    @Qualifier("metadata")
//    public CachingMetadataManager metadata() throws MetadataProviderException, UnsupportedEncodingException {
//        List<MetadataProvider> providers = new ArrayList<>();
////        providers.add(ssoCircleExtendedMetadataProvider());
//        return new CachingMetadataManager(providers);
//    }
//
//    @Bean
//    public KeyManager keyManager() {
//        return new EmptyKeyManager();
//    }
//}
