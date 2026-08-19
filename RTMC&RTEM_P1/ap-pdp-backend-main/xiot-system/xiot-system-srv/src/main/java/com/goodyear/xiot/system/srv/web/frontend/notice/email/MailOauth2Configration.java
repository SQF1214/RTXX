package com.goodyear.xiot.system.srv.web.frontend.notice.email;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Data
@Component
@RefreshScope
public class MailOauth2Configration {

    @Value("${mailOauth2.authorizeUrl}")
    String authorizeUrl;
    @Value("${mailOauth2.clientId}")
    String clientId;
    @Value("${mailOauth2.clientSecret}")
    String clientSecret;
    @Value("${mailOauth2.scope}")
    String scope;
    @Value("${mailOauth2.redirectUrl}")
    String redirectUrl;
    @Value("${mailOauth2.authorityUrl}")
    String authorityUrl;
}
