package com.goodyear.xiot.system.srv.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import com.goodyear.xiot.system.srv.interceptor.BizContext;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author 肖扬
 * @Date 2021-11-15 10:19
 **/
@Slf4j
public class MyBatisPlusTenantHandler implements TenantLineHandler {

    /**
     * 多租户id
     */
    private static final String TENANT_ID_COLUMN_NAME = "tenant_id";

    private static final List<String> FILTER_TABLE_LIST = new ArrayList<>();

    static {
        //不需要用tenant_id过滤的表
        FILTER_TABLE_LIST.add("xiot_system_tenant");
        FILTER_TABLE_LIST.add("xiot_system_user_role");
        FILTER_TABLE_LIST.add("xiot_system_usergroup_user");
        FILTER_TABLE_LIST.add("xiot_system_menu");
        FILTER_TABLE_LIST.add("xiot_system_message");
        FILTER_TABLE_LIST.add("xiot_system_role_menu");
        FILTER_TABLE_LIST.add("xiot_system_app_account");
        FILTER_TABLE_LIST.add("xiot_system_dict");
        FILTER_TABLE_LIST.add("xiot_notice_send_log");
        FILTER_TABLE_LIST.add("xiot_system_data_pub");
        FILTER_TABLE_LIST.add("user_alert_permission");
        FILTER_TABLE_LIST.add("operation_panel_log");
        FILTER_TABLE_LIST.add("team_change_log");
        FILTER_TABLE_LIST.add("work_team");
        FILTER_TABLE_LIST.add("work_team_user");

    }


    @Override
    public Expression getTenantId() {
        Long tenantId = BizContext.getTenantId();
        log.info("当前租户为{}", tenantId);
        return new LongValue(tenantId);
    }

    @Override
    public String getTenantIdColumn() {
        return TENANT_ID_COLUMN_NAME;
    }

    @Override
    public boolean ignoreTable(String tableName) {
        return FILTER_TABLE_LIST.stream().anyMatch(x -> x.equals(tableName.toLowerCase()));
    }

}
