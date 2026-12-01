package ru.sorokin.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;


@Component
public class HibernateProperties {
    private final String driverClass;
    private final String url;
    private final String username;
    private final String password;
    //    private final String dialect;
    private final String hbm2ddlAuto;
    private final String showSql;
    private final String formatSql;
    private final String currentSessionContextClass;

    @Autowired
    public HibernateProperties(
            @Value("${db.driver}") String driverClass,
            @Value("${db.url}") String url,
            @Value("${db.username}") String username,
            @Value("${db.password}") String password,
//            @Value("${db.dialect}") String dialect,
            @Value("${hibernate.hbm2ddl.auto}") String hbm2ddlAuto,
            @Value("${hibernate.show_sql}") String showSql,
            @Value("${hibernate.format_sql}") String formatSql,
            @Value("${hibernate.current_session_context_class}") String currentSessionContextClass
    ) {
        this.driverClass = driverClass;
        this.url = url;
        this.username = username;
        this.password = password;
//        this.dialect = dialect;
        this.hbm2ddlAuto = hbm2ddlAuto;
        this.showSql = showSql;
        this.formatSql = formatSql;
        this.currentSessionContextClass = currentSessionContextClass;
    }

    public String getDriverClass() {
        return driverClass;
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

//    public String getDialect() {
//        return dialect;
//    }

    public String getHbm2ddlAuto() {
        return hbm2ddlAuto;
    }

    public String getShowSql() {
        return showSql;
    }

    public String getFormatSql() {
        return formatSql;
    }

    public String getCurrentSessionContextClass() {
        return currentSessionContextClass;
    }
}
