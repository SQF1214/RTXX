package com.goodyear.xiot.oauth.controller;

import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson.JSON;
import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import com.goodyear.xiot.base.utils.NumberUtil;
import com.goodyear.xiot.oauth.api.CommonResult;
import com.goodyear.xiot.oauth.client.SystemClient;
import com.goodyear.xiot.oauth.domain.dto.Oauth2TokenDto;
import com.goodyear.xiot.oauth.domain.entity.Client;
import com.goodyear.xiot.oauth.service.principal.ClientPrincipal;
import com.goodyear.xiot.system.api.model.dto.XiotSystemUserDto;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.api.operatorLog.OperatorType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.oauth2.common.OAuth2AccessToken;
import org.springframework.security.oauth2.provider.endpoint.TokenEndpoint;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;
//import org.w3c.dom.Element;
//import org.w3c.dom.NodeList;
import org.w3c.dom.*;
import org.xml.sax.InputSource;

import java.io.StringReader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
//import javax.xml.parsers.DocumentBuilder;
//import javax.xml.parsers.DocumentBuilderFactory;

//import sun.misc.BASE64Decoder;
import javax.xml.parsers.*;
import java.io.IOException;
import java.security.Principal;

/**
 * 自定义Oauth2获取令牌接口
 */
@Slf4j
@RestController
@RequestMapping("/oauth")
public class AuthController {

    @Autowired // NOSONAR
    SystemClient systemClient;

    private final TokenEndpoint tokenEndpoint;

    public AuthController(TokenEndpoint tokenEndpoint) {
        this.tokenEndpoint = tokenEndpoint;
    }

    /**
     * Oauth2登录认证
     */
    @OperatorLog(operation = "用户登录", operatorType = OperatorType.LOGIN_LOGOUT, isBusiness = true)
    @PostMapping("/token")
    public CommonResult<Oauth2TokenDto> postAccessToken(Principal principal, @RequestParam Map<String, String> parameters) throws HttpRequestMethodNotSupportedException {

        log.info("/oauth/token接口收到请求数据：" + JSON.toJSONString(parameters));

        //登录时，需要更新用户登录信息,这里先获取用户
        XiotSystemUserDto userDto = null;
        String grantType = parameters.get("grant_type");
        if(null != grantType && grantType.equals("password")){
            String username = parameters.get("username");
            if(null != username && !"".equals(username)){
                userDto = systemClient.getUserByUsername(username);
            }
        }

        //生成token
        OAuth2AccessToken oAuth2AccessToken = tokenEndpoint.postAccessToken(principal, parameters).getBody();

        //封装返回数据
        Oauth2TokenDto oauth2TokenDto = Oauth2TokenDto.builder()
                .token(Objects.requireNonNull(oAuth2AccessToken).getValue())
                .refreshToken(oAuth2AccessToken.getRefreshToken().getValue())
                .expiresIn(oAuth2AccessToken.getExpiresIn())
                .tokenHead("Bearer ").build();

        if(null != userDto){//更新用户登录信息
            systemClient.updateLoginInfoById(userDto.getUserId(), LocalDateTime.now());
        }

        log.info("/oauth/token接口返回数据：" + JSON.toJSONString(oauth2TokenDto));
        return CommonResult.success(oauth2TokenDto);
    }

    @PostMapping("/sso/test") //正式对接必须用POST
    //@GetMapping("/sso/test") //自测时，为了方便 可以临时换为GET
    public ModelAndView test(HttpServletRequest request) {
        log.info("/oauth/sso/test|收到请求");

        // 打印请求头
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            System.out.println("Header: " + name + " = " + request.getHeader(name));
        }


        String SAMLResponse = "";
        // 打印请求参数
        Enumeration<String> paramNames = request.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String name = paramNames.nextElement();
            System.out.println("Param: " + name + " = " + request.getParameter(name));
        }

        String body = null;
        try {
            body = request.getReader().lines().collect(Collectors.joining());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        log.info("Request Body: {}", body);
        SAMLResponse = body.replace("SAMLResponse=", "");
        log.info("SAMLResponse:{}", SAMLResponse);

        SAMLResponse = URLDecoder.decode(SAMLResponse);
        byte[] b = Base64.decodeBase64(SAMLResponse.getBytes(StandardCharsets.UTF_8));
        String SAMLResponseBase64 = new String(b, StandardCharsets.UTF_8);
        log.info("SAMLResponseBase64:{}", SAMLResponseBase64);


        String email = getEmail(SAMLResponseBase64);
        //将email设置为username
        String username = email;

        //获取对应的系统用户
        XiotSystemUserDto userDto = systemClient.getUserByUsername(username);

        String password;
        //如果用户不存在，则不允许登录
        if (null == userDto) {
            log.info("该用户在系统中不存在账号,不允许登录");
            ModelAndView modelAndView = new ModelAndView();
            modelAndView.setView(new RedirectView("/#/alert/currentAlert?token=empty", true, false));
            return modelAndView;


//            log.info("用户在系统中不存在账号，自动添加一个默认账号，并登录");
//            XiotSystemUserDto newUserDto = new XiotSystemUserDto();
//            newUserDto.setUsername(username);
//            newUserDto.setMail(username);
//            password = SecureUtil.md5("Goodyear@2025!");
//            newUserDto.setPassword(password);
//            newUserDto.setTenantId(2L);
//            newUserDto.setDepartmentId(1L);
//
//            List<Long> roleIdlist = new ArrayList<>();
//            roleIdlist.add(1000L);
//            newUserDto = systemClient.addUser(newUserDto, roleIdlist);
//            //添加默认的用户组绑定
//            systemClient.addUserGroup(1000L,newUserDto.getUserId());
        }else{
            log.info("用户在系统中已有账号，自动登录");
            password = userDto.getPassword();
        }


        Map<String,String> map = new HashMap<>();
        map.put("grant_type", "password");
        map.put("client_id", "1");
        map.put("client_secret", "e10adc3949ba59abbe56e057f20f883e");
        map.put("username", username);
        map.put("password", password);

        Principal mockPrincipal = new UsernamePasswordAuthenticationToken("1", "1",
                AuthorityUtils.createAuthorityList("ROLE_CLIENT")
        );

        //生成token
        OAuth2AccessToken oAuth2AccessToken = null;
        try {
            oAuth2AccessToken = tokenEndpoint.postAccessToken(mockPrincipal, map).getBody();
        } catch (HttpRequestMethodNotSupportedException e) {
            throw new RuntimeException(e);
        }

        //封装返回数据
        Oauth2TokenDto oauth2TokenDto = Oauth2TokenDto.builder()
                .token(Objects.requireNonNull(oAuth2AccessToken).getValue())
                .refreshToken(oAuth2AccessToken.getRefreshToken().getValue())
                .expiresIn(oAuth2AccessToken.getExpiresIn())
                .tokenHead("Bearer ").build();
        log.info("生成token：{}", JSON.toJSONString(oauth2TokenDto.getToken()));
        log.info("生成refreshToken：{}", JSON.toJSONString(oauth2TokenDto.getRefreshToken()));

        //更新用户登录信息
        systemClient.updateLoginInfoById(userDto.getUserId(), LocalDateTime.now());

        //添加登录日志
        XiotSystemLogDto systemLogDto = new XiotSystemLogDto();
        systemLogDto.setUserId(userDto.getUserId());
        systemLogDto.setUsername(userDto.getUsername());
        systemLogDto.setOperation("用户登录");
        systemLogDto.setTenantId(userDto.getTenantId());
        systemLogDto.setSource((short)OperatorType.LOGIN_LOGOUT.ordinal());
        systemLogDto.setIsBusiness(true);
        systemClient.addLog(systemLogDto);

        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setView(new RedirectView("/#/alert/currentAlert?token=" + oauth2TokenDto.getToken() +
                "&refreshToken=" + oauth2TokenDto.getRefreshToken(), true, false));
        return modelAndView;
    }

    public static String getEmail(String xmlString) {
        String email = null;
        try {
            // 1. 创建DOM解析器
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            DocumentBuilder builder = factory.newDocumentBuilder();

            // 2. 解析XML字符串
            Document doc = builder.parse(new InputSource(new StringReader(xmlString)));

            // 3. 获取所有Attribute节点
            NodeList attributes = doc.getElementsByTagNameNS(
                    "urn:oasis:names:tc:SAML:2.0:assertion",
                    "Attribute");

            // 4. 遍历查找目标属性
            for (int i = 0; i < attributes.getLength(); i++) {
                Element attribute = (Element) attributes.item(i);
                String name = attribute.getAttribute("Name");

                if ("http://schemas.xmlsoap.org/ws/2005/05/identity/claims/emailaddress".equals(name)) {
                    // 5. 提取AttributeValue
                    NodeList values = attribute.getElementsByTagNameNS(
                            "urn:oasis:names:tc:SAML:2.0:assertion",
                            "AttributeValue");

                    if (values.getLength() > 0) {
                        email = values.item(0).getTextContent();
                        log.info("解析出Email为：{}", email);
                        return email;
                    }
                }
            }
            log.error("未解析出Email");

        } catch (Exception e) {
            log.error(e.toString());
            
        }

        return email;
    }
}
