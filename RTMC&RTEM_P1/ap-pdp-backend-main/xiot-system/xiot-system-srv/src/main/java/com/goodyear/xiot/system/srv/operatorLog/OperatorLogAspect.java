package com.goodyear.xiot.system.srv.operatorLog;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.goodyear.xiot.base.utils.BeanCopyUtil;
import com.goodyear.xiot.base.utils.StringUtil;
import com.goodyear.xiot.system.api.log.rpc.ISystemLogRpcApi;
import com.goodyear.xiot.system.api.model.dto.log.XiotSystemLogDto;
import com.goodyear.xiot.system.api.operatorLog.OperatorLog;
import com.goodyear.xiot.system.srv.service.XiotSystemLogService;
import com.goodyear.xiot.system.srv.web.frontend.log.entity.XiotSystemLog;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Aspect
@Component
@Slf4j
public class OperatorLogAspect {

    @Autowired // NOSONAR
    ISystemLogRpcApi systemLogRpcApi;
    @Autowired // NOSONAR
    XiotSystemLogService logService;

    // 配置织入点
    @Pointcut("@annotation(com.goodyear.xiot.system.api.operatorLog.OperatorLog)")
    public void logPointCut() {}

    /**
     * 处理完请求后执行
     *
     * @param joinPoint 切点
     */
    @AfterReturning(pointcut = "logPointCut()", returning = "jsonResult")
    public void doAfterReturning(JoinPoint joinPoint, Object jsonResult)
    {
        handleLog(joinPoint, null, jsonResult);
    }

    /**
     * 拦截异常操作
     *
     * @param joinPoint 切点
     * @param e 异常
     */
    @AfterThrowing(value = "logPointCut()", throwing = "e")
    public void doAfterThrowing(JoinPoint joinPoint, Exception e)
    {
        handleLog(joinPoint, e, null);
    }

    protected void handleLog(final JoinPoint joinPoint, final Exception e, Object jsonResult) {

        try {
            // 获得注解
            OperatorLog controllerLog = getAnnotationLog(joinPoint);
            if (controllerLog == null) {
                return;
            }

            XiotSystemLogDto systemLogDto = new XiotSystemLogDto();
            handleLogData(joinPoint, e, jsonResult, controllerLog, systemLogDto);
            if(!StringUtil.isEmpty(systemLogDto.getUsername())){
                XiotSystemLog systemLog = new XiotSystemLog();
                BeanCopyUtil.copyProperties(systemLogDto, systemLog);
                logService.addLog(systemLog);
            }
        } catch (Exception exception) {
            log.info("统一日志处理异常：" + exception);
        }
    }

    /**
     * 是否存在注解，如果存在就获取
     */
    private OperatorLog getAnnotationLog(JoinPoint joinPoint) throws Exception {
        Signature signature = joinPoint.getSignature();
        MethodSignature methodSignature = (MethodSignature) signature;
        Method method = methodSignature.getMethod();

        if (method != null) {
            return method.getAnnotation(OperatorLog.class);
        }
        return null;
    }


    /**
     * 判断是否需要过滤的对象。
     *
     * @param o 对象信息。
     * @return 如果是需要过滤的对象，则返回true；否则返回false。
     */
    public boolean isFilterObject(final Object o) {
        return o instanceof MultipartFile || o instanceof HttpServletRequest || o instanceof HttpServletResponse;
    }

    public void handleLogData(JoinPoint joinPoint, final Exception e, Object jsonResult, OperatorLog controllerLog, XiotSystemLogDto systemLogDto){
        // 设置方法名称
        String className = joinPoint.getTarget().getClass().getName();
        String methodName = joinPoint.getSignature().getName();
        systemLogDto.setMethod(className + "." + methodName + "()");
        log.debug("统一日志处理,被调用的业务方法为：" + systemLogDto.getMethod());

        if(controllerLog.recordParameter()){
//            //设置请求参数
//            Object[] obj = joinPoint.getArgs();
//            systemLogDto.setParams(JSON.toJSONString(obj));
            //设置返回值
            systemLogDto.setContent(JSON.toJSONString(jsonResult));
        }

        systemLogDto.setIsBusiness(controllerLog.isBusiness());

        // 设置操作
        systemLogDto.setOperation(controllerLog.operation());
        // 设置操作类型
        systemLogDto.setSource((short)controllerLog.operatorType().ordinal());

        //获取RequestAttributes
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (requestAttributes == null) {
            log.error("统一日志处理错误,获取requestAttributes异常,调用统一日志处理的业务方法为：" + systemLogDto.getMethod());
            return;
        }
        //从获取RequestAttributes中获取HttpServletRequest的信息
        HttpServletRequest request = (HttpServletRequest) requestAttributes.resolveReference(RequestAttributes.REFERENCE_REQUEST);
        if (request == null) {
            log.error("统一日志处理错误,获取httpRequest异常,调用统一日志处理的业务方法为：" + systemLogDto.getMethod());
            return;
        }

        //设置IP
        systemLogDto.setIp(request.getRemoteHost());

        // 打印请求头
//        Enumeration<String> headerNames = request.getHeaderNames();
//        while (headerNames.hasMoreElements()) {
//            String name = headerNames.nextElement();
//            log.info("Header: " + name + " = " + request.getHeader(name));
//        }

        Map<String, Object> requestMap = new HashMap<>();
        Map<String, String> paramMap = new HashMap<>();
        // 打印请求参数
        Enumeration<String> paramNames = request.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String name = paramNames.nextElement();
            paramMap.put(name, request.getParameter(name));
        }
        requestMap.put("param", paramMap);
//        log.info("param:{}", JSON.toJSONString(requestMap));

        String body = "[]";
        try {
            request.getReader().lines().collect(Collectors.joining()); //NOSONAR
        } catch (IOException ioException) {
            throw new RuntimeException(ioException);
        } catch (IllegalStateException illegalStateException) {//抓到这个异常，通常是controller中用到了@RequestBody 注解，这个时候记录body参数
            Object[] obj = joinPoint.getArgs();
            try {
                body = JSON.toJSONString(obj);
            }catch (JSONException jsonException){//某些时候，比如上传文件，内容无法解析为json
                body = "[]";
            }
        }
        requestMap.put("body", body);
//        log.info("body:{}", body);

        systemLogDto.setParams(JSON.toJSONString(requestMap));

        //特殊处理用户登录时的日志
        if("com.goodyear.xiot.oauth.controller.AuthController.postAccessToken()".equals(systemLogDto.getMethod())){
            JSONArray jsonArray = JSONArray.parseArray(JSON.toJSONString(joinPoint.getArgs()));
            for(int i=0;i<jsonArray.size();i++){
                JSONObject jsonObject = jsonArray.getJSONObject(i);
                //1.client_id为"1"时，才记录日志，因为这里要记录的是系统操作日志，我们的系统采用oauth2密码模式进行登录，我们自己的web前端传的client_id为1
                //2.grant_type为"password"时，才记录日志，因为这里要记录的是系统操作日志，我们的系统采用oauth2密码模式进行登录，
                // grant_type为"password"时是获取token进行登录，而grant_type为"refresh_token"时是刷新token，不做日志记录
                if(jsonObject.containsKey("grant_type") && jsonObject.containsKey("client_id")){
                    if("password".equals(jsonObject.get("grant_type").toString()) && "1".equals(jsonObject.get("client_id").toString())){
                        systemLogDto.setUsername(jsonObject.get("username").toString());
                    }else{
                        return;
                    }
                }
            }
        }else {
            Long tenantId = null;
            Long userId = null;
            String username = null;
            String userStr = request.getHeader("user");
            if (!StringUtil.isEmpty(userStr)) {
                JSONObject userJsonObject = JSON.parseObject(userStr);
                tenantId = Long.valueOf(userJsonObject.get("tenantId").toString());
                userId = Long.valueOf(userJsonObject.get("userId").toString());
                username = userJsonObject.get("username").toString();
            }else {
                log.error("统一日志处理错误,获取http head中的user参数异常,调用统一日志处理的业务方法为：" + systemLogDto.getMethod());
                return;
            }

            systemLogDto.setTenantId(tenantId);
            //设置userId
            systemLogDto.setUserId(userId);
            //设置username
            if(StringUtil.isEmpty(username)){
                log.error("统一日志处理错误,获取username参数异常,调用统一日志处理的业务方法为：" + systemLogDto.getMethod());
                return;
            }
            systemLogDto.setUsername(username);
        }
    }
}
