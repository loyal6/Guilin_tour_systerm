# 桂林旅游资源业务规划系统

> 基于 SpringBoot 2.7 + Vue 2 的前后端分离旅游信息系统，集成天地图可视化路线规划、DeepSeek AI 智能对话规划、OpenWeatherMap 实时天气显示。

---

## 目录结构

```
tourism/
├── database/
│   ├── guilin_tour_complete.sql # 统一建库脚本（16张表 + 110条地图资源）
│   └── legacy_sql/              # 历史脚本，仅供追溯
├── springboot/                # 后端工程（Maven / JDK 1.8）
│   ├── pom.xml
│   └── src/main/java/com/guilin/tourism/
│       ├── controller/        # 全部接口（Auth/Scenic/Weather/Route/...）
│       ├── service/impl/      # 业务逻辑（含 DeepSeek + OpenWeatherMap）
│       ├── entity/            # 12个实体类
│       ├── mapper/            # MyBatis-Plus Mapper
│       ├── config/            # Web/Redis/MybatisPlus 配置
│       ├── interceptor/       # JWT 鉴权拦截器
│       ├── util/JwtUtil.java  # JWT 工具
│       └── exception/         # 全局异常处理
├── vue/                       # 用户前台（端口 3000）
│   └── src/views/
│       ├── Home.vue           # 首页（轮播+快速导航+精选景点）
│       ├── Scenic.vue         # 景点列表+分类筛选
│       ├── ScenicDetail.vue   # 景点详情+天气+评论
│       ├── Guide.vue          # 旅游攻略
│       ├── Hotel.vue          # 周边住宿
│       ├── Ticket.vue         # 门票预订
│       ├── RoutePlan.vue      # ★ 路线规划（天地图+AI+天气）
│       └── profile/           # 个人中心
└── admin/                     # 管理后台（端口 3001）
    └── src/views/
        ├── Dashboard.vue      # 首页数据统计
        ├── Users/Scenic/Category/Comments/
        ├── Guides/Favorites/Tickets/Orders/
        ├── Hotels/Banners      # 全部 CRUD 管理
        └── ...
```

---

## 环境要求

| 工具 | 版本 |
|------|------|
| JDK | 1.8 |
| Maven | 3.6+ |
| MySQL | 8.0 |
| Redis | 5.0+ |
| Node.js | 14.x 或 16.x |
| IDE | IDEA 2022 + WebStorm 2021 |

---

## 快速启动

### 第一步：导入数据库

```sql
-- 在 MySQL 客户端执行：
source /path/to/tourism/database/guilin_tour_complete.sql
```

或使用 Navicat / DBeaver 导入 `guilin_tour_complete.sql`

### 第二步：配置 API Key

通过环境变量配置数据库、JWT、邮箱和第三方 API Key：

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="你的MySQL密码"
$env:JWT_SECRET="至少32字节的随机字符串"
$env:MAIL_USERNAME="你的邮箱"
$env:MAIL_PASSWORD="邮箱授权码"
$env:TIANDITU_API_KEY="天地图Key"
$env:WEATHER_API_KEY="天气Key"
$env:DEEPSEEK_API_KEY="DeepSeek Key"
$env:VUE_APP_TIANDITU_TOKEN="天地图Key"
```

> **获取方式：**
> - 天地图：https://lbs.tianditu.gov.cn/ 注册账号 → 控制台 → 创建应用
> - OpenWeatherMap：https://openweathermap.org/api 注册 → 免费套餐即可（当前天气+5日预报）
> - DeepSeek：https://platform.deepseek.com/ 注册 → API Keys

前端通过 `VUE_APP_TIANDITU_TOKEN` 读取天地图 Key，不需要把真实 Key 写进源码。

### 第三步：启动后端

```bash
cd tourism_guilin_system/tourism/springboot
mvn clean spring-boot:run
# 后端运行在 http://localhost:8082
# 接口文档：http://localhost:8082/doc.html
```

> 数据库默认用户名为 `root`，密码通过环境变量 `DB_PASSWORD` 提供。

### 第四步：启动用户前台

```bash
cd tourism_guilin_system/tourism/vue
npm install
npm run serve
# 前台运行在 http://localhost:3000
```

### 第五步：启动管理后台

```bash
cd tourism_guilin_system/tourism/admin
npm install
npm run serve
# 后台运行在 http://localhost:3001/admin/
```

---

## 默认账号

| 账号 | 密码 | 角色 |
|------|------|------|
| admin | AdminDemo2026 | 管理员 |
| zhangsan / lisi / wangwu | UserDemo2026 | 普通用户 |
| testshop / hotel_glbg | MerchantDemo2026 | 酒店商家 |

---

## 功能模块

### 用户前台（localhost:3000）

| 模块 | 功能 |
|------|------|
| 登录/注册 | 账号密码登录、新用户注册 |
| 首页 | 轮播图、快速导航、精选景点、旅游灵感 |
| 景点 | 列表分页、分类筛选、搜索、详情+天气+评论 |
| 攻略 | 列表、搜索、发布攻略（Markdown） |
| 周边住宿 | 住宿列表、搜索筛选、详情 |
| 门票预订 | 门票列表、下单预订 |
| **路线规划** ★ | AI对话规划、天地图可视化、沿途天气 |
| 个人中心 | 我的攻略/收藏/订单 |

### 管理后台（localhost:3001/admin/）

| 模块 | 功能 |
|------|------|
| 首页 | 数据统计卡片、快捷入口 |
| 用户管理 | 用户列表 CRUD |
| 景点管理 | 景点 CRUD |
| 分类管理 | 景点分类 CRUD |
| 评论管理 | 评论查看/删除 |
| 攻略管理 | 攻略 CRUD |
| 收藏管理 | 收藏记录管理 |
| 门票管理 | 门票 CRUD |
| 订单管理 | 订单列表查看 |
| 住宿管理 | 住宿 CRUD |
| 轮播图管理 | 轮播图 CRUD |
| 个人信息 | 管理员信息查看 |

---

## 特色功能：路线规划页面

路线规划（`/route`）为独立页面，集成三个外部服务：

1. **DeepSeek AI**：左侧聊天框，描述需求后 AI 返回自然语言路线规划 + JSON 格式途经点
2. **天地图**：右侧地图区域，自动解析 AI 返回的 waypoints，渲染彩色标记点和虚线路线
3. **OpenWeatherMap**：根据途经地城市自动请求实时天气，展示温度/天气状况/湿度/风速

### 使用步骤

1. 在左侧输入框描述旅行需求（如：3天2晚桂林精华游，预算2000元）
2. 点击发送，等待 AI 规划
3. AI 返回路线后，地图自动展示途经点，顶部显示各城市天气
4. 可点击"保存路线"保存到个人账号

---

## 技术栈

**后端：** SpringBoot 2.7.18 + MyBatis-Plus 3.5.3 + JWT 0.11.5 + Redis + FastJSON2
**前端：** Vue 2.6 + Element-UI 2.15 + Axios + Leaflet + Echarts
**地图：** 天地图 WMTS 瓦片（影像+标注双图层）
**AI：** DeepSeek Chat API（deepseek-chat 模型）
**天气：** OpenWeatherMap Current Weather + Forecast API

---

## 常见问题

**Q: 天地图不显示怎么办？**
A: 确认已在 `application.yml` 和 `RoutePlan.vue` 两处填写了正确的天地图 Key，且 Key 已绑定域名/IP。

**Q: 天气数据不显示怎么办？**
A: OpenWeatherMap 新注册 Key 可能需要等待 2 小时激活。未配置时系统会使用模拟天气数据。

**Q: AI 路线规划返回"演示模式"？**
A: 请在 `application.yml` 填写 DeepSeek API Key。演示模式下会返回预设的桂林路线示例。

**Q: 前端运行 `npm install` 报错？**
A: 建议使用 Node.js 14.x 或 16.x，与原需求一致。切换版本：`nvm use 14`

---

## 数据说明

数据库已预置桂林主题测试数据：

- **110 条地图资源**：32 个景点、31 家酒店、30 个餐饮点、14 个购物点、3 个交通枢纽
- **32 个可订景点**：每个景点至少一个有效票种
- **31 家可订酒店**：每家酒店独立商家账号并初始化两个房型
- **3 篇攻略**：漓江三日游、阳朔骑行、龙脊梯田深度游

---

*© 2026 桂林旅游资源业务规划系统*
