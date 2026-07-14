# Guilin Tourism System

桂林旅游规划系统业务流程完整版本，包含：

- Spring Boot 后端
- Vue 用户端
- Vue 管理端
- MySQL 统一初始化脚本 `tourism/database/guilin_tour_complete.sql`
- AI 行程规划、地图、天气、邮箱验证码等功能

## 首次使用

仓库中的第三方图片资源集中保存于 `project-assets.zip`。克隆仓库后，在项目根目录解压它并保持原目录结构：

```powershell
Expand-Archive -Path .\project-assets.zip -DestinationPath . -Force
```

Linux/macOS：

```bash
unzip -o project-assets.zip
```

复制 `.env.example` 并配置数据库、邮箱及第三方 API Key。真实密码和密钥未提交到仓库。

数据库导入与演示账号说明见 [`tourism/database/README.md`](tourism/database/README.md)，完整启动说明见 [`tourism/README.md`](tourism/README.md)。

## 版本规划

- `main`：业务流程完整版本
- 后续安全增强功能建议在 `security-enhanced` 分支开发
