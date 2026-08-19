package com.goodyear.xiot.device.srv.config.inspector;


import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import com.goodyear.xiot.base.dto.R;
import com.goodyear.xiot.device.srv.entity.XiotDevShare;
import com.goodyear.xiot.device.srv.service.XiotDevShareService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;

/**
 * @Author 肖扬
 * @Date 2021-11-15 10:29
 **/
@Slf4j
@Component("contextInterceptor")
public class ContextInterceptor implements HandlerInterceptor {
    @Resource
    private XiotDevShareService shareService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            log.warn("未映射到方法,url:{}", request.getRequestURL());
            response.sendError(404);
            return false;
        }
        String userStr = request.getHeader("user");
        if (null != userStr) {
            JSONObject userJsonObject = JSON.parseObject(userStr);
            Long userId = Long.valueOf(userJsonObject.get("userId").toString());
            Long tenantId = Long.valueOf(userJsonObject.get("tenantId").toString());
            List<String> roleList = JSON.parseArray(userJsonObject.get("authorities").toString(), String.class);
            List<Long> groupIdList = JSON.parseArray(userJsonObject.get("groupIdList").toString(), Long.class);
            BizContext.setUserId(userId);
            BizContext.setTenantId(tenantId);
            BizContext.setRoleList(roleList);
            BizContext.setGroupIdList(groupIdList);
        } else {
            log.warn("http-head中未找到用户信息，自定义上下文赋值失败");
        }
        //如果是共享接口校验token参数  调用device这边的接口需要加一个前缀
        String uri = "/api/device" + request.getRequestURI();
        if (uri.startsWith("/api/device/dev/share")) {
            Map<String, XiotDevShare> secretMap = shareService.getShareSecret();
            if (secretMap.containsKey(uri)) {
                XiotDevShare xiotDevShare = secretMap.get(uri);
                String token = request.getHeader("token");
                if (StrUtil.isNotBlank(token) && StrUtil.isNotBlank(xiotDevShare.getSecret()) && SecureUtil.md5(xiotDevShare.getSecret()).equals(token)) {
                    return true;
                } else {
                    log.warn("共享接口token校验失败，调用失败");
                    response.setContentType("text/html;charset=UTF-8");
                    response.getOutputStream().write(JSON.toJSONBytes(new R<>(R.FAIL, "接口调用失败：token匹配失败", null)));
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        BizContext.clear();
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
    }
}
