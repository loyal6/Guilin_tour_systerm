package com.guilin.tourism.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "backup.database")
public class DatabaseBackupProperties {
    private boolean enabled = false;
    private String directory = "./backups";
    private int retentionDays = 7;
    private int timeoutMinutes = 10;
    private String mysqldumpPath = "mysqldump";
}
