package com.goodyear.xiot.device.srv.config.inspector;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

import java.util.List;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/4/7 14:35
 **/
@Activate(group = CommonConstants.PROVIDER)
@Slf4j
public class DubboHeaderFilter implements Filter {
    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String userStr = RpcContext.getContext().getAttachment("user");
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
        return invoker.invoke(invocation);
    }
}
