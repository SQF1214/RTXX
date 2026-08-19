package com.goodyear.xiot.device.srv.config.datasource;

import com.alibaba.druid.pool.DruidDataSource;
import com.alibaba.druid.spring.boot.autoconfigure.DruidDataSourceBuilder;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.autoconfigure.SpringBootVFS;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.core.incrementer.IKeyGenerator;
import com.baomidou.mybatisplus.core.incrementer.IdentifierGenerator;
import com.baomidou.mybatisplus.core.injector.ISqlInjector;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.handler.TableNameHandler;
import com.baomidou.mybatisplus.extension.plugins.inner.DynamicTableNameInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.baomidou.mybatisplus.extension.toolkit.JdbcUtils;
import com.goodyear.xiot.device.srv.config.mybatisplus.MyBatisPlusConfig;
import com.goodyear.xiot.device.srv.config.mybatisplus.MyBatisPlusConfig;
import lombok.Data;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * @author 余卫青
 * @version 1.0.0
 * @date 2022/4/12 17:24
 **/
public class DataSourceConfig {

    private static DataSource createDataSource(String username, String password, String url, String driverClassName) {
        DruidDataSource dataSource = DruidDataSourceBuilder.create().build();
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setUrl(url);
        dataSource.setDriverClassName(driverClassName);
        return dataSource;
    }

    @Configuration
    @MapperScan(basePackages = "com.goodyear.xiot.device.srv.mapper", sqlSessionTemplateRef = "sqlSessionTemplate")
    @Data
    @ConfigurationProperties(prefix = "spring.datasource.device")
    public static class DeviceDataSource {
        private String url;
        private String username;
        private String password;
        private String driverClassName;
        //使用MybatisPlusAutoConfiguration 可以读取yml配置文件里面的项
        @Resource
        private MybatisPlusAutoConfiguration mybatisPlusAutoConfiguration;
        private static final String SCHEMA_NAME = "xiot_device";


        @Bean
        @Primary
        public DataSource deviceDatasource() {
            return createDataSource(username, password, url, driverClassName);
        }

        @Bean
        @Primary
        public SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
            return mybatisPlusAutoConfiguration.sqlSessionFactory(dataSource);
        }

        @Bean
        @Primary
        public SqlSessionTemplate sqlSessionTemplate(SqlSessionFactory sqlSessionFactory) {
            return mybatisPlusAutoConfiguration.sqlSessionTemplate(sqlSessionFactory);
        }

        @Bean
        @Primary
        public DataSourceTransactionManager dataSourceTransactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
    }

    @Configuration
    @MapperScan(basePackages = "com.goodyear.xiot.device.srv.emq.mapper", sqlSessionTemplateRef = "emqSqlSessionTemplate")
    @ConfigurationProperties(prefix = "spring.datasource.emq")
    @Data
    public static class emqDataSource {
        @Resource
        private final ApplicationContext applicationContext;
        private String url;
        private String username;
        private String password;
        private String driverClassName;
        private static final String SCHEMA_NAME = "emq";


        @Bean(name = "emqDatasource")
        public DataSource emqDatasource() {
            return createDataSource(username, password, url, driverClassName);
        }

        @Bean(name = "emqSqlSessionFactory")
        public SqlSessionFactory emqSqlSessionFactory(@Qualifier("emqDatasource") DataSource dataSource) throws Exception {
            MybatisSqlSessionFactoryBean factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(dataSource);
            factory.setVfs(SpringBootVFS.class);
            //设置configuration
            //MybatisConfiguration configuration = new MybatisConfiguration();
            //logImpl 是共用的会覆盖配置文件里面的，无需额外设置
            //configuration.setLogImpl(StdOutImpl.class);
            //factory.setConfiguration(configuration);
            //设备 global-config
            GlobalConfig globalConfig = GlobalConfigUtils.defaults();
            this.getBeanThen(MetaObjectHandler.class, globalConfig::setMetaObjectHandler);
            this.getBeanThen(IKeyGenerator.class, i -> globalConfig.getDbConfig().setKeyGenerator(i));
            this.getBeanThen(ISqlInjector.class, globalConfig::setSqlInjector);
            this.getBeanThen(IdentifierGenerator.class, globalConfig::setIdentifierGenerator);
            factory.setGlobalConfig(globalConfig);
            //设置xml文件位置
            factory.setMapperLocations(new PathMatchingResourcePatternResolver().getResources("classpath*:/mapper/emq/*.xml"));
            //设置插件
            MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
            factory.setPlugins(interceptor);
            return factory.getObject();
        }

        private <T> void getBeanThen(Class<T> clazz, Consumer<T> consumer) {
            if (this.applicationContext.getBeanNamesForType(clazz, false, false).length > 0) {
                consumer.accept(this.applicationContext.getBean(clazz));
            }
        }

        @Bean(name = "emqTransactionManager")
        public DataSourceTransactionManager emqTransactionManager(@Qualifier("emqDatasource") DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }

        @Bean(name = "emqSqlSessionTemplate")
        public SqlSessionTemplate emqSqlSessionTemplate(@Qualifier("emqSqlSessionFactory") SqlSessionFactory sqlSessionFactory) {
            return new SqlSessionTemplate(sqlSessionFactory);
        }
    }

}
