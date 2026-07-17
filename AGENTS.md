# 桂林旅游规划系统协作基线

## 项目与技术栈

- 后端：Java 8、Spring Boot 2.7.18、Spring MVC、MyBatis-Plus 3.5.3.1、MySQL 8、Redis、JWT 0.11.5、BCrypt、Maven。
- 用户前台：Vue 2.6.14、Vue Router 3、Vuex 3、Element UI、Axios、Leaflet、Marked；目录 `tourism/vue/`。
- 管理/商家后台：Vue 2.6.14、Element UI、ECharts；目录 `tourism/admin/`。
- 后端目录：`tourism/springboot/`；数据库脚本：`tourism/database/`。
- 启动入口：`tourism/springboot/src/main/java/com/guilin/tourism/TourismApplication.java`。

## 编译、启动和测试

- 后端编译/测试：`cd tourism/springboot && mvn test`；打包：`mvn clean package`；启动：`mvn spring-boot:run`（8082）。
- 用户前台：`cd tourism/vue && npm install && npm run serve`（3000）；构建：`npm run build`。
- 管理后台：`cd tourism/admin && npm install && npm run serve`（3001，基路径 `/admin/`）；构建：`npm run build`。
- 当前没有 `src/test`、前端 `test/spec` 或测试脚本；新增安全逻辑必须补自动化测试，不能把“编译通过”写成“测试通过”。

## 运行依赖

- MySQL 8 与 Redis 5+。代码实际连接库名是 `guilin_tour`，但基础脚本创建 `guilin_tourism`；在修复迁移基线前不要按 README 盲目导库。
- 注册邮件需要 SMTP；AI、天气和地图分别依赖 DeepSeek、OpenWeatherMap、天地图，路线还直接访问公共 OSRM。
- 配置必须通过环境变量或不入库的本地/生产配置注入；不得新增明文口令或 Key。

## 修改规范

- 保持 Controller → Service → Mapper 分层；新增输入使用 DTO 和 Bean Validation，禁止直接信任 Entity 请求体中的用户、角色、金额、库存或归属字段。
- 所有用户/商家资源读写必须以后端 JWT 身份做对象归属校验；管理操作必须后端校验 `admin`。
- MyBatis-Plus 使用参数化条件；禁止拼接用户输入到 SQL、`last`、`apply` 或排序字段。
- 输出 Markdown/HTML 前必须消毒；上传文件校验扩展名、MIME、大小和存储位置。
- 数据库变更采用可重复、按序迁移脚本；禁止直接改线上数据或依赖手工执行顺序。
- 不重写已有提交、标签或用户改动；小步提交，提交信息说明模块和风险。

## 敏感与忽略范围

- 不读取、不提交：`.env*`、`application-local.*`、`application-prod.*`、密钥/证书/keystore、云凭据、数据库备份、真实用户导出、生产日志。`application.yml` 只能保留无秘密默认值和环境变量占位符。
- 不提交运行上传目录 `files/`、`uploads/`、`upload/` 及其中内容。
- 不扫描：`.git/`、`node_modules/`、`target/`、`dist/`、`build/`、`logs/`、上传目录、`.idea/`、`.vscode/`、IDE/工具缓存。

## 每次修改后的必检项

1. `git status --short --branch`，确认只包含预期文件且无密钥、日志、上传物或构建产物。
2. 后端至少运行 `mvn test`；涉及前端分别运行对应 `npm run build`。
3. 涉及认证、角色、订单、上传或富文本时，补并执行成功、未登录、越权、非法输入四类回归。
4. 涉及数据库时，在空库按迁移顺序验证，并核对回滚/备份方案。
5. 检查配置只引用环境变量，日志和错误响应不泄露口令、Token、SQL 或内部异常。

