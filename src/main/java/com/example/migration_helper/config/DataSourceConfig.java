package com.example.migration_helper.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

@Configuration
public class DataSourceConfig {

    @Value("${source.datasource.url}")
    private String srcUrl;
    @Value("${source.datasource.username}")
    private String srcUser;
    @Value("${source.datasource.password}")
    private String srcPass;
    @Value("${source.datasource.driver-class-name}")
    private String srcDriver;

    @Value("${spring.datasource.url}")
    private String tgtUrl;
    @Value("${spring.datasource.username}")
    private String tgtUser;
    @Value("${spring.datasource.password}")
    private String tgtPass;
    @Value("${spring.datasource.driver-class-name}")
    private String tgtDriver;

    @Bean(name = "sourceDataSource")
    public DataSource sourceDataSource() {
        return DataSourceBuilder.create()
                .driverClassName(srcDriver)
                .url(srcUrl)
                .username(srcUser)
                .password(srcPass)
                .build();
    }

    @Primary
    @Bean(name = "targetDataSource")
    public DataSource targetDataSource() {
        return DataSourceBuilder.create()
                .driverClassName(tgtDriver)
                .url(tgtUrl)
                .username(tgtUser)
                .password(tgtPass)
                .build();
    }

    @Bean(name = "sourceJdbc")
    public JdbcTemplate sourceJdbcTemplate(@Qualifier("sourceDataSource") DataSource sourceDataSource) {
        return new JdbcTemplate(sourceDataSource);
    }

    @Bean(name = "targetJdbc")
    public JdbcTemplate targetJdbcTemplate(@Qualifier("targetDataSource") DataSource targetDataSource) {
        return new JdbcTemplate(targetDataSource);
    }
}
