package com.goodyear.xiot.alarm.srv.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import lombok.Getter;
import lombok.Setter;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.Resource;
import javax.sql.DataSource;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2024/1/30 16:50
 **/
@Configuration
public class DataSourceConfig {
    //使用MybatisPlusAutoConfiguration 可以读取yml配置文件里面的项
    @Resource
    private MybatisPlusAutoConfiguration mybatisPlusAutoConfiguration;
    private static final String SCHEMA_NAME = "xiot_alarm";
    @Getter
    @Setter
    @Value("${spring.datasource.url}")
    private String url;


    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
        return mybatisPlusAutoConfiguration.sqlSessionFactory(dataSource);
    }
}
