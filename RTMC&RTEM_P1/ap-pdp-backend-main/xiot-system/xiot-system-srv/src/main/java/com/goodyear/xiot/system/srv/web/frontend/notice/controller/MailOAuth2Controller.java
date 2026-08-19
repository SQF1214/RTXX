package com.goodyear.xiot.system.srv.web.frontend.notice.controller;

import com.goodyear.xiot.system.srv.web.frontend.notice.email.MailOauth2Configration;
import com.goodyear.xiot.system.srv.web.frontend.notice.email.MailOauth2Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@RestController
@RequestMapping(value = "/mailConfig")
public class MailOAuth2Controller {

    @Resource
    MailOauth2Configration mailOauth2Configration;
    @Resource
    MailOauth2Service mailOauth2Service;


    @GetMapping("/mailRedirect")
    public String mailRedirect(@RequestParam String code) {

        log.info("code:{}", code);

        try {

            mailOauth2Service.getAccessTokenByCode(code);

//            System.out.println(mailOauth2Service.refreshAccessTokenByHomeAccountId());

            List<String> receivers = new ArrayList<>();
            receivers.add("1024098747@qq.com");
            receivers.add("15930952971@139.com");
            mailOauth2Service.sendEmail(receivers, "测试 subject", "测试 content");

        }catch (Exception e) {
            log.error(e.getMessage(), e);
            return e.getMessage();
        }

        return "success";
    }

    @GetMapping("/mailAuthorization")
    public void  mailAuthorization(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FOUND);

        List<String> parameters = new ArrayList<>();
        parameters.add("client_id=" + mailOauth2Configration.getClientId());
        parameters.add("client_secret=" + mailOauth2Configration.getClientSecret());
        parameters.add("scope=" + mailOauth2Configration.getScope());
        parameters.add("redirect_uri=" + mailOauth2Configration.getRedirectUrl());
        parameters.add("response_type=code");

        StringBuilder urlWithParams = new StringBuilder(mailOauth2Configration.getAuthorizeUrl());

        if (!parameters.isEmpty()) {
            urlWithParams.append("?");
            for (int i = 0; i < parameters.size(); i++) {
                urlWithParams.append(parameters.get(i));
                if (i < parameters.size() - 1) {
                    urlWithParams.append("&");
                }
            }
        }
        response.setHeader("Location", urlWithParams.toString());
    }

}
