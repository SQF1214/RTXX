package com.goodyear.xiot.device.srv.config.mybatisplus;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TableNameHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.baomidou.mybatisplus.extension.toolkit.JdbcUtils;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 〈功能概述〉<br>
 *
 * @className: MybatisPlusConfig
 * @package: com.goodyear.xiot.device.srv.config
 * @author: fred
 * @date: 2021/11/16 14:16
 */
@Configuration
public class MyBatisPlusConfig {
    @Getter
    @Setter
    @Value("${spring.datasource.device.url}")
    private String url;
    public static final Map<String, TableNameHandler> TABLE_NAME_HANDLER_MAP = new HashMap<>();


    @Bean
    public MybatisPlusInterceptor paginationInterceptor() {
        DbType dbType = JdbcUtils.getDbType(url);
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();

        //这里要先添加租户插件，再添加分页插件，否则调用service的.page()方法时，计算count 不会附加tenant_id筛选条件
        //添加租户插件
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new MyBatisPlusTenantHandler()));
        //添加分页插件
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(dbType));

        return interceptor;
    }

}
