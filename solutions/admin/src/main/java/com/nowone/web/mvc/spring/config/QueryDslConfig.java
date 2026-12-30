package com.nowone.web.mvc.spring.config;

import com.querydsl.sql.CUBRIDTemplates;
import com.querydsl.sql.DB2Templates;
import com.querydsl.sql.DerbyTemplates;
import com.querydsl.sql.FirebirdTemplates;
import com.querydsl.sql.H2Templates;
import com.querydsl.sql.HSQLDBTemplates;
import com.querydsl.sql.MySQLTemplates;
import com.querydsl.sql.OracleTemplates;
import com.querydsl.sql.PostgreSQLTemplates;
import com.querydsl.sql.SQLServer2005Templates;
import com.querydsl.sql.SQLServer2008Templates;
import com.querydsl.sql.SQLServer2012Templates;
import com.querydsl.sql.SQLServerTemplates;
import com.querydsl.sql.SQLTemplates;
import com.querydsl.sql.SQLiteTemplates;
import com.querydsl.sql.TeradataTemplates;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration("queryDslConfig")
public class QueryDslConfig {

    @Value("${custapp.querydsl.dbname:h2}")
    private String dbname = "h2";

    /*
    public com.querydsl.sql.Configuration querydslConfiguration() {
        SQLTemplates templates = H2Templates.builder().build();
        com.querydsl.sql.Configuration configuration = new com.querydsl.sql.Configuration(templates);
        configuration.setExceptionTranslator(new SpringExceptionTranslator());
        //configuration.register(new DateTimeType());
        //configuration.register(new LocalDateType());
        return configuration;
    }
    */

    /*
    @Bean
    SQLQueryFactory queryFactory() {

    	SQLQuery query = new SQLQueryImpl;

    	SQLQuery query = SQLQuery(SQLTemplates templates)

    	SQLTemplates templates = H2Templates.builder().build();
        SpringConnectionProvider provider = new SpringConnectionProvider(null);
        return new SQLQueryFactory(templates, provider);
    }
    */

    @Bean(name = "queryDslSQLTemplates")
    protected SQLTemplates queryDslSQLTemplates() {

        if ("Oracle".equalsIgnoreCase(dbname)) {
            return OracleTemplates.builder().build();
        } else if ("MySQL".equalsIgnoreCase(dbname) || "mariadb".equalsIgnoreCase(dbname)) {
            return MySQLTemplates.builder().build();
        } else if ("PostgreSQL".equalsIgnoreCase(dbname)) {
            return PostgreSQLTemplates.builder().build();
        } else if ("SQLServer".equalsIgnoreCase(dbname)) {
            return SQLServerTemplates.builder().build();
        } else if ("SQLServer2005".equalsIgnoreCase(dbname)) {
            return SQLServer2005Templates.builder().build();
        } else if ("SQLServer2008".equalsIgnoreCase(dbname)) {
            return SQLServer2008Templates.builder().build();
        } else if ("SQLServer2012".equalsIgnoreCase(dbname)) {
            return SQLServer2012Templates.builder().build();
        } else if ("SQLite".equalsIgnoreCase(dbname)) {
            return SQLiteTemplates.builder().build();
        } else if ("CUBRID".equalsIgnoreCase(dbname)) {
            return CUBRIDTemplates.builder().build();
        } else if ("DB2".equalsIgnoreCase(dbname)) {
            return DB2Templates.builder().build();
        } else if ("Derby".equalsIgnoreCase(dbname)) {
            return DerbyTemplates.builder().build();
        } else if ("Firebird".equalsIgnoreCase(dbname)) {
            return FirebirdTemplates.builder().build();
        } else if ("HSQLDB".equalsIgnoreCase(dbname)) {
            return HSQLDBTemplates.builder().build();
        } else if ("Teradata".equalsIgnoreCase(dbname)) {
            return TeradataTemplates.builder().build();
        } else {
            return H2Templates.builder().build();
        }
    }

    /*
    @Bean
    public SQLQueryFactory queryFactory() {

    	//SQLTemplates templates = H2Templates.builder().build();

    	SQLTemplates templates = OracleTemplates.builder().build();

    	QPerson customer = QPerson.person;
    	SQLQuery<?> query = new SQLQuery<Void>(templates);
    	String queryString = query.select(customer.id, customer.firstname)
    			.from(customer)
    		    .where(customer.firstname.eq("Bob"))
    		    .limit(10)
    		    .offset(5)
    		    .getSQL().getSQL();

    	System.out.println(queryString);



        SpringConnectionProvider provider = new SpringConnectionProvider(null);
        return new SQLQueryFactory(templates, provider);
    }
    */

}
