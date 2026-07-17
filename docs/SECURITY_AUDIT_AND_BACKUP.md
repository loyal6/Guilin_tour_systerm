# 安全审计与数据库备份

## 1. 安全审计日志

### 功能

- 记录登录成功/失败、无效令牌、越权访问、后台写操作、未处理系统异常、备份成功/失败。
- 保存事件类型、级别、结果、用户、角色、来源 IP、请求方法、请求路径、摘要、`traceId` 和时间。
- 不保存请求体、密码、Token、邮箱验证码、数据库密码或异常堆栈。
- 管理员可按事件、级别、账号、IP 和时间分页回溯；风险定位按事件、IP、账号聚合，连续登录失败达到 3 次后提示核查。
- 审计记录默认保留 90 天，每天 03:30 清理过期数据。

### 代码定位

- 表结构：`tourism/database/security_operations_20260716.sql`
- 实体与 Mapper：`SecurityAuditLog.java`、`SecurityAuditLogMapper.java`
- 记录、查询、汇总和风险定位：`SecurityAuditService.java`
- 写操作自动记录：`SecurityAuditInterceptor.java`
- 无效令牌与越权记录：`AuthInterceptor.java`、`RoleGuardInterceptor.java`
- 登录与系统异常记录：`AuthController.java`、`GlobalExceptionHandler.java`
- 管理员接口：`SecurityOperationsController.java`
- 后台页面：`tourism/admin/src/views/Security.vue`，菜单“安全中心”。

### 管理员接口

- `GET /api/security/audit-logs`：分页回溯。
- `GET /api/security/audit-summary?hours=24`：事件汇总。
- `GET /api/security/risks?hours=24`：可疑事件聚合与定位建议。

定位时先看事件类型、账号和 IP，再用 `traceId`、请求路径及发生时间关联同一时刻的服务器日志。审计日志只能辅助判断，不能替代主机、反向代理和数据库日志。

## 2. 数据库定时备份

### 功能

- 使用 MySQL 官方 `mysqldump` 创建一致性 SQL 备份，默认每天 02:00 执行。
- 定时备份默认关闭，避免未安装工具时影响本地启动；管理员仍可在安全中心手动验证。
- 密码只放入子进程环境变量 `MYSQL_PWD`，不会出现在命令参数、响应或日志中。
- 先写 `.part` 临时文件，成功后再改名；失败文件会删除。
- 默认保留 7 天，只清理配置目录下过期的 `.sql` 文件；备份目录已加入 `.gitignore`。
- 同一时间只允许一个备份任务运行。

### 代码定位

- 调度和执行：`DatabaseBackupService.java`
- 配置对象：`DatabaseBackupProperties.java`
- 调度开关：`TourismApplication.java` 的 `@EnableScheduling`
- 管理接口：`GET /api/security/backups/status`、`POST /api/security/backups/run`
- 配置示例：`application-example.yml`、根目录 `.env.example`

### 启用步骤

1. 安装与 MySQL 8 匹配的 `mysqldump`，将 `MYSQLDUMP_PATH` 配置为其绝对路径。
2. 将 `DB_BACKUP_DIRECTORY` 指向仅服务账号可读写、且不在 Web 静态目录内的绝对路径。
3. 设置 `DB_BACKUP_ENABLED=true`；按需要调整 Cron、保留天数和超时时间。
4. 以管理员登录后台“安全中心”，先执行一次“立即备份”，确认文件非空。
5. 在隔离测试库执行恢复演练，例如 `mysql -u 恢复账号 -p 测试库 < 备份文件.sql`，禁止直接覆盖生产库。

建议使用独立最小权限备份账号，并限制备份目录 ACL。备份可用性必须通过恢复演练确认，不能仅凭文件存在判断成功。
