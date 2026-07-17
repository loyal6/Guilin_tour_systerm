# 安全与部署差距

> 记录日期：2026-07-15。优先级按当前代码暴露面和上线影响评估。

## 当前安全问题

- **严重**：原始版本曾包含数据库口令、邮件授权码、JWT secret、DeepSeek/OpenWeatherMap/天地图 Key。当前树已环境变量化，但 Git 历史不可检查，全部旧凭据仍必须按已泄露轮换；浏览器端天地图 Key仍需域名/额度限制。[`tourism/springboot/src/main/resources/application.yml`](../tourism/springboot/src/main/resources/application.yml)、[`tourism/vue/src/views/RoutePlan.vue`](../tourism/vue/src/views/RoutePlan.vue)
- **严重**：注册请求可把客户端 `role=merchant` 直接写成商家，无后台审批流程。[`RegisterDTO.java`](../tourism/springboot/src/main/java/com/guilin/tourism/dto/RegisterDTO.java)、[`UserServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/UserServiceImpl.java)
- **高**：匿名 `/api/route/ai-plan` 无验证码、IP/账号限流或配额，可消耗付费 DeepSeek API；任意 sessionId 的历史隔离只靠字符串。[`WebMvcConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/WebMvcConfig.java)、[`DeepSeekServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/DeepSeekServiceImpl.java)
- **高**：攻略和 AI 消息经 `marked` 后直接 `v-html`，未发现 DOMPurify 等消毒，存在存储型/反射型 XSS 面。[`GuideDetail.vue`](../tourism/vue/src/views/GuideDetail.vue)、[`RoutePlan.vue`](../tourism/vue/src/views/RoutePlan.vue)
- **高**：收藏 `detail/update/delete` 按 ID 直接操作，未校验 JWT 用户归属；列表和新增才绑定当前用户。[`FavoriteController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/FavoriteController.java)
- **高**：上传接口信任原始文件后缀，不校验 MIME、白名单、大小或图片内容，且上传物直接由 `/files/**` 发布。[`FileController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/FileController.java)、[`WebMvcConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/WebMvcConfig.java)
- **高**：登录无失败计数、锁定、验证码或 IP 限流；邮件验证码仅限制单邮箱每 60 秒一次，可能被多邮箱/IP 滥用。[`UserServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/UserServiceImpl.java)、[`EmailCodeServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/EmailCodeServiceImpl.java)
- **中**：JWT 存 localStorage、有效 24 小时，无刷新、注销撤销、密钥轮换或 tokenVersion；XSS 可直接窃取 Token。[`JwtUtil.java`](../tourism/springboot/src/main/java/com/guilin/tourism/util/JwtUtil.java)、前后台 `store/index.js`
- **中**：CORS 使用任意 Origin pattern 且允许凭证，不适合公网部署。[`WebMvcConfig.java`](../tourism/springboot/src/main/java/com/guilin/tourism/config/WebMvcConfig.java)
- **中**：通用异常响应直接返回异常消息，可能泄露内部实现、SQL/网络错误；MyBatis SQL 日志固定输出到标准输出。[`GlobalExceptionHandler.java`](../tourism/springboot/src/main/java/com/guilin/tourism/exception/GlobalExceptionHandler.java)、[`application.yml`](../tourism/springboot/src/main/resources/application.yml)
- **中**：多数 DTO/Entity 请求缺少长度、范围、枚举和嵌套校验；管理 CRUD 直接接收 Entity，存在批量赋值风险。[`tourism/springboot/src/main/java/com/guilin/tourism/dto`](../tourism/springboot/src/main/java/com/guilin/tourism/dto)、Controller 目录
- **中**：数据库没有外键，关系完整性依赖代码；多个订单/库存流程需要并发和事务回归。[`tourism/database`](../tourism/database)
- **低**：动态 SQL 检查仅发现常量 `.last("LIMIT 10")` 和固定统计 SQL，当前未确认用户输入 SQL 注入点；仍需补查询参数、排序白名单测试。[`DeepSeekServiceImpl.java`](../tourism/springboot/src/main/java/com/guilin/tourism/service/impl/DeepSeekServiceImpl.java)、[`AnalyticsController.java`](../tourism/springboot/src/main/java/com/guilin/tourism/controller/AnalyticsController.java)

## 上线前必须处理

- **严重**：轮换并清除 Git 历史中的全部密钥，建立 `.env`/生产配置和密钥管理；确认旧 Key 已失效。
- **严重**：固定注册角色为普通用户；商家/管理员只允许受控后台创建或审批。
- **高**：修复收藏对象越权、富文本 XSS、上传校验、匿名 AI 配额、登录防爆破；为每项加入回归测试。
- **高**：统一鉴权/角色策略，枚举所有写接口做未登录、普通用户、商家、管理员矩阵测试。
- **高**：统一数据库名和可重复迁移顺序，空库验证全量建库；为订单库存和日程写入加事务/幂等测试。
- **高**：生产环境限制 CORS、关闭 SQL 明细日志和不必要的 Knife4j，异常响应改为通用错误码。
- **高**：HTTPS、反向代理、上传目录隔离、日志轮转、数据库/Redis 认证和防火墙必须就绪。

## 答辩后可继续优化

- **中**：JWT 短期 access token + 可撤销 refresh token、设备会话管理、密钥轮换。
- **中**：集中权限框架（如 Spring Security 方法级授权）、统一审计事件和告警。
- **中**：数据库外键/约束评估、性能索引、连接池与缓存命中监控。
- **低**：前端分包和图片压缩；两端生产构建均提示入口/资源体积超限。
- **低**：外部 API 熔断、重试、指标和更清晰的“模拟数据”标识。

## 当前部署障碍

- **严重**：基础脚本创建 `guilin_tourism`，运行配置与多数增量脚本使用 `guilin_tour`，README 启动说明不可直接复现。[`guilin_tourism.sql`](../tourism/database/guilin_tourism.sql)、[`application.yml`](../tourism/springboot/src/main/resources/application.yml)、[`tourism/README.md`](../tourism/README.md)
- **高**：没有生产 profile、环境变量模板、Docker/Compose、Nginx 或 systemd 配置，也没有健康检查和自动化部署。
- **高**：数据库脚本为基础、迁移、补丁和种子混合，未提供权威执行顺序；部分脚本同时依赖 `guilin_tour` 与旧库 `guilin_tourism`。
- **高**：订单超时脚本要求 MySQL `EVENT/TRIGGER` 及开启 `event_scheduler`，托管数据库可能不授权。[`order_timeout_triggers.sql`](../tourism/database/order_timeout_triggers.sql)
- **中**：上传路径是进程相对目录 `./files/`，未定义持久卷、备份、权限和多实例共享方案。
- **中**：未发现自动化测试；当前只能确认 Maven 编译和两端 Vue 生产构建成功。

## 服务器环境与环境变量

- **高**：JDK 8、Maven（构建机）、Node/npm（构建机）、MySQL 8、Redis、Nginx/HTTPS 证书；应用主机需能访问 SMTP、DeepSeek、OpenWeatherMap、天地图、OSRM。
- **高**：至少准备 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`、`JWT_SECRET`、`MAIL_USERNAME`、`MAIL_PASSWORD`、`DEEPSEEK_API_KEY`、`OPENWEATHER_API_KEY`、`TIANDITU_API_KEY`、`VUE_APP_TIANDITU_KEY` 和上传绝对路径；当前代码已绑定这些变量，允许的前端 Origin 仍需改为生产配置。

## 外部 API 上线风险

- **高**：现有 Key 已在源码中暴露，可能已泄露、被限额或禁用；必须轮换并设置域名/IP/额度限制。
- **高**：DeepSeek 匿名入口可能产生费用；异常会静默退回演示数据，监控不易发现真实故障。
- **中**：天地图 Key 在浏览器端不可保密，只能靠域名白名单；生产域名未配置。
- **中**：公共 OSRM 无仓库内 SLA/Key/配额约定，公网可用性会影响路线绘制。
- **中**：OpenWeatherMap 失败返回模拟天气，必须在 UI 和日志中明确数据来源，避免把模拟值当实时数据。
- **低**：未发现高德地图 API 调用；若答辩/部署材料宣称已集成高德，应更正文案或另行实现。
