# 后续任务计划

> 原则：每项独立提交，先测试后提交；涉及凭据时先轮换、后清史，任何提交都不得包含新密钥。

## 1. 敏感配置和 Git 清理

- 范围：`application.yml`、`RoutePlan.vue`、`.gitignore`、环境变量示例、Git 历史；轮换数据库/SMTP/JWT/三方 Key。
- 测试：无密钥扫描；用本地环境变量完成后端启动和三端构建；验证旧 Key 失效。
- 风险：历史重写影响协作，轮换顺序不当会中断服务；先备份并通知所有协作者。
- 建议提交：`security: externalize secrets and add safe config template`

## 2. 密码及登录认证

- 范围：登录 DTO/Service、JWT 生命周期、密码策略、注销/刷新方案；统一 BCrypt，并安排历史 MD5 账号通过邮箱重置迁移。
- 测试：正确/错误密码、禁用用户、用户名/邮箱、角色入口、过期/篡改 Token、注销后 Token。
- 风险：令牌策略变化会导致全端重新登录；避免在日志记录密码和 Token。
- 建议提交：`security: harden password and token authentication`

## 3. 角色权限

- 范围：禁止公开注册 merchant/admin；集中 user/merchant/admin 接口矩阵；修复收藏对象归属并审计全部 ID 资源。
- 测试：三角色逐接口验证 200/401/403；跨用户、跨商家 IDOR 回归。
- 风险：收紧规则可能影响现有管理页；先建立接口矩阵和兼容测试。
- 建议提交：`security: enforce role and resource ownership boundaries`

## 4. 参数校验和异常处理

- 范围：为 Controller 输入建立 DTO，补长度/范围/枚举/日期/嵌套校验；统一错误码，隐藏内部异常。
- 测试：空值、超长、负数、非法枚举、错误日期、畸形 JSON、数据库/外部 API 异常。
- 风险：严格校验可能拒绝历史脏数据；先统计现存值并提供迁移。
- 建议提交：`refactor: validate api inputs and normalize error responses`

## 5. SQL 注入与 XSS 防护

- 范围：审计 MyBatis 条件/排序；移除可变 SQL 拼接；Marked 输出引入白名单消毒，处理 AI、攻略及弹窗 HTML。
- 测试：SQL 元字符、排序注入、常见 XSS payload、Markdown 链接/图片协议、存储型 XSS 回归。
- 风险：消毒规则可能改变既有 Markdown 展示；保留允许标签清单。
- 建议提交：`security: sanitize rich text and constrain dynamic queries`

## 6. 验证码、防爆破和限流

- 范围：登录/邮件/匿名 AI 的账号+IP 限流、失败计数、短时锁定、验证码和 DeepSeek 配额；Redis 原子计数。
- 测试：并发阈值、TTL、锁定恢复、代理 IP 可信链、Redis 不可用、AI 配额耗尽。
- 风险：误封共享网络用户、绕过代理头、Redis 故障；配置白名单和降级策略。
- 建议提交：`security: add captcha brute-force protection and api rate limits`

## 7. 审计日志

- 范围：登录、角色/用户变更、资源 CRUD、订单状态、上传、AI 配额事件；记录操作者、结果、请求 ID，不记秘密和正文敏感数据。
- 测试：成功/失败事件、脱敏、异步失败、轮转与检索。
- 风险：日志泄密和磁盘增长；定义保留周期与访问权限。
- 建议提交：`feat: add structured security audit logging`

## 8. 本地回归测试

- 范围：JUnit/MockMvc、Service/Mapper 集成测试，前端关键流程测试；覆盖认证、权限、订单库存、路线/日程、上传和富文本。
- 测试：`mvn test`、两端测试脚本与 `npm run build`；形成可重复报告。
- 风险：测试数据库污染；使用隔离库/事务回滚和固定种子。
- 建议提交：`test: add local regression suite for critical flows`

## 9. 部署配置

- 范围：统一数据库名和迁移顺序；生产 profile、环境变量模板、健康检查、Nginx、HTTPS、日志/上传持久化、备份恢复。
- 测试：空库迁移、配置缺失快速失败、健康检查、静态路由刷新、上传持久化、备份恢复演练。
- 风险：数据库迁移与事件权限；上线前在副本演练并准备回滚。
- 建议提交：`ops: add reproducible production deployment configuration`

## 10. 测试环境部署

- 范围：独立域名、数据库、Redis、Key 和上传卷；禁用真实支付语义，限制邮件收件人与 AI 额度。
- 测试：烟雾、权限矩阵、外部 API、重启持久化、日志/监控、并发小压测。
- 风险：测试凭据串用生产、模拟数据误认真实；环境明显标识并隔离网络。
- 建议提交：`ops: document and validate staging deployment`

## 11. 公网部署

- 范围：DNS/HTTPS、防火墙、最小权限账号、生产 Key 域名/IP 限制、监控告警、备份、回滚和发布清单。
- 测试：外网端到端、TLS/安全头、端口暴露、限流、故障降级、恢复时间和 Key 配额告警。
- 风险：真实数据和费用暴露；安全清单未全绿不得发布。
- 建议提交：`release: prepare public deployment runbook`

## 12. 答辩资料提取

- 范围：从 `PROJECT_FACTS.md`、测试报告、接口清单、数据库关系、部署拓扑和安全改进提交中生成讲稿/截图；明确模拟支付、降级天气和未集成高德。
- 测试：逐条回链源码/提交/运行截图，现场按干净环境启动，准备外部 API 失效演示方案。
- 风险：文档与代码漂移、把计划写成已完成；答辩前冻结版本并复核事实。
- 建议提交：`docs: add evidence-based defense materials`
