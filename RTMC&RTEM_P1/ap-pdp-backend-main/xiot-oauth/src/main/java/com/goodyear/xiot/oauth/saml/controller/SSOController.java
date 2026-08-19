/*
 * Copyright 2020 Vincenzo De Notaris
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.goodyear.xiot.oauth.saml.controller;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.saml.metadata.MetadataManager;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.security.Principal;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Saml Controller
 */
@Controller
public class SSOController {

    // Logger
    private static final Logger LOG = LoggerFactory.getLogger(SSOController.class);

    @Autowired // NOSONAR
    private StringRedisTemplate stringRedisTemplate;

    @Autowired // NOSONAR
    private MetadataManager metadata;

    @Value("${saml.idpEntityId}")
    private String idpEntityId;

    @Value("${saml.loginSuccessUrl}")
    private String loginSuccessUrl;


    /**
     * samlDiscovery
     *
     * @param request
     * @param model
     * @return
     */
    @RequestMapping(value = "/api/saml/discovery", method = RequestMethod.GET)
    public ModelAndView idpSelection(HttpServletRequest request, Model model) {
        System.out.println("/api/saml/discovery|收到请求");
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        ModelAndView modelAndView = new ModelAndView();
        if (auth == null) {
            LOG.debug("Current authentication instance from security context is null");
        } else {
            LOG.debug("Current authentication instance from security context: "
                    + this.getClass().getSimpleName());
        }
        if (auth == null || (auth instanceof AnonymousAuthenticationToken)) {
            Set<String> idps = metadata.getIDPEntityNames();
            for (String idp : idps) {
                LOG.info("Configured Identity Provider for SSO: " + idp);
            }
            model.addAttribute("idps", idps);
            modelAndView.setViewName("pages/discovery");
        } else {
            LOG.warn("The current user is already logged.");
            modelAndView.setView(new RedirectView("/api/saml/landing", true, false));
        }

        return modelAndView;
    }


    /**
     * ssoLogin
     *
     * @return
     * @throws UnsupportedEncodingException
     */
    @RequestMapping(value = "/api/saml/ssoLogin", method = RequestMethod.GET)
    public ModelAndView sso() throws UnsupportedEncodingException {
        System.out.println("/api/saml/ssoLogin|收到请求");
//		return "redirect:/api/saml/login?idp=" + URLEncoder.encode(idpEntityId, "UTF-8");
        ModelAndView modelAndView = new ModelAndView();

        modelAndView.setView(new RedirectView("/iot-api/api/saml/login?idp=" + URLEncoder.encode(idpEntityId, "UTF-8"), true, false));
//        modelAndView.setView(new RedirectView("/api/saml/login?idp=" + URLEncoder.encode(idpEntityId, "UTF-8"), true, false));

        return modelAndView;
    }


    /**
     * samlLanding
     *
     * @param principal
     * @param model
     * @return
     * @throws UnsupportedEncodingException
     */
    @RequestMapping(value = "/api/saml/landing", method = RequestMethod.GET)
    public String landing(Principal principal, Model model) throws UnsupportedEncodingException {
        System.out.println("/api/saml/landing|收到请求");
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            LOG.debug("Current authentication instance from security context is null");
        } else {
            LOG.debug("Current authentication instance from security context: {}", this.getClass().getSimpleName());
        }

        String token = "";
        if (principal != null && principal.getName() != null) {
            String username = principal.getName();
            LOG.info("login successfully: {}.", username);

            token = Base64.getEncoder().encodeToString((username + ":" + RandomStringUtils.randomAlphanumeric(64) + ":" + // NOSONAR
                    DateFormatUtils.format(new Date(), "yyyyMMddHHmmss")).getBytes());// NOSONAR

            stringRedisTemplate.opsForValue().set("sso:token:" + token, username, 60L * 5L, TimeUnit.SECONDS);
        } else {
            LOG.error("The user is not logged in.");
        }

        return "redirect:" + loginSuccessUrl + URLEncoder.encode(token, "UTF-8");
    }
}
