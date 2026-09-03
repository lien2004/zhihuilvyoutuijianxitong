package com.travel.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * AI 模块专用 PostgreSQL 数据源（travel_agent 库）。
 * 业务主库仍是 MySQL（spring.datasource，Spring Boot 自动配置的默认 DataSource，
 * MyBatis-Plus 通过 MybatisPlusConfig 的 @Primary 装配使用它），两库互不干扰；
 * AI 的对话记忆（Spring AI）、会话与任务审计均写入 PG，见 sql/travel_agent_pg.sql。
 */
@Configuration
public class AiDataSourceConfig {

    /** AI 专用数据源 bean 名为 aiDataSource，与自动配置的主数据源区分 */
    @Bean("aiDataSource")
    @ConfigurationProperties("spring.datasource-ai")
    public HikariDataSource aiDataSource() {
        // jdbc-url 由配置绑定注入（HikariCP 标准属性名）
        return new HikariDataSource();
    }

    @Bean
    public JdbcTemplate aiJdbcTemplate(@Qualifier("aiDataSource") HikariDataSource aiDataSource) {
        return new JdbcTemplate(aiDataSource);
    }

    @Bean
    public JdbcClient aiJdbcClient(@Qualifier("aiJdbcTemplate") JdbcTemplate aiJdbcTemplate) {
        return JdbcClient.create(aiJdbcTemplate);
    }
}
