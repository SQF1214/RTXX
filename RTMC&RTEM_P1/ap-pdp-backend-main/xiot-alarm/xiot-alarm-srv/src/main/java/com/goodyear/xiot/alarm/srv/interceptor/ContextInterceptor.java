package com.goodyear.xiot.alarm.srv.interceptor;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @Author 肖扬
 * @Date 2021-11-15 10:29
 **/
@Slf4j
@NoArgsConstructor
public class ContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {

        if (!(handler instanceof HandlerMethod)) {
            log.info("未映射到方法,url:{}", request.getRequestURL());
            return false;
        }

        String userStr = request.getHeader("user");
        if(null != userStr){
            JSONObject userJsonObject = JSON.parseObject(userStr);
            Long userId = Long.valueOf(userJsonObject.get("userId").toString());
            Long tenantId = Long.valueOf(userJsonObject.get("tenantId").toString());
            List<String> roleList = JSONArray.parseArray(userJsonObject.get("authorities").toString(), String.class);
            List<Long> groupIdList = JSONArray.parseArray(userJsonObject.get("groupIdList").toString(), Long.class);

            BizContext.setUserId(userId);
            BizContext.setTenantId(tenantId);
            BizContext.setRoleList(roleList);
            BizContext.setGroupIdList(groupIdList);
        }else{
            log.info("http-head中未找到用户信息，自定义上下文赋值失败");
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        BizContext.clear();
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
    }
}
