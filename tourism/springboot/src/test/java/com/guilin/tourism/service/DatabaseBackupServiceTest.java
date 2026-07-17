package com.guilin.tourism.service;

import com.guilin.tourism.config.DatabaseBackupProperties;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseBackupServiceTest {
    @Test
    void parsesMysqlUrlAndNeverPlacesPasswordInCommand() {
        DatabaseBackupService service = new DatabaseBackupService();
        DatabaseBackupProperties properties = new DatabaseBackupProperties();
        ReflectionTestUtils.setField(service, "properties", properties);
        ReflectionTestUtils.setField(service, "username", "backup_user");
        ReflectionTestUtils.setField(service, "password", "top-secret");

        DatabaseBackupService.ConnectionInfo info = service.parse(
                "jdbc:mysql://127.0.0.1:3307/guilin_tour?useUnicode=true");
        List<String> command = service.command(info, Paths.get("backup.sql.part"));

        assertTrue(command.contains("--host=127.0.0.1"));
        assertTrue(command.contains("--port=3307"));
        assertTrue(command.contains("--user=backup_user"));
        assertTrue(command.contains("guilin_tour"));
        assertFalse(String.join(" ", command).contains("top-secret"));
    }
}
