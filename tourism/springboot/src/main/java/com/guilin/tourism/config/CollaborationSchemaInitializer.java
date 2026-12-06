package com.guilin.tourism.config;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import javax.annotation.Resource;
import javax.sql.DataSource;
@Component
@ConditionalOnProperty(name="collaboration.schema.init",havingValue="true")
public class CollaborationSchemaInitializer implements ApplicationRunner {
 @Resource private DataSource dataSource;
 public void run(ApplicationArguments args) { new ResourceDatabasePopulator(new ClassPathResource("db/migration/V20260923__trip_collaboration.sql")).execute(dataSource); org.slf4j.LoggerFactory.getLogger(getClass()).info("Collaboration schema initialized"); }
}
