package ru.sorokin.config;

import org.hibernate.SessionFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import ru.sorokin.account.Account;
import ru.sorokin.user.User;

import java.util.Scanner;

@Configuration
@PropertySource("classpath:application.properties")
public class ApplicationConfiguration {
    @Bean
    public Scanner scanner() {
        return new Scanner(System.in);
    }

    @Bean
    public SessionFactory sessionFactory(HibernateProperties hibernateProperties) {
        org.hibernate.cfg.Configuration configuration = new org.hibernate.cfg.Configuration();

        configuration
                .addAnnotatedClass(User.class)
                .addAnnotatedClass(Account.class)
                // hibernate.connection.[driver_class|url|username|password] deprecated -> jakarta.persistence.jdbc.[driver|url|user|password]
                .setProperty("jakarta.persistence.jdbc.driver", hibernateProperties.getDriverClass())
                .setProperty("jakarta.persistence.jdbc.url", hibernateProperties.getUrl())
                .setProperty("jakarta.persistence.jdbc.user", hibernateProperties.getUsername())
                .setProperty("jakarta.persistence.jdbc.password", hibernateProperties.getPassword())
                /*
                    WARN: HHH90000025: PostgreSQLDialect does not need to be specified explicitly using 'hibernate.dialect'
                    (remove the property setting and it will be selected by default)
                 */
//                .setProperty("hibernate.dialect", hibernateProperties.getDialect())
                .setProperty("hibernate.hbm2ddl.auto", hibernateProperties.getHbm2ddlAuto())
                .setProperty("hibernate.current_session_context_class", hibernateProperties.getCurrentSessionContextClass())
                .setProperty("hibernate.show_sql", hibernateProperties.getShowSql())
                .setProperty("hibernate.format_sql", hibernateProperties.getFormatSql());

        return configuration.buildSessionFactory();
    }
}
