package com.guilin.tourism.service;

import com.guilin.tourism.config.DatabaseBackupProperties;
import com.guilin.tourism.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DatabaseBackupService {
    private static final Logger log = LoggerFactory.getLogger(DatabaseBackupService.class);
    private static final Pattern MYSQL_URL = Pattern.compile(
            "^jdbc:mysql://([^/:?#]+)(?::(\\d+))?/([^?]+)(?:\\?.*)?$");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    @Resource private DatabaseBackupProperties properties;
    @Resource private SecurityAuditService auditService;
    @Value("${spring.datasource.url}") private String datasourceUrl;
    @Value("${spring.datasource.username}") private String username;
    @Value("${spring.datasource.password:}") private String password;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile LocalDateTime lastSuccessAt;
    private volatile String lastFileName;
    private volatile String lastError;

    @Scheduled(cron = "${backup.database.cron:0 0 2 * * ?}")
    public void scheduledBackup() {
        if (!properties.isEnabled()) return;
        try {
            backupNow();
            auditService.recordSystem("BACKUP_SUCCESS", "INFO", true, "定时数据库备份完成");
        } catch (RuntimeException e) {
            auditService.recordSystem("BACKUP_FAILED", "CRITICAL", false, "定时数据库备份失败");
            log.error("Scheduled database backup failed: {}", e.getClass().getSimpleName());
        }
    }

    public Map<String, Object> backupNow() {
        if (!running.compareAndSet(false, true)) {
            throw new BusinessException(409, "数据库备份正在执行，请稍后再试");
        }
        Path partial = null;
        Path errorFile = null;
        try {
            ConnectionInfo info = parse(datasourceUrl);
            Path directory = Paths.get(properties.getDirectory()).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            String baseName = safeFilePart(info.database) + "_" + LocalDateTime.now().format(FILE_TIME);
            Path target = directory.resolve(baseName + ".sql").normalize();
            partial = directory.resolve(baseName + ".sql.part").normalize();
            errorFile = directory.resolve(baseName + ".error.tmp").normalize();
            ensureInside(directory, target);
            ensureInside(directory, partial);

            List<String> command = command(info, partial);
            ProcessBuilder builder = new ProcessBuilder(command);
            if (password != null && !password.isEmpty()) builder.environment().put("MYSQL_PWD", password);
            builder.redirectErrorStream(true);
            builder.redirectOutput(errorFile.toFile());
            Process process = builder.start();
            boolean finished = process.waitFor(Math.max(1, properties.getTimeoutMinutes()), TimeUnit.MINUTES);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException(500, "数据库备份超时");
            }
            if (process.exitValue() != 0 || !Files.exists(partial) || Files.size(partial) == 0) {
                String reason = readLimited(errorFile, 300);
                throw new BusinessException(500, reason.isEmpty() ? "mysqldump执行失败" : "mysqldump执行失败");
            }
            try {
                Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(partial, target, StandardCopyOption.REPLACE_EXISTING);
            }
            lastSuccessAt = LocalDateTime.now();
            lastFileName = target.getFileName().toString();
            lastError = null;
            cleanupExpired(directory);

            Map<String, Object> result = new LinkedHashMap<>();
            result.put("fileName", lastFileName);
            result.put("size", Files.size(target));
            result.put("finishedAt", lastSuccessAt);
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            lastError = "备份任务被中断";
            throw new BusinessException(500, lastError);
        } catch (IOException e) {
            lastError = "备份工具或目录不可用";
            throw new BusinessException(500, lastError);
        } catch (RuntimeException e) {
            lastError = e instanceof BusinessException ? e.getMessage() : "数据库备份失败";
            throw e;
        } finally {
            deleteQuietly(partial);
            deleteQuietly(errorFile);
            running.set(false);
        }
    }

    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("scheduledEnabled", properties.isEnabled());
        result.put("running", running.get());
        result.put("retentionDays", properties.getRetentionDays());
        result.put("lastSuccessAt", lastSuccessAt);
        result.put("lastFileName", lastFileName);
        result.put("lastError", lastError);
        return result;
    }

    List<String> command(ConnectionInfo info, Path resultFile) {
        return Arrays.asList(
                properties.getMysqldumpPath(),
                "--host=" + info.host,
                "--port=" + info.port,
                "--user=" + username,
                "--single-transaction",
                "--routines",
                "--events",
                "--triggers",
                "--no-tablespaces",
                "--default-character-set=utf8mb4",
                "--result-file=" + resultFile.toAbsolutePath(),
                info.database
        );
    }

    ConnectionInfo parse(String url) {
        Matcher matcher = MYSQL_URL.matcher(url == null ? "" : url.trim());
        if (!matcher.matches()) throw new BusinessException(500, "数据库连接地址无法用于备份");
        return new ConnectionInfo(matcher.group(1),
                matcher.group(2) == null ? 3306 : Integer.parseInt(matcher.group(2)), matcher.group(3));
    }

    private void cleanupExpired(Path directory) throws IOException {
        int days = Math.max(1, properties.getRetentionDays());
        FileTime cutoff = FileTime.fromMillis(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days));
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*.sql")) {
            for (Path file : stream) {
                if (Files.isRegularFile(file) && Files.getLastModifiedTime(file).compareTo(cutoff) < 0) {
                    Files.deleteIfExists(file);
                }
            }
        }
    }

    private String readLimited(Path file, int max) {
        if (file == null || !Files.exists(file)) return "";
        try {
            byte[] bytes = Files.readAllBytes(file);
            String value = new String(bytes, StandardCharsets.UTF_8).replaceAll("[\\r\\n]+", " ").trim();
            return value.length() <= max ? value : value.substring(0, max);
        } catch (IOException ignored) {
            return "";
        }
    }

    private void ensureInside(Path directory, Path file) {
        if (!file.startsWith(directory)) throw new BusinessException(500, "备份目录不安全");
    }

    private String safeFilePart(String value) {
        return value.replaceAll("[^A-Za-z0-9_-]", "_");
    }

    private void deleteQuietly(Path path) {
        if (path == null) return;
        try { Files.deleteIfExists(path); } catch (IOException ignored) { }
    }

    static final class ConnectionInfo {
        final String host;
        final int port;
        final String database;
        ConnectionInfo(String host, int port, String database) {
            this.host = host; this.port = port; this.database = database;
        }
    }
}
