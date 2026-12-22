
package com.example.profile.config;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

public class DatabaseMigrator {

    public static void migrate(DataSource dataSource) {

        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db.migration")
                .load();

        flyway.migrate();
    }
}
