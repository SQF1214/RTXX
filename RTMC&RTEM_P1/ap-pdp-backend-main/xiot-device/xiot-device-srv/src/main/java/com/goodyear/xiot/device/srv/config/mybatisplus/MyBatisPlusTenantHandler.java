package com.goodyear.xiot.device.srv.config.mybatisplus;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.goodyear.xiot.device.srv.config.inspector.BizContext;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.util.Assert;

import java.util.ArrayList;
import java.util.List;

/**
 * 〈功能概述〉<br>
 *
 * @className: MyBatisPlusTenantSqlParser
 * @package: com.goodyear.xiot.device.srv.config
 * @author: fred
 * @date: 2021/12/11 14:19
 */
public class MyBatisPlusTenantHandler implements TenantLineHandler {

    private static final List<String> FILTER_TABLE_LIST = new ArrayList<>();

    static {
        //需要用tenant_id过滤的表
        FILTER_TABLE_LIST.add("xiot_dev_prod_model");
        FILTER_TABLE_LIST.add("xiot_dev_perms");
        FILTER_TABLE_LIST.add("xiot_dev_prod_type");
        FILTER_TABLE_LIST.add("xiot_dev_region_device");
        FILTER_TABLE_LIST.add("xiot_dev_tag_rel");
        FILTER_TABLE_LIST.add("xiot_dev_map_model");
        FILTER_TABLE_LIST.add("xiot_dev_share");
        FILTER_TABLE_LIST.add("ps_monitor_pos");
        FILTER_TABLE_LIST.add("xiot_dev_protocol");
        FILTER_TABLE_LIST.add("ps_monitor_range");
        FILTER_TABLE_LIST.add("xiot_dev_offline");
        FILTER_TABLE_LIST.add("xiot_alarm_log_details");
        FILTER_TABLE_LIST.add("xiot_picture_atta");
        FILTER_TABLE_LIST.add("equipment_configuration");
        FILTER_TABLE_LIST.add("sensor_configuration");
        FILTER_TABLE_LIST.add("data_point_configuration");
        FILTER_TABLE_LIST.add("favorite_user");
        FILTER_TABLE_LIST.add("sku_avg_energy_table");
        FILTER_TABLE_LIST.add("alarm_configuration_details");
        FILTER_TABLE_LIST.add("alarm_configuration");
        FILTER_TABLE_LIST.add("alarm_log");
        FILTER_TABLE_LIST.add("pm_setting");
        FILTER_TABLE_LIST.add("energy_consumption");
        FILTER_TABLE_LIST.add("extruder_status");
        FILTER_TABLE_LIST.add("extruder_data");
        FILTER_TABLE_LIST.add("fault_snapshot");
        FILTER_TABLE_LIST.add("fault_snapshot_detail");
    }

    @Override
    public Expression getTenantId() {
        Long tenantId = BizContext.getTenantId();
        Assert.notNull(tenantId, "业务处理异常：租户id=null");
        return new LongValue(tenantId);
    }

    @Override
    public boolean ignoreTable(String tableName) {
        return FILTER_TABLE_LIST.stream().anyMatch(x -> x.equals(tableName.toLowerCase()));
    }
}
