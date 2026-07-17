# 安全改动代码定位

| 安全措施 | 修改文件 | 类或方法 | 具体作用 | 测试方式 |
| --- | --- | --- | --- | --- |
| BCrypt密码处理 | `tourism/springboot/src/main/java/com/guilin/tourism/util/PasswordUtil.java` | `encode`、`matches` | 只生成和校验标准 BCrypt 哈希 | `PasswordUtilTest`、`UserServiceImplTest`、登录接口 |
| 注册和登录 | `.../service/impl/UserServiceImpl.java` | `login`、`register` | 统一密码验证、错误提示和可信身份签发 | 正确/错误密码登录 |
| 管理员创建及改密 | `.../controller/UserController.java` | `add`、`update` | 新密码统一哈希，响应不返回密码 | 管理员接口测试 |
| 登录认证 | `.../interceptor/AuthInterceptor.java` | `preHandle` | 校验Bearer JWT并写入可信用户身份 | 无Token访问个人接口 |
| 角色权限 | `.../interceptor/RoleGuardInterceptor.java` | `preHandle`、`isAuditPath` | 限制商家和管理员接口，评价审核仅管理员可用 | `RoleGuardInterceptorTest` |
| 管理员账号维护 | `tourism/admin/src/views/Users.vue`、`Profile.vue`、`.../controller/UserController.java` | 用户筛选、启停、资料更新、改密 | 当前管理员不可自我禁用或修改角色 | 管理端构建、接口回归 |
| 参数校验 | `.../dto/LoginDTO.java`、`RegisterDTO.java`、`RoutePlanDTO.java`、`EmailCodeRequestDTO.java` | Bean Validation注解 | 校验账号、邮箱、密码、验证码、行程及经纬度 | `RequestValidationTest` |
| 分页上限 | `.../util/PageRequestUtil.java` | `validate` | 页码大于0、每页最多100条 | 非法分页接口测试 |
| SQL注入防护 | `.../controller/ScenicController.java`及Mapper | `LambdaQueryWrapper` | 参数化模糊查询，不拼接用户SQL | 注入关键字查询及源码扫描 |
| XSS后端防护 | `.../util/InputSanitizer.java` | `plainText`、`richText` | 拒绝脚本、事件属性和javascript协议 | `InputSanitizerTest`、评论接口 |
| XSS前端防护 | `tourism/vue/src/utils/sanitize.js` | `sanitizeHtml` | 清理Markdown输出的危险节点和属性 | 前端构建、常见XSS输入 |
| 验证码有效期 | `.../service/impl/EmailCodeServiceImpl.java` | `send`、`verify` | 3分钟过期、60秒发送间隔、成功即删除 | `EmailCodeServiceImplTest` |
| 登录失败限制 | `.../service/LoginAttemptService.java` | `assertAllowed`、`recordFailure`、`clear` | 5次失败后锁定5分钟，成功清除 | `LoginAttemptServiceTest`、连续失败接口测试 |
| 敏感配置脱敏 | `.../resources/application.yml`、`application-local.yml`、`.gitignore` | Spring Config import | 公共变量引用，本地真实值不入库 | 公共配置扫描、启动测试 |
| 统一异常处理 | `.../exception/GlobalExceptionHandler.java`、`BusinessException.java` | `@ExceptionHandler` | 统一400/401/403/409/429/500，隐藏内部异常 | 非法JSON、非法参数测试 |
| 数据库安全 | `tourism/database/security_enhancement_20260715.sql` | 幂等迁移过程 | 增加索引、角色/哈希/评分/状态约束和utf8mb4 | 连续执行两次并查询元数据 |

表中的 `...` 均指 `tourism/springboot/src/main/java/com/guilin/tourism`。
