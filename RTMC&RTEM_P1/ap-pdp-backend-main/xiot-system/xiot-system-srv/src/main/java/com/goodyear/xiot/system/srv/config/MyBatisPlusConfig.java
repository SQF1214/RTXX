package com.goodyear.xiot.system.srv.config;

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
 * @Author 肖扬
 * @Date 2021-11-15 10:17
 **/
@Configuration
public class MyBatisPlusConfig {
    @Getter
    @Setter
    @Value("${spring.datasource.system.jdbc-url}")
    private String url;
    public static final Map<String, TableNameHandler> TABLE_NAME_HANDLER_MAP = new HashMap<>();


    @Bean
    public MybatisPlusInterceptor mybatisInterceptor() {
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