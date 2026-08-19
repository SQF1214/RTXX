package com.goodyear.xiot.system.srv.web.frontend.notice.email;

import com.microsoft.aad.msal4j.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import javax.annotation.Resource;
import java.net.URI;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@EnableScheduling
@Service
@Slf4j
public class MailOauth2Service {

    @Resource
    private MailOauth2Configration mailOauth2Configration;

    ConfidentialClientApplication app;
    String accessToken;
    Date expiresOnDate;
    String homeAccountId;


    @Scheduled(cron = "0 */1 * * * ?")
    private void refresh(){
        if(null == expiresOnDate){
            log.info("expiresOnDate为空，无法刷新token");
            return;
        }

        Date nowDate = new Date();
        Date tenMinAgo = new Date(expiresOnDate.getTime() - 10*60*1000L);
//        Date tenMinAgo = new Date(expiresOnDate.getTime() - 50*60*1000L);

//        log.info("nowDate:{}", nowDate);
//        log.info("tenMinAgo:{}", tenMinAgo);


        if(tenMinAgo.before(nowDate)){
            log.info("时间条件满足，刷新token");
            refreshAccessTokenByHomeAccountId();
        }else {
//            log.info("时间条件未满足，不刷新token");
        }
    }

    /**
     * 根据授权码获取访问令牌
     * @param code 授权码
     * @return 认证结果，包含访问令牌和账户信息
     */
    public String getAccessTokenByCode(String code) {
        try {
            IClientCredential credential = ClientCredentialFactory.createFromSecret(mailOauth2Configration.getClientSecret());
            this.app = ConfidentialClientApplication
                    .builder(mailOauth2Configration.getClientId(), credential)
                    .authority(mailOauth2Configration.getAuthorityUrl())
                    .build();

            final AuthorizationCodeParameters authParams = AuthorizationCodeParameters
                    .builder(code, new URI(mailOauth2Configration.getRedirectUrl()))
                    .scopes(getStandardScopes())
                    .build();

            final IAuthenticationResult result = app.acquireToken(authParams).get();
            accessToken = result.accessToken();
            expiresOnDate = result.expiresOnDate();
            homeAccountId = result.account().homeAccountId();
            log.info("成功获取访问令牌: {}", accessToken);
            log.info("过期时间: {}", expiresOnDate);
            log.info("账户ID: {}", homeAccountId);

            return accessToken;
        } catch (Exception e) { //NOSONAR
            log.error("通过授权码获取访问令牌失败: {}", e.getMessage(), e);
            throw new RuntimeException("获取访问令牌失败", e);
        }
    }

    /**
     * 根据homeAccountId静默获取访问令牌
     * @return 认证结果
     */
    public Boolean refreshAccessTokenByHomeAccountId() {
        try {
            if(null == homeAccountId){
                log.info("homeAccountId为空，无法刷新token");
                return false;
            }

            log.info("开始刷新访问令牌");

            // 根据homeAccountId查找账户
            IAccount account = app.getAccounts().join().stream()
                    .filter(acc -> acc.homeAccountId().equals(homeAccountId))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("未找到对应的账户信息"));

            SilentParameters parameters = SilentParameters.builder(getStandardScopes(), account).build();
            CompletableFuture<IAuthenticationResult> future = app.acquireTokenSilently(parameters);
            IAuthenticationResult result = future.get();

            accessToken = result.accessToken();
            expiresOnDate = result.expiresOnDate();
            homeAccountId = result.account().homeAccountId();
            log.info("刷新访问令牌成功: {}", accessToken);
            log.info("过期时间: {}", expiresOnDate);
            log.info("账户ID: {}", homeAccountId);

            return true;
        } catch (Exception e) { //NOSONAR
            log.error("刷新访问令牌失败: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 发送邮件
     * @return 发送结果
     */
    public String sendEmail(List<String> receivers, String subject, String content) {
        try {
            if(null == accessToken){
                log.info("accessToken为空，无法发送邮件");
                return "failed";
            }

            MailRequest mailRequest = MailRequest.createDefaultMailRequest(receivers, subject, content);
            String mailJson = mailRequest.toJson();
            log.info("准备发送邮件，邮件内容JSON: {}", mailJson);

            WebClient mailClient = WebClient.builder()
                    .baseUrl("https://graph.microsoft.com/v1.0")
                    .build();

            mailClient.post()
                    .uri("/me/sendMail")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header(HttpHeaders.CONTENT_TYPE, "application/json")
                    .bodyValue(mailJson)
                    .retrieve()
                    .toBodilessEntity()
                    .block();

            log.info("邮件发送成功");
            return "success";

        } catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage(), e);
            return "failed";
        }
    }

    /**
     * 获取标准作用域集合
     */
    private Set<String> getStandardScopes() {
        Set<String> scopes = new HashSet<>();
        scopes.add(mailOauth2Configration.getScope());
        scopes.add("offline_access");
        return scopes;
    }

    public static void main(String[] args) {
        Date date = new Date();
        Date tenMinAgo = new Date(date.getTime() - 10*60*1000L);
        System.out.println(date);
        System.out.println(tenMinAgo);
        System.out.println(tenMinAgo.before(date));
    }
}
