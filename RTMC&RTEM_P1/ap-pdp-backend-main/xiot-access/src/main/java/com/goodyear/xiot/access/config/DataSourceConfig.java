//package com.goodyear.xiot.access.config;
//
//import org.springframework.boot.context.properties.ConfigurationProperties;
//import org.springframework.boot.jdbc.DataSourceBuilder;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//import javax.sql.DataSource;
//
//import com.zaxxer.hikari.HikariDataSource;
//
//@Configuration
//public class DataSourceConfig {
//
//    @Bean
//    @ConfigurationProperties(prefix = "spring.datasource.hikari")
//    public DataSource redshiftDataSource() {
//        HikariDataSource dataSource = new HikariDataSource();
//        dataSource.setJdbcUrl("jdbc:postgresql://gy-ap-pdp-redshit.467410558629.us-east-1.redshift-serverless.amazonaws.com:5439/dev");
//        //dataSource.setJdbcUrl("jdbc:postgresql://localhost:5439/dev");
//        dataSource.setUsername("admin");
//        dataSource.setPassword("Goodyear123");
//        dataSource.setDriverClassName("org.postgresql.Driver");
//        return dataSource;
//    }
//}