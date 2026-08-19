package com.goodyear.xiot.device.srv.config.mybatisplus;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ReflectUtil;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import com.goodyear.xiot.system.api.service.ISystemRpcApi;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.resultset.DefaultResultSetHandler;
import org.apache.ibatis.executor.resultset.ResultSetHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.sql.Statement;
import java.util.*;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/23 10:27
 * 拦截需要通过用户id查询到用户名称的查询方法
 * 返回的对象需要有 createBy字段和 username 字段
 * createBy  用户id
 * username 用户名称
 **/
@Component
@Intercepts({@Signature(type = ResultSetHandler.class, method = "handleResultSets", args = {Statement.class})})
@Slf4j
public class SearchUserNameInterceptor implements Interceptor {
    @Resource
    @Lazy
    private ISystemRpcApi systemRpcApi;
    private static Set<String> needHandle = new HashSet<>();
    private static Map<Long, String> cacheUserMap = new HashMap<>();

    static {
        needHandle.add("com.goodyear.xiot.device.srv.mapper.PsMonitorRangeMapper.selectByRangeParentId");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.PsMonitorRangeMapper.getExportRange");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper.getPage");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper.getExportDevice");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.XiotDevDeviceMapper.deviceShare");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.XiotDevServiceLogMapper.page");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.ProtocolMapper.getPage");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper.getPage");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.PsMonitorPosMapper.getExportPos");
        needHandle.add("com.goodyear.xiot.device.srv.mapper.XiotDevicePosTransferMapper.getAll");
    }

    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        DefaultResultSetHandler resultSetHandler = PluginUtils.realTarget(invocation.getTarget());
        MetaObject metaObject = SystemMetaObject.forObject(resultSetHandler);
        MappedStatement ms = (MappedStatement) metaObject.getValue("mappedStatement");
        if (ms != null && needHandle.contains(ms.getId())) {
            List<Object> result = (List<Object>) invocation.proceed();
            if (CollectionUtil.isNotEmpty(result)) {
                Class<?> targetClass = result.get(0).getClass();
                Method getCreateByMethod = ReflectUtil.getMethodByName(targetClass, "getCreateBy");
                Method setUserNameMethod = ReflectUtil.getMethodByName(targetClass, "setUsername");
                if (getCreateByMethod == null) {
                    log.warn("方法{} 的返回类型缺少getCreateBy方法 设置username失败", ms.getId());
                } else if (setUserNameMethod == null) {
                    log.warn("方法{} 的返回类型缺少setUsername方法 设置username失败", ms.getId());
                } else {
                    for (Object e : result) {
                        Long userId = (Long) getCreateByMethod.invoke(e);
                        if (userId != null) {
                            String username = cacheUserMap.get(userId);
                            if (username == null) {
                                log.info("SearchUserNameInterceptor 查询userId={}对应的用户名", userId);
                                username = systemRpcApi.getNameById(Collections.singleton(userId)).getData().get(userId);
                                cacheUserMap.put(userId, username);
                            }
                            setUserNameMethod.invoke(e, cacheUserMap.get(userId));
                        }
                    }
                }
            }
            return result;
        } else {
            return invocation.proceed();
        }
    }
}


