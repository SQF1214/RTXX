package com.goodyear.xiot.system.srv.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TableNameHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.baomidou.mybatisplus.extension.toolkit.JdbcUtils;
import lombok.Getter;
import lombok.Setter;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@MapperScan(basePackages = "com.goodyear.xiot.system.srv.mapper.emq", sqlSessionTemplateRef  = "emqSqlSessionTemplate")
public class DataSource2Config {
    private static final String SCHEMA_NAME = "emq";
    @Getter
    @Setter
    @Value("${spring.datasource.emq.jdbc-url}")
    private String url;

    @Bean(name = "emqDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.emq")
    public DataSource testDataSource() {
        return DataSourceBuilder.create().build();
    }

    @Bean(name = "emqSqlSessionFactory")
    public SqlSessionFactory testSqlSessionFactory(@Qualifier("emqDataSource") DataSource dataSource) throws Exception {
        MybatisSqlSessionFactoryBean bean = new MybatisSqlSessionFactoryBean();
        bean.setDataSource(dataSource);
       // bean.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath:emq/*.xml"));
        //设置插件
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        bean.setPlugins(interceptor);
        return bean.getObject();
    }

    @Bean(name = "emqTransactionManager")
    public DataSourceTransactionManager testTransactionManager(@Qualifier("emqDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean(name = "emqSqlSessionTemplate")
    public SqlSessionTemplate testSqlSessionTemplate(@Qualifier("emqSqlSessionFactory") SqlSessionFactory sqlSessionFactory) throws Exception {
        return new SqlSessionTemplate(sqlSessionFactory);
    }
}
