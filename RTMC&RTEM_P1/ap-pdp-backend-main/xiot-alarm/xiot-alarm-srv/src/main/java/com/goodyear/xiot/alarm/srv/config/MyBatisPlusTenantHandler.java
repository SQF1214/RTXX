package com.goodyear.xiot.alarm.srv.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.goodyear.xiot.alarm.srv.interceptor.BizContext;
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
        FILTER_TABLE_LIST.add("alarm_configuration");
        FILTER_TABLE_LIST.add("alarm_configuration_details");
        FILTER_TABLE_LIST.add("alarm_control");
        FILTER_TABLE_LIST.add("alarm_log");
        FILTER_TABLE_LIST.add("alarm_log_details");
        FILTER_TABLE_LIST.add("alarm_notice_configuration");
        FILTER_TABLE_LIST.add("alarm_notice_configuration_details");
        FILTER_TABLE_LIST.add("equipment_configuration");

        FILTER_TABLE_LIST.add("alarm_failure_mode");
        FILTER_TABLE_LIST.add("alarm_guidance_file");

        FILTER_TABLE_LIST.add("sensor_configuration");
        FILTER_TABLE_LIST.add("alarm_audio_file");
        FILTER_TABLE_LIST.add("extruder_data");
        FILTER_TABLE_LIST.add("date_series");
        FILTER_TABLE_LIST.add("analyze_card_conf");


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
