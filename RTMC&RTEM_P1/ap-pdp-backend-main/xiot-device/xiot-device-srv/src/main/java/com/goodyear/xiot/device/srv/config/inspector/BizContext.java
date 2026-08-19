package com.goodyear.xiot.device.srv.config.inspector;

import java.util.List;

/**
 * @Author 肖扬
 * @Date 2021-11-15 10:23
 **/
public class BizContext {
    private BizContext() {
        throw new IllegalStateException("该类禁止实例化");
    }

    private static final ThreadLocal<Long> THREAD_LOCAL_USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<Long> THREAD_LOCAL_TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> THREAD_LOCAL_ROLE_LIST = new ThreadLocal<>();
    private static final ThreadLocal<List<Long>> THREAD_LOCAL_GROUP_ID_LIST = new ThreadLocal<>();

    public static void setTenantId(Long tenantId) {
        THREAD_LOCAL_TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return THREAD_LOCAL_TENANT_ID.get();
    }

    public static String getTenantIdAsString() {
        return THREAD_LOCAL_TENANT_ID.get() + "";
    }

    public static void setUserId(Long userId) {
        THREAD_LOCAL_USER_ID.set(userId);
    }

    public static Long getUserId() {

        return THREAD_LOCAL_USER_ID.get();
    }

    public static void setRoleList(List<String> roleList) {
        THREAD_LOCAL_ROLE_LIST.set(roleList);
    }

    public static List<String> getRoleList() {
        return THREAD_LOCAL_ROLE_LIST.get();
    }

    public static void setGroupIdList(List<Long> groupIdList) {
        THREAD_LOCAL_GROUP_ID_LIST.set(groupIdList);
    }

    public static List<Long> getGroupIdList() {
        return THREAD_LOCAL_GROUP_ID_LIST.get();
    }

    public static void clear() {
        THREAD_LOCAL_USER_ID.remove();
        THREAD_LOCAL_TENANT_ID.remove();
        THREAD_LOCAL_ROLE_LIST.remove();
        THREAD_LOCAL_GROUP_ID_LIST.remove();
    }
}
