# 仓库敏感信息安全审计

> 审计日期：2026-07-15。报告中的值均为掩码；发现时的原值不得继续使用。

## 结论

- **风险等级：严重。** 原始工作树包含可用后端凭据和公开默认口令；依据“原始版本已首次上传 GitHub”的背景，应全部按已经泄露处理。
- 当前工作树已完成文本层脱敏，复扫未发现 DeepSeek/GitHub Token、JWT 完整 Token、私钥头或已知默认密码模式；但这不能清除 GitHub 远端或 Git 历史。
- **当前不允许继续公开推送，也不允许公网部署。** 必须先恢复有效 Git 元数据、核验远端/历史、人工轮换全部清单项，并复扫待提交内容。

## Git 检查状态

- 根目录存在 `.git` 目录，但不是有效 Git 仓库；`git rev-parse`、分支、`status`、`remote -v`、`log`、`ls-files` 均失败。
- 因此无法创建 `repository-audit-cleanup` 分支，无法确认未提交修改、跟踪文件、远端地址和历史命中。未执行 `git init`，避免覆盖或伪造原历史。
- 历史状态统一标记为 **无法技术确认/高概率已上传**；恢复正确 `.git` 或重新克隆后必须重做 `git log -p --all`/Gitleaks 扫描。

## 发现位置

| 风险 | 发现时位置 | 掩码示例 | 当前树处理 | GitHub/历史判断 |
|---|---|---|---|---|
| 严重：MySQL 密码 | `tourism/springboot/src/main/resources/application.yml:10` | `Hlh****2668` | 改为 `DB_PASSWORD` | 高概率已上传，必须轮换 |
| 严重：邮箱账号/授权码 | 同文件原 `:21-22` | `***@qq.com` / `npf****beib` | 改为 `MAIL_USERNAME`、`MAIL_PASSWORD` | 高概率已上传，必须轮换授权码 |
| 严重：DeepSeek Key | 同文件原 `:57` | `sk-****2d2f` | 改为 `DEEPSEEK_API_KEY` | 高概率已上传，必须吊销轮换 |
| 高：天气 API Key | 同文件原 `:53` | `0ff****e4b5` | 改为 `OPENWEATHER_API_KEY` | 高概率已上传，必须轮换 |
| 严重：JWT 签名密钥 | 同文件原 `:43` | `gui****ring` | 改为必填 `JWT_SECRET` | 高概率已上传，必须轮换并使旧 Token 失效 |
| 高：天地图 Key | 同文件原 `:50`；`tourism/vue/src/views/RoutePlan.vue:403` | `4ec****04df` | 后端环境变量；前端改读 `VUE_APP_TIANDITU_KEY` | 浏览器仍可见；轮换并限制域名/额度/权限 |
| 高：固定演示口令 | `tourism/database/guilin_tourism.sql:237-242`、`tourism/README.md:124-130`、`tourism/admin/src/views/Login.vue:26,32` | `ad****23` | 删除预置账号、文档口令和登录页预填 | 高概率已上传；不得复用 |
| 中：运行日志 | 前后台共 8 个 `*.log` | 文件均为 0 字节 | 删除并由根 `.gitignore` 忽略 | 跟踪状态无法确认 |

未发现当前 Redis 密码、GitHub Token、服务器账号密码、完整 JWT Token、私钥文件、数据库 dump/bak；只有安全占位文件 `.env.example`。SQL 目录为建表/迁移源码，不是数据库备份。

## 已完成脱敏

- `application.yml` 的数据库、Redis、邮件、JWT、DeepSeek、天气、天地图和上传路径全部改为环境变量；JWT 无不安全默认值。
- 前端天地图 Key 改由 `VUE_APP_TIANDITU_KEY` 注入，并写明浏览器暴露风险。
- 新增根 `.gitignore`、`.env.example`、`application-example.yml`；示例只含变量名/占位符。
- 删除 SQL 固定账号、README 默认口令、后台登录页预填账号口令和空日志。
- 复扫当前非构建目录：高危 Token/私钥/已知默认口令模式为 0 命中。

## 仍需人工轮换

数据库密码、邮件授权码、DeepSeek Key、OpenWeatherMap Key、天地图 Key、JWT 密钥必须立即轮换；确认 Redis 是否曾使用真实密码并按环境轮换。详见 `SECRET_ROTATION_CHECKLIST.md`。

## 发布判定

- **允许公开仓库：否。** 原因是 Git 历史不可检查且原始版本据称已上传。
- **允许公网部署：否。** 除凭据轮换外，数据库从零初始化脚本仍不一致，天地图未验证，且既有高风险权限/XSS/上传问题尚未修复。

