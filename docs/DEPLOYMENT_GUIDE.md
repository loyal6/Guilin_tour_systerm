# 桂林旅游规划系统部署指南

> 本文分为“当前可执行的本地启动”和“建议的 Linux 上线方案”。服务器示例均使用占位符。当前数据库脚本尚未形成可原样一键执行的权威迁移，这是上线阻塞项，不在文档中伪装为已解决。

## 1. 环境要求

| 组件 | 项目要求/已验证事实 |
| --- | --- |
| JDK | Java 8；`pom.xml` 的 `java.version=1.8` |
| Maven | 3.6+；已有报告使用 3.9.16 构建成功 |
| MySQL | 8.0；CHECK 约束、JSON、事件/触发器按 MySQL 8 设计 |
| Redis | 5+；验证码、登录失败限制和天气缓存依赖 |
| Node/npm | 两个前端为 Vue CLI 5；现有报告在 Node 24/npm 11 构建成功，部署构建建议使用受支持的 LTS 并锁定版本 |
| Nginx | 服务器部署建议使用，用于 HTTPS、静态文件和反向代理 |

后端端口默认 8082，用户前台开发端口 3000，管理后台开发端口 3001 且基路径为 `/admin/`。

## 2. 本地运行

### 2.1 准备 MySQL 与 Redis

1. 启动 MySQL 8 和 Redis。
2. 当前应用默认库名为 `guilin_tour`，见 `application.yml`。
3. 如果使用已经验证过的本地库，先备份，再确认存在 16 张实体对应表。
4. Redis 可用 `redis-cli ping` 检查，预期为 `PONG`。

### 2.2 关于从零建库

当前不能直接执行一句 `source guilin_tourism.sql` 就宣称完成，原因如下：

- 基础脚本创建 `guilin_tourism`，应用和增量脚本使用 `guilin_tour`；
- `map_places_110.sql` 读取基础脚本没有定义的旧表 `guilin_tourism.places`；
- 基础种子没有用户，却引用用户 ID 2、3、4；
- 商家脚本依赖特定演示用户名；
- 超时订单脚本需要 `EVENT/TRIGGER` 管理权限。

受控测试环境若必须重建，可在**数据库副本**中把基础脚本的库名规范化为 `guilin_tour`，再按以下逻辑顺序人工审核执行：

1. 规范化后的 `guilin_tourism.sql`；
2. `merchant_hotel_schema.sql`；
3. `schedule_schema.sql`；
4. 经人工移除旧 `places` 迁移依赖后的 `map_places_110.sql`；
5. `final_business_flow_20260713.sql`；
6. `final_schedule_integrity_20260714.sql`；
7. `security_enhancement_20260715.sql`；
8. `remove_auditor_role_20260715.sql`；
9. 需要超时库存回补时再执行 `order_timeout_triggers.sql`。

这只是根据依赖推导的受控顺序，**尚未作为仓库内统一迁移基线完成空库验证**。正式上线前应合并成可重复迁移，并在全新库连续执行两次验证幂等性。

### 2.3 配置变量

参考根目录 `.env.example` 和 `application-example.yml`。Spring Boot 不会自动读取普通 `.env` 文件；在本地可用 IDE 环境变量、PowerShell `$env:NAME=...` 或被 Git 忽略的 `application-local.yml`。

| 变量 | 用途 | 必需性 |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | 环境 profile；生产建议 `prod` | 生产必设 |
| `SERVER_PORT` | 后端端口 | 可选，默认 8082 |
| `DB_URL/DB_USERNAME/DB_PASSWORD` | MySQL | 必需 |
| `REDIS_HOST/PORT/DATABASE/PASSWORD` | Redis | 验证码/登录限制/天气需要 |
| `JWT_SECRET/JWT_EXPIRATION` | JWT 签名与时长 | 必需，密钥至少 32 随机字节 |
| `MAIL_HOST/PORT/USERNAME/PASSWORD` | SMTP 邮件验证码 | 注册需要 |
| `MAIL_SSL_ENABLE/MAIL_STARTTLS_ENABLE` | SMTP 传输方式 | 按邮箱服务商 |
| `DEEPSEEK_API_KEY/BASE_URL/MODEL` | AI 规划 | 可选；缺失会降级 |
| `OPENWEATHER_API_KEY/BASE_URL` | 天气 | 可选；失败会返回模拟数据 |
| `TIANDITU_API_KEY` | 运行时返回给浏览器的天地图 Key | 地图标准/卫星/地形需要 |
| `VUE_APP_TIANDITU_KEY` | 前端构建期天地图 Key | 可选；浏览器可见 |
| `VUE_APP_ADMIN_BASE_URL` | 后台入口 | 默认 `/admin/` |
| `FILE_UPLOAD_PATH` | 上传绝对目录 | 上线必设 |

不要在命令历史、文档、截图或 Git 中粘贴真实值。

### 2.4 启动后端

```powershell
cd C:\path\to\tourism_guilin_system\tourism\springboot
mvn.cmd clean test
mvn.cmd spring-boot:run
```

或打包后运行：

```powershell
mvn.cmd clean package
java -jar target\tourism-1.0.0.jar
```

验证：访问 `http://localhost:8082/api/banner/list`，响应体业务码应为 200。

### 2.5 启动两个前端

用户前台：

```powershell
cd C:\path\to\tourism_guilin_system\tourism\vue
npm.cmd install
npm.cmd run serve
```

管理/商家后台：

```powershell
cd C:\path\to\tourism_guilin_system\tourism\admin
npm.cmd install
npm.cmd run serve
```

访问地址：

- 用户端：`http://localhost:3000/`
- 后台：`http://localhost:3001/admin/#/login?role=admin`
- 商家入口：`http://localhost:3001/admin/#/login?role=merchant`
- 通过 3000 的同域代理：`http://localhost:3000/admin/#/login?role=admin`

### 2.6 常见端口冲突

```powershell
netstat -ano | Select-String ':3000|:3001|:8082'
Get-Process -Id <PID>
```

先回到对应启动终端按 `Ctrl+C` 正常停止。确认是本项目进程后才可使用 `Stop-Process -Id <PID>`；不要盲目结束其他 Java/Node 进程。

## 3. 构建发布文件

```bash
cd /path/to/project/tourism/springboot
mvn clean test
mvn clean package

cd ../vue
npm ci
npm run build

cd ../admin
npm ci
npm run build
```

预期产物：

- `springboot/target/tourism-1.0.0.jar`
- `vue/dist/`
- `admin/dist/`

### 3.1 防止本地密钥进入 JAR

`application-local.yml` 虽被 Git 忽略，但位于 `src/main/resources` 时可能被 Maven 打进 JAR。发布包必须从无本地私密文件的干净检出构建，并检查：

```bash
jar tf target/tourism-1.0.0.jar | grep -E 'application-(local|prod)\.(yml|yaml|properties)' && exit 1 || true
```

若发现 `application-local.yml`，停止发布并重新从干净工作区构建；不要把它解压后手工删掉再假装可信构建。

## 4. Linux 服务器目录建议

```text
/opt/guilin-tourism/
├─ app/tourism-1.0.0.jar
├─ releases/<version>/
└─ current -> releases/<version>/
/srv/www/guilin-tourism/user/
/srv/www/guilin-tourism/admin/
/var/lib/guilin-tourism/files/
/etc/guilin-tourism/app.env
```

`app.env` 权限建议为 `600`，所有者为运行服务的专用用户；上传目录只授予该用户必要写权限。

## 5. systemd 服务示例

创建 `/etc/systemd/system/guilin-tourism.service`：

```ini
[Unit]
Description=Guilin Tourism Spring Boot Service
After=network.target mysql.service redis.service

[Service]
Type=simple
User=<APP_USER>
Group=<APP_GROUP>
WorkingDirectory=/opt/guilin-tourism/current
EnvironmentFile=/etc/guilin-tourism/app.env
Environment=SPRING_PROFILES_ACTIVE=prod
ExecStart=/usr/bin/java -Xms256m -Xmx768m -jar /opt/guilin-tourism/current/tourism-1.0.0.jar
Restart=on-failure
RestartSec=5
SuccessExitStatus=143
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
```

`/etc/guilin-tourism/app.env` 只写变量和值，不加 `export`，示例：

```text
DB_URL=jdbc:mysql://<DB_HOST>:3306/guilin_tour?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=true
DB_USERNAME=<APP_DB_USER>
DB_PASSWORD=<STRONG_PASSWORD>
REDIS_HOST=<REDIS_HOST>
REDIS_PASSWORD=<REDIS_PASSWORD>
JWT_SECRET=<AT_LEAST_32_RANDOM_BYTES>
MAIL_USERNAME=<SENDER_ADDRESS>
MAIL_PASSWORD=<MAIL_APP_PASSWORD>
DEEPSEEK_API_KEY=<ROTATED_KEY>
OPENWEATHER_API_KEY=<ROTATED_KEY>
TIANDITU_API_KEY=<DOMAIN_RESTRICTED_BROWSER_KEY>
FILE_UPLOAD_PATH=/var/lib/guilin-tourism/files/
```

管理命令：

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now guilin-tourism
sudo systemctl status guilin-tourism
sudo systemctl restart guilin-tourism
sudo systemctl stop guilin-tourism
sudo journalctl -u guilin-tourism -f
```

## 6. Nginx 反向代理示例

```nginx
server {
    listen 80;
    server_name <YOUR_DOMAIN>;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl http2;
    server_name <YOUR_DOMAIN>;

    ssl_certificate     /etc/letsencrypt/live/<YOUR_DOMAIN>/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/<YOUR_DOMAIN>/privkey.pem;

    root /srv/www/guilin-tourism/user;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location ^~ /admin/ {
        alias /srv/www/guilin-tourism/admin/;
        try_files $uri $uri/ /admin/index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8082;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        client_max_body_size 5m;
        proxy_connect_timeout 10s;
        proxy_read_timeout 60s;
    }

    location /files/ {
        proxy_pass http://127.0.0.1:8082;
    }
}
```

执行 `nginx -t` 后再 reload。申请证书可使用受信 CA/Certbot；不要把私钥放入仓库。后台路由采用 hash 模式，Nginx 主要需要正确提供 `/admin/` 静态资源。

## 7. MySQL、Redis 与防火墙

- 建立应用专用 MySQL 用户，只授予 `guilin_tour` 的必要 DML；迁移/触发器使用单独受控账号。
- MySQL 和 Redis 仅绑定内网/回环地址，不开放公网 3306/6379。
- Redis 设置认证或 ACL，禁用危险外部访问，内存策略和持久化按部署需求配置。
- 防火墙只开放 22（限制来源）、80、443；8082 仅本机 Nginx 访问。
- `allowedOriginPatterns("*") + allowCredentials(true)` 需要在正式公网前改成生产域名白名单。

## 8. 外部服务上线检查

- DeepSeek：轮换 Key、设置余额/额度告警；当前匿名 AI 接口无配额，公网前必须补限流。
- 天地图：浏览器 Key 必然可见，必须配置生产域名白名单、最小接口权限和额度。
- OpenWeatherMap：确认 Key 激活，并在 UI 明确 `mock=true` 是模拟天气。
- OSRM：公共服务没有项目内 SLA，准备无路线几何时只显示点位的降级方案。
- SMTP：使用授权码而非邮箱登录密码，验证服务器可出站访问对应端口。

## 9. 日志、备份与上传

- 当前没有固定日志目录配置，systemd 部署默认使用 journald；如改为文件日志，设置轮转、权限和保留周期。
- 日志不得记录密码、验证码、完整 Token、API Key 或完整敏感请求体。
- 上传目录使用绝对路径并定期备份；当前上传校验不足，公网前应限制图片后缀、MIME、大小和内容。
- MySQL 定期备份并做恢复演练；备份文件不得进入 Git。

## 10. 发布、验证与回滚

发布前至少执行：

```bash
mvn test
npm --prefix tourism/vue run build
npm --prefix tourism/admin run build
```

烟雾检查顺序：公开景点 → 登录 → 路线保存 → 管理员 403/200 权限矩阵 → 酒店/门票模拟订单 → 地图/AI/邮件外部依赖。

回滚建议使用不可变 release 目录和 `current` 软链接：

```bash
sudo systemctl stop guilin-tourism
sudo ln -sfn /opt/guilin-tourism/releases/<PREVIOUS_VERSION> /opt/guilin-tourism/current
sudo systemctl start guilin-tourism
```

数据库迁移若不可逆，必须在发布前备份并提供独立回滚 SQL；不要仅回滚 JAR。生产配置和上传目录不随 release 删除。

## 11. 当前上线阻塞项

1. 尚未统一数据库名和权威空库迁移。
2. 旧凭据是否已全部轮换、Git 历史是否已清理需要人工确认。
3. 收藏对象越权、上传校验、公开 merchant 注册、匿名 AI 限流仍需修复。
4. 生产 CORS、HTTPS、防火墙、最小权限账号、备份和监控尚未在仓库固化。
5. 必须确认发布 JAR 不包含本地私密配置。

在这些条件完成前，可用于受控课程演示，不建议作为面向真实用户的公网生产服务。
