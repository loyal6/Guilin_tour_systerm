<template>
  <div class="map-page">
    <header>
      <b><i class="el-icon-location-outline" /> 桂林旅游地图</b><router-link to="/route-prototype" style="font-size:12px;color:#dec47e;white-space:nowrap">体验同行规划 ↗</router-link>
      <div class="layer-switch">
        <button
          v-for="x in layers"
          :key="x.key"
          :class="{ active: layer === x.key }"
          @click="switchLayer(x.key)"
        >
          {{ x.name }}
        </button>
      </div>
      <span>Guilin Tourism Map · {{ weather }}°C</span>
    </header>
    <nav class="resource-bar" :class="{ collapsed: !resourceBarOpen }">
      <button
        v-show="resourceBarOpen"
        v-for="x in resourceTabs"
        :key="x.key"
        @click="toggleResource(x.key)"
      >
        <span>{{ x.icon }}</span
        >{{ x.name }}<em v-if="x.count">{{ x.count }}</em>
      </button>
      <button v-show="resourceBarOpen" @click="toggleResource('trips')">
        <span>❤️</span>收藏行程<em>{{ myRoutes.length }}</em>
      </button>
      <button v-show="resourceBarOpen" @click="toggleResource('orders')">
        <span>🧾</span>订单<em>{{ orderCount }}</em>
      </button>
      <button
        class="collapse-resource"
        @click="resourceBarOpen = !resourceBarOpen"
      >
        {{ resourceBarOpen ? "收起" : "展开" }}
      </button>
    </nav>
    <transition name="card"
      ><div v-if="resourceBarOpen && activeResource" class="resource-drawer">
        <div class="drawer-head">
          <b>{{ activeResource === "trips" ? "我的收藏行程" : "我的订单" }}</b
          ><button @click="activeResource = ''">×</button>
        </div>
        <template v-if="activeResource === 'trips'"
          ><div
            v-for="p in myRoutes.slice(0, 6)"
            :key="p.id"
            class="resource-item"
          >
            <div>
              <b>{{ p.title }}</b
              ><small>{{ p.totalDays }}天 · {{ p.createTime }}</small>
            </div>
            <button @click="importResourcePlan(p.id)">导入</button>
          </div>
          <el-empty
            v-if="!myRoutes.length"
            description="还没有收藏行程" /></template
        ><template v-else
          ><div
            v-for="o in allOrders.slice(0, 8)"
            :key="o.kind + o.id"
            class="resource-item"
          >
            <div>
              <b>{{ o.hotelName || o.ticketName }}</b
              ><small
                >{{ o.kind === "hotel" ? "酒店" : "门票" }} ·
                {{ o.status === "paid" ? "已支付" : "待支付" }}</small
              >
            </div>
            <span>¥{{ o.totalAmount }}</span>
          </div>
          <el-empty v-if="!allOrders.length" description="还没有订单"
        /></template></div
    ></transition>
    <div v-if="setupVisible" class="setup-mask">
      <div class="setup-card">
        <h1>桂林行程规划</h1>
        <p>选择 AI 智能规划，或进入地图自己 DIY 每一个地点。</p>
        <div class="flow-guide">
          <b>1 规划路线</b><span>→</span><b>2 预订门票/酒店</b><span>→</span
          ><b>3 自动生成日程</b><span>→</span><b>4 导出评价</b>
        </div>
        <div class="mode-choices">
          <button
            @click="planMode = 'ai'"
            :class="{ active: planMode === 'ai' }"
          >
            <b>🐳 AI 智能规划</b><small>根据天数和偏好自动生成</small></button
          ><button
            @click="planMode = 'diy'"
            :class="{ active: planMode === 'diy' }"
          >
            <b>🧩 用户自定义 DIY</b><small>在地图逐个挑选和排序</small>
          </button>
        </div>
        <el-form label-position="top"
          ><el-form-item label="目的地"
            ><el-input
              v-model="planSetup.destination"
              prefix-icon="el-icon-location-outline" /></el-form-item
          ><el-form-item label="出行时间"
            ><el-radio-group v-model="planSetup.timeMode"
              ><el-radio-button label="flexible">灵活时间</el-radio-button
              ><el-radio-button label="date"
                >指定日期</el-radio-button
              ></el-radio-group
            ><el-date-picker
              v-if="planSetup.timeMode === 'date'"
              v-model="planSetup.startDate"
              value-format="yyyy-MM-dd"
              type="date"
              :picker-options="futureDatePicker"
              placeholder="选择出发日期" /></el-form-item
          ><el-form-item label="游玩天数"
            ><el-select v-model="quick.days"
              ><el-option
                v-for="n in 7"
                :key="n"
                :label="n + '天'"
                :value="n" /></el-select></el-form-item
          ><el-form-item label="出行人数"
            ><el-select v-model="quick.people"
              ><el-option
                v-for="n in 8"
                :key="n"
                :label="n + '人'"
                :value="n" /></el-select></el-form-item
          ><el-form-item label="旅行偏好"
            ><el-select v-model="quick.style"
              ><el-option
                v-for="s in preferences"
                :key="s"
                :label="s"
                :value="s" /></el-select></el-form-item
          ><el-form-item label="人均预算"
            ><el-select v-model="quick.budget"
              ><el-option
                v-for="b in budgets"
                :key="b"
                :label="b"
                :value="b" /></el-select></el-form-item
          ><el-button type="primary" size="medium" @click="startPlanning">{{
            planMode === "ai" ? "开始智能规划" : "进入地图 DIY"
          }}</el-button></el-form
        >
      </div>
    </div>
    <div id="routeMap" />
    <div class="search">
      <el-input
        v-model="keyword"
        prefix-icon="el-icon-search"
        placeholder="搜索景点、古镇、酒店..."
        clearable
        @input="filterMarkers"
      />
    </div>
    <button
      class="whale"
      title="双击打开 AI 助手"
      @dblclick="chatOpen = !chatOpen"
    >
      🐳<small>双击</small>
    </button>
    <aside class="chat" v-show="chatOpen">
      <div class="panel-head">
        <b>🐳 AI 旅行助手</b><button @click="chatOpen = false">×</button>
      </div>
      <div class="quick">
        <el-select v-model="quick.days" size="mini"
          ><el-option
            v-for="n in 5"
            :key="n"
            :label="n + '天'"
            :value="n" /></el-select
        ><el-select v-model="quick.style" size="mini"
          ><el-option
            v-for="s in ['山水经典', '亲子轻松', '户外深度', '摄影人文']"
            :key="s"
            :label="s"
            :value="s" /></el-select
        ><el-select v-model="quick.people" size="mini"
          ><el-option
            v-for="n in 8"
            :key="n"
            :label="n + '人'"
            :value="n" /></el-select
        ><el-select v-model="quick.budget" size="mini"
          ><el-option
            v-for="b in budgets"
            :key="b"
            :label="b"
            :value="b" /></el-select
        ><el-button size="mini" type="primary" @click="quickPlan"
          >生成</el-button
        >
      </div>
      <div class="messages" ref="messages">
        <div v-for="(m, i) in messages" :key="i" :class="m.role">
          <div v-html="render(m.content)" />
        </div>
        <div v-if="loading" class="assistant">
          <i class="el-icon-loading" /> 正在规划...
        </div>
      </div>
      <div class="send">
        <el-input
          v-model="input"
          placeholder="描述你的旅行需求..."
          @keyup.enter.native="send"
        /><el-button type="primary" :loading="loading" @click="send"
          >发送</el-button
        >
      </div>
    </aside>
    <aside class="route-panel">
      <div class="panel-head">
        <el-input
          class="plan-title"
          v-model="planTitle"
          size="mini"
          placeholder="给行程起个名字"
        /><div class="panel-summary">
          <span>{{ waypoints.length }} 个地点</span>
          <button
            v-if="waypoints.length"
            class="clear-plan-btn"
            type="button"
            @click="clearPlan"
          >一键清除</button>
        </div>
      </div>
      <div v-if="!waypoints.length" class="empty">
        <i class="el-icon-map-location" />
        <p>在左侧让 AI 规划<br />或点击地图地点加入行程</p>
      </div>
      <div v-else class="days">
        <div
          v-for="day in groupedDays"
          :key="day.day"
          class="day"
          :style="{
            '--day-color': dayColors[(Number(day.day) - 1) % dayColors.length],
          }"
        >
          <h4>
            第 {{ day.day }} 天 <small>{{ day.items.length }} 个地点</small>
          </h4>
          <div class="traffic-advice">
            <div class="traffic-head">
              <b>🚦 当日交通建议</b>
              <span>{{ transportPlan(day.items).distanceKm }} km</span>
            </div>
            <p>{{ transportPlan(day.items).summary }}</p>
            <small v-if="transportPlan(day.items).hub">
              🚉 可衔接 {{ transportPlan(day.items).hub }}
            </small>
          </div>
          <div v-for="(x, i) in day.items" :key="x.uid" class="stop">
            <span>{{ i + 1 }}</span>
            <div>
              <b>{{ x.name }}</b
              ><small>{{ x.note || "自由游览" }}</small>
              <el-date-picker
                class="stop-date"
                v-model="x.visitDate"
                size="mini"
                value-format="yyyy-MM-dd"
                type="date"
                :picker-options="futureDatePicker"
                placeholder="选择日期"
              />
              <div
                v-if="['scenic', 'hotel'].includes(x.placeType)"
                class="booking-guide"
                :class="{ hotel: x.placeType === 'hotel' }"
              >
                <span v-if="x.placeType === 'scenic'"
                  >🎫 建议提前订票（非必选）</span
                >
                <span v-else
                  >🏨
                  {{
                    x.autoRecommended ? "智能推荐住宿" : "住宿地点"
                  }}（非必选）</span
                >
                <button v-if="x.placeType === 'scenic'" @click="goTicket(x)">
                  去订票
                </button>
                <button v-else @click="goHotel(x)">去订酒店</button>
              </div>
            </div>
            <div class="ops">
              <button @click="move(x, -1)">↑</button
              ><button @click="move(x, 1)">↓</button
              ><button @click="remove(x)">×</button>
            </div>
          </div>
        </div>
        <div class="route-actions">
          <el-button
            type="success"
            size="small"
            @click="saveRoute(false)"
            :disabled="!isLogin"
            >{{ isLogin ? "保存到我的行程" : "登录后保存" }}</el-button
          >
          <el-button
            type="warning"
            size="small"
            icon="el-icon-date"
            class="date-action"
            @click="openDateAction"
            :disabled="!isLogin"
            >选择日期，立马行动！</el-button
          >
        </div>
      </div>
    </aside>
    <el-dialog
      title="把行程落实到日程"
      :visible.sync="dateActionVisible"
      width="430px"
      append-to-body
    >
      <p class="date-action-tip">
        选择第 1
        天的出发日期，系统会按天次安排地点和时间。订票、订酒店均为可选，稍后仍可继续完善。
      </p>
      <el-date-picker
        v-model="actionStartDate"
        value-format="yyyy-MM-dd"
        type="date"
        :picker-options="futureDatePicker"
        placeholder="选择出发日期"
        style="width: 100%"
      />
      <span slot="footer">
        <el-button @click="dateActionVisible = false">再想想</el-button>
        <el-button
          type="warning"
          :loading="savingSchedule"
          @click="createScheduleNow"
          >生成日程并查看</el-button
        >
      </span>
    </el-dialog>
    <div class="legend">
      <b
        >图例筛选
        <button class="legend-toggle" @click="legendOpen = !legendOpen">
          {{ legendOpen ? "收起" : "展开" }}
        </button></b
      ><label v-show="legendOpen" v-for="x in legends" :key="x.type"
        ><input type="checkbox" v-model="x.show" @change="filterMarkers" /><i
          :style="{ background: x.color }"
        />{{ x.name }} <span>{{ x.count }}</span></label
      >
    </div>
    <transition name="card"
      ><div v-if="selected" class="place-card">
        <button class="close" @click="selected = null">×</button
        ><img :src="selected.cover || '/img/xiangbi.jpg'" />
        <div>
          <small>景区景点</small>
          <h2>{{ selected.name }}</h2>
          <p>{{ selected.description }}</p>
          <p>
            <i class="el-icon-location" />
            {{ selected.address || selected.city }}
          </p>
          <div class="coords">
            {{ selected.latitude }}° N，{{ selected.longitude }}° E
          </div>
          <el-button type="primary" size="small" @click="addPlace(selected)"
            >加入行程</el-button
          ><el-button
            v-if="['scenic', 'hotel'].includes(placeType(selected))"
            size="small"
            @click="viewPlace(selected)"
            >查看详情</el-button
          >
          <el-button
            v-if="placeType(selected) === 'scenic'"
            size="small"
            type="success"
            @click="goTicket(selected)"
            >去订票</el-button
          >
          <el-button
            v-if="placeType(selected) === 'hotel'"
            size="small"
            type="success"
            @click="goHotel(selected)"
            >去订酒店</el-button
          >
        </div>
      </div></transition
    >
  </div>
</template>
<script>
import L from "leaflet";
import "leaflet/dist/leaflet.css";
import { marked } from "marked";
import { sanitizeHtml } from "@/utils/sanitize";
import { mapGetters } from "vuex";
// 优先使用构建时配置；未注入时再从后端运行时配置接口获取。
const BUILD_TK = process.env.VUE_APP_TIANDITU_KEY || "";
export default {
  computed: {
    ...mapGetters(["isLogin", "userInfo"]),
    draftKey() {
      const userId =
        this.userInfo && (this.userInfo.id || this.userInfo.userId);
      return `guilin_route_draft_${userId || "guest"}`;
    },
    orderCount() {
      return this.allOrders.length;
    },
    groupedDays() {
      const m = {};
      this.waypoints.forEach((x) => (m[x.day] || (m[x.day] = [])).push(x));
      return Object.keys(m).map((day) => ({ day, items: m[day] }));
    },
    hasTripDates() {
      return !!(
        (this.planSetup.timeMode === "date" && this.planSetup.startDate) ||
        this.waypoints.some((x) => x.visitDate)
      );
    },
  },
  watch: {
    waypoints: {
      deep: true,
      handler() {
        this.persistDraft();
      },
    },
    planTitle() {
      this.persistDraft();
    },
    quick: {
      deep: true,
      handler() {
        this.persistDraft();
      },
    },
    planSetup: {
      deep: true,
      handler() {
        this.persistDraft();
      },
    },
    messages: {
      deep: true,
      handler() {
        this.persistDraft();
      },
    },
    chatOpen() {
      this.persistDraft();
    },
  },
  data() {
    return {
      map: null,
      mapKeyWarningShown: false,
      tiandituKey: BUILD_TK,
      planMode: "ai",
      setupVisible: !this.$route.query.planId,
      planSetup: { destination: "桂林", timeMode: "flexible", startDate: "" },
      planTitle: "桂林发现之旅",
      preferences: [
        "山水经典",
        "摄影人文",
        "亲子轻松",
        "美食购物",
        "户外深度",
        "历史文化",
      ],
      budgets: [
        "经济型 ¥500内",
        "舒适型 ¥500-1500",
        "品质型 ¥1500-3000",
        "轻奢型 ¥3000以上",
      ],
      resourceTabs: [
        { key: "scenic", name: "景点", icon: "⛰️", count: 32 },
        { key: "hotel", name: "酒店", icon: "🛏️", count: 31 },
        { key: "restaurant", name: "美食", icon: "🍴", count: 30 },
        { key: "commercial", name: "购物", icon: "🛍️", count: 14 },
        { key: "transport", name: "交通", icon: "🚉", count: 3 },
      ],
      resourceBarOpen: true,
      activeResource: "",
      myRoutes: [],
      allOrders: [],
      base: null,
      layer: "vector",
      layers: [
        { key: "vector", name: "标准" },
        { key: "image", name: "卫星" },
        { key: "terrain", name: "地形" },
        { key: "osm", name: "简洁" },
      ],
      weather: "--",
      keyword: "",
      places: [],
      markers: [],
      legends: [
        {
          type: "scenic",
          name: "景区景点",
          color: "#e3a526",
          show: true,
          count: 0,
        },
        {
          type: "hotel",
          name: "酒店住宿",
          color: "#4385ef",
          show: true,
          count: 0,
        },
        {
          type: "restaurant",
          name: "特色餐饮",
          color: "#eb5757",
          show: true,
          count: 0,
        },
        {
          type: "commercial",
          name: "商业购物",
          color: "#9b51e0",
          show: true,
          count: 0,
        },
        {
          type: "transport",
          name: "交通枢纽",
          color: "#27ae60",
          show: true,
          count: 0,
        },
      ],
      selected: null,
      legendOpen: true,
      chatOpen: false,
      aiUsed: false,
      dateActionVisible: false,
      actionStartDate: "",
      savingSchedule: false,
      futureDatePicker: {
        disabledDate: (date) =>
          date.getTime() < new Date().setHours(0, 0, 0, 0),
      },
      draftLocked: false,
      input: "",
      loading: false,
      sessionId: null,
      currentPlanId: null,
      messages: [
        {
          role: "assistant",
          content:
            "你好，我是小鲸鱼 AI 助手。告诉我旅行天数、偏好和同行人，我会规划路线并自动导入右侧面板。",
        },
      ],
      quick: {
        days: 3,
        people: 2,
        style: "山水经典",
        budget: "舒适型 ¥500-1500",
      },
      waypoints: [],
      polylines: [],
      dayColors: [
        "#655cf6",
        "#19a974",
        "#ff7a45",
        "#e04f9f",
        "#3388ff",
        "#a66b22",
        "#00a6a6",
      ],
    };
  },
  async mounted() {
    localStorage.removeItem("guilin_route_draft");
    await this.loadMapConfig();
    this.initMap();
    await this.loadPlaces();
    this.loadWeather();
    if (this.isLogin) this.loadResources();
    const resetKey = `guilin_route_reset_after_export_${
      (this.userInfo && (this.userInfo.id || this.userInfo.userId)) || "guest"
    }`;
    const resetAfterExport = sessionStorage.getItem(resetKey) === "1";
    if (resetAfterExport) {
      this.draftLocked = true;
      sessionStorage.removeItem(resetKey);
      this.clearDraft();
      this.waypoints = [];
      this.setupVisible = true;
      this.chatOpen = false;
      if (this.$route.query.planId) await this.$router.replace("/route?new=1");
      this.$nextTick(() => {
        this.clearDraft();
        this.draftLocked = false;
      });
    } else if (this.$route.query.planId)
      this.importSaved(this.$route.query.planId);
    else if (this.$route.query.new === "1") {
      this.setupVisible = true;
      this.chatOpen = false;
    } else this.restoreDraft();
    const bookingNotice = sessionStorage.getItem("guilin_route_booking_notice");
    if (bookingNotice) {
      sessionStorage.removeItem("guilin_route_booking_notice");
      this.$nextTick(() => this.$message.success(bookingNotice));
    }
  },
  methods: {
    draftStorage() {
      return this.isLogin ? localStorage : sessionStorage;
    },
    clearDraft() {
      this.draftStorage().removeItem(this.draftKey);
      localStorage.removeItem("guilin_route_draft");
      sessionStorage.removeItem("guilin_route_draft_guest");
    },
    async clearPlan() {
      try {
        await this.$confirm("确定清除当前全部规划内容吗？此操作不会删除已保存的历史行程。", "清除规划", {
          confirmButtonText: "确定清除",
          cancelButtonText: "取消",
          type: "warning",
        });
      } catch (error) {
        return;
      }
      this.draftLocked = true;
      this.polylines.forEach((line) => this.map && this.map.removeLayer(line));
      this.polylines = [];
      this.waypoints = [];
      this.planTitle = "桂林发现之旅";
      this.currentPlanId = null;
      this.sessionId = null;
      this.aiUsed = false;
      this.input = "";
      this.selected = null;
      this.actionStartDate = "";
      this.dateActionVisible = false;
      this.setupVisible = true;
      this.chatOpen = false;
      this.messages = [{
        role: "assistant",
        content: "你好，我是小鲸鱼 AI 助手。告诉我旅行天数、偏好和同行人，我会规划路线并自动导入右侧面板。",
      }];
      this.clearDraft();
      if (this.$route.query.planId || this.$route.query.new !== "1") {
        await this.$router.replace("/route?new=1").catch(() => {});
      }
      if (this.map) this.map.setView([25.274, 110.296], 12);
      this.$nextTick(() => {
        this.clearDraft();
        this.draftLocked = false;
      });
      this.$message.success("当前规划已清除");
    },
    persistDraft() {
      if (!this.map || this.draftLocked) return;
      const draft = {
        planMode: this.planMode,
        setupVisible: this.setupVisible,
        planSetup: this.planSetup,
        quick: this.quick,
        planTitle: this.planTitle,
        waypoints: this.waypoints,
        messages: this.messages.slice(-20),
        sessionId: this.sessionId,
        currentPlanId: this.currentPlanId,
        chatOpen: this.chatOpen,
        aiUsed: this.aiUsed,
        updatedAt: Date.now(),
      };
      this.draftStorage().setItem(this.draftKey, JSON.stringify(draft));
    },
    restoreDraft() {
      try {
        const ownDraft = this.draftStorage().getItem(this.draftKey);
        const guestDraft = this.isLogin
          ? sessionStorage.getItem("guilin_route_draft_guest")
          : null;
        const d = JSON.parse(ownDraft || guestDraft || "null");
        if (!d || !d.updatedAt || Date.now() - d.updatedAt > 7 * 86400000)
          return;
        Object.assign(this, {
          planMode: d.planMode || "ai",
          setupVisible:
            d.waypoints && d.waypoints.length ? false : d.setupVisible,
          planSetup: d.planSetup || this.planSetup,
          quick: { ...this.quick, ...d.quick },
          planTitle: d.planTitle || this.planTitle,
          waypoints: d.waypoints || [],
          messages:
            d.messages && d.messages.length
              ? d.messages.map((message) => ({
                  ...message,
                  content:
                    message.role === "assistant"
                      ? this.cleanReply(message.content)
                      : message.content,
                }))
              : this.messages,
          sessionId: d.sessionId || null,
          currentPlanId: d.currentPlanId || null,
          aiUsed: !!(
            d.aiUsed ||
            (d.messages && d.messages.some((x) => x.role === "user"))
          ),
          chatOpen: !!(
            d.aiUsed ||
            d.chatOpen ||
            (d.messages && d.messages.some((x) => x.role === "user"))
          ),
        });
        if (this.waypoints.length) this.$nextTick(() => this.drawRoute(true));
        if (this.isLogin && !ownDraft && guestDraft) {
          localStorage.setItem(this.draftKey, JSON.stringify(d));
          sessionStorage.removeItem("guilin_route_draft_guest");
        }
        this.persistDraft();
        this.$message.success("已恢复上次未完成的行程规划");
      } catch (e) {}
    },
    async loadResources() {
      try {
        const [p, t, h] = await Promise.all([
          this.$http.get("/route/my-list"),
          this.$http.get("/order/list", { params: { page: 1, size: 50 } }),
          this.$http.get("/hotel/my-orders"),
        ]);
        this.myRoutes = p.data || [];
        this.allOrders = [
          ...(t.data?.records || []).map((x) => ({ ...x, kind: "ticket" })),
          ...(h.data || []).map((x) => ({ ...x, kind: "hotel" })),
        ];
      } catch (e) {}
    },
    toggleResource(key) {
      if (["trips", "orders"].includes(key)) {
        this.resourceBarOpen = true;
        this.activeResource = this.activeResource === key ? "" : key;
        if (this.isLogin) this.loadResources();
        return;
      }
      const target = this.legends.find((x) => x.type === key);
      if (target) {
        target.show = !target.show;
        this.filterMarkers();
      }
    },
    importResourcePlan(id) {
      this.activeResource = "";
      this.importSaved(id);
    },
    async goHotel(place) {
      this.persistDraft();
      if (!this.isLogin) {
        this.$message.warning("请先登录，规划草稿会为你保留");
        return this.$router.push(
          "/login?redirect=" + encodeURIComponent(this.$route.fullPath)
        );
      }
      const plan = await this.ensureSavedPlan(true);
      const matched = this.places.find((p) => p.name === place.name);
      const id = (matched && matched.sourceId) || place.sourceId;
      const query = {
        returnTo: this.$route.fullPath,
        checkIn: place.visitDate || "",
        fromPlan: "1",
        planId: plan.id,
      };
      if (id) this.$router.push({ path: "/hotel/" + id, query });
      else
        this.$router.push({
          path: "/hotel",
          query: { keyword: place.name || "", ...query },
        });
    },
    async goTicket(place) {
      this.persistDraft();
      if (!this.isLogin) {
        this.$message.warning("请先登录，规划草稿会为你保留");
        return this.$router.push(
          "/login?redirect=" + encodeURIComponent(this.$route.fullPath)
        );
      }
      const plan = await this.ensureSavedPlan(true);
      const matched = this.places.find((p) => p.name === place.name);
      const spotId =
        (matched && matched.sourceId) || place.sourceId || place.placeId;
      const query = {
        returnTo: this.$route.fullPath,
        visitDate: place.visitDate || "",
        fromPlan: "1",
        planId: plan.id,
      };
      if (spotId)
        this.$router.push({ path: "/ticket", query: { spotId, ...query } });
      else
        this.$router.push({
          path: "/ticket",
          query: { keyword: place.name || "", ...query },
        });
    },
    viewPlace(place) {
      if (this.placeType(place) === "hotel") {
        this.goHotel(place);
        return;
      }
      const matched = this.places.find((p) => p.name === place.name);
      const id = (matched && matched.sourceId) || place.sourceId;
      if (id) this.$router.push("/scenic/" + id);
      else
        this.$router.push({ path: "/scenic", query: { keyword: place.name } });
    },
    distanceKm(a, b) {
      if (
        !a ||
        !b ||
        !a.latitude ||
        !a.longitude ||
        !b.latitude ||
        !b.longitude
      )
        return 0;
      const rad = (value) => (Number(value) * Math.PI) / 180;
      const dLat = rad(Number(b.latitude) - Number(a.latitude));
      const dLon = rad(Number(b.longitude) - Number(a.longitude));
      const lat1 = rad(a.latitude);
      const lat2 = rad(b.latitude);
      const value =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) ** 2;
      return 6371 * 2 * Math.atan2(Math.sqrt(value), Math.sqrt(1 - value));
    },
    transportPlan(items) {
      if (!items || !items.length)
        return {
          distanceKm: "0.0",
          mode: "步行",
          hub: "",
          summary: "当天暂无地点",
        };
      let total = 0;
      for (let index = 1; index < items.length; index += 1)
        total += this.distanceKm(items[index - 1], items[index]);
      const first = items[0];
      const last = items[items.length - 1];
      let mode = "步行或共享单车";
      let buffer = "景点间预留15分钟";
      if (total > 2.5) {
        mode = "公交或网约车";
        buffer = "景点间预留30分钟";
      }
      if (total > 12) {
        mode = "旅游专线或包车";
        buffer = "建议提前出发并预留60分钟";
      }
      if (total > 35) {
        mode = "城际大巴、动车或包车";
        buffer = "跨区域行程建议至少提前90分钟";
      }
      const transports = this.places.filter(
        (place) => this.placeType(place) === "transport"
      );
      const nearest = transports
        .map((place) => ({ place, distance: this.distanceKm(first, place) }))
        .sort((a, b) => a.distance - b.distance)[0];
      const hub = nearest && nearest.distance <= 10 ? nearest.place.name : "";
      const routeText =
        items.length === 1
          ? `前往${first.name}`
          : `${first.name} → ${last.name}`;
      return {
        distanceKm: total.toFixed(1),
        mode,
        hub,
        summary: `地图距离估算：${routeText}，推荐${mode}，${buffer}`,
      };
    },
    transportAdvice(items) {
      return this.transportPlan(items).summary;
    },
    transportScheduleTime(plan) {
      const distance = Number(plan.distanceKm || 0);
      if (distance > 35) return ["06:30:00", "08:30:00"];
      if (distance > 12) return ["07:00:00", "08:20:00"];
      if (distance > 2.5) return ["07:20:00", "08:20:00"];
      return ["07:45:00", "08:20:00"];
    },
    stopTravelAdvice(items, index) {
      const current = items[index];
      if (!current) return "出发前查看实时交通与天气";
      if (current.placeType === "hotel")
        return `建议19:30前抵达${current.name}办理入住；该酒店为规划推荐，预订非必选`;
      if (index === 0) return this.transportPlan(items).summary;
      const previous = items[index - 1];
      const distance = this.distanceKm(previous, current);
      const mode =
        distance <= 2.5
          ? "步行或共享单车"
          : distance <= 12
          ? "公交或网约车"
          : "旅游专线或包车";
      return `${previous.name} → ${current.name}约${distance.toFixed(
        1
      )}公里，建议${mode}`;
    },
    startPlanning() {
      if (this.planSetup.timeMode === "date" && !this.planSetup.startDate)
        return this.$message.warning("请选择出发日期");
      if (
        this.planSetup.timeMode === "date" &&
        this.isPastDate(this.planSetup.startDate)
      )
        return this.$message.warning("出发日期不能早于今天");
      this.setupVisible = false;
      this.planTitle = `${this.quick.days}天${this.planSetup.destination}${this.quick.style}之旅`;
      this.chatOpen = this.planMode === "ai";
      if (this.planMode === "ai") this.quickPlan();
    },
    tile(key) {
      if (key === "osm")
        return ["https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {}];
      const cfg = {
          vector: ["vec", "cva"],
          image: ["img", "cia"],
          terrain: ["ter", "cta"],
        }[key],
        u = `https://t{s}.tianditu.gov.cn/${cfg[0]}_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=${cfg[0]}&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=${encodeURIComponent(this.tiandituKey)}`;
      return [u, { subdomains: "01234567", maxZoom: 18 }];
    },
    async loadMapConfig() {
      if (this.tiandituKey) return;
      try {
        const response = await this.$http.get("/map/config");
        this.tiandituKey = String(response.data?.tiandituKey || "").trim();
      } catch (error) {
        this.tiandituKey = "";
      }
    },
    initMap() {
      this.map = L.map("routeMap", {
        center: [25.274, 110.296],
        zoom: 12,
        zoomControl: false,
      });
      this.map.on("click", () => (this.selected = null));
      this.map.on("zoomend", () => this.filterMarkers());
      L.control.zoom({ position: "bottomright" }).addTo(this.map);
      this.switchLayer("vector");
    },
    switchLayer(k) {
      const effectiveLayer = !this.tiandituKey && k !== "osm" ? "osm" : k;
      if (!this.tiandituKey && k !== "osm" && !this.mapKeyWarningShown) {
        this.mapKeyWarningShown = true;
        this.$message.warning("天地图配置未加载，已自动切换到简洁地图");
      }
      this.layer = effectiveLayer;
      if (this.base) this.map.removeLayer(this.base);
      const [t, o] = this.tile(effectiveLayer);
      this.base = L.tileLayer(t, o).addTo(this.map);
    },
    async loadPlaces() {
      const [mapResponse, hotelResponse] = await Promise.all([
        this.$http.get("/map/places"),
        this.$http.get("/hotel/list", { params: { page: 1, size: 100 } }),
      ]);
      const mappedPlaces = (mapResponse.data || []).map((p) => {
        const w = this.gcjToWgs(Number(p.latitude), Number(p.longitude));
        return { ...p, latitude: w[0], longitude: w[1] };
      });
      const hotels = hotelResponse.data?.records || [];
      const missingHotels = hotels
        .filter(
          (hotel) =>
            !mappedPlaces.some(
              (place) =>
                place.category === "hotel" &&
                (Number(place.sourceId) === Number(hotel.id) ||
                  place.name === hotel.name)
            )
        )
        .map((hotel) => {
          const w = this.gcjToWgs(
            Number(hotel.latitude),
            Number(hotel.longitude)
          );
          return {
            id: 10000 + Number(hotel.id),
            sourceId: hotel.id,
            name: hotel.name,
            category: "hotel",
            latitude: w[0],
            longitude: w[1],
            address: hotel.address,
            description: hotel.description,
            cover: hotel.cover,
            priceMin: hotel.priceMin,
            priceMax: hotel.priceMax,
          };
        });
      this.places = mappedPlaces.concat(missingHotels).map((place) => {
        if (place.category !== "hotel") return place;
        const hotel = hotels.find(
          (item) =>
            Number(item.id) === Number(place.sourceId) ||
            item.name === place.name
        );
        return hotel
          ? {
              ...place,
              name: hotel.name || place.name,
              address: hotel.address || place.address,
              description: hotel.description || place.description,
              cover: hotel.cover || place.cover,
              priceMin: hotel.priceMin,
              priceMax: hotel.priceMax,
              rating: hotel.rating,
              roomCount: hotel.roomCount,
            }
          : place;
      });
      this.resourceTabs.forEach(
        (tab) =>
          (tab.count = this.places.filter(
            (place) => this.placeType(place) === tab.key
          ).length)
      );
      this.legends.forEach(
        (x) =>
          (x.count = this.places.filter(
            (p) => this.placeType(p) === x.type
          ).length)
      );
      this.renderMarkers();
      this.filterMarkers();
    },
    gcjToWgs(lat, lon) {
      const pi = Math.PI,
        a = 6378245,
        ee = 0.006693421622965943;
      if (lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271)
        return [lat, lon];
      const x = lon - 105,
        y = lat - 35;
      let dLat =
        -100 +
        2 * x +
        3 * y +
        0.2 * y * y +
        0.1 * x * y +
        0.2 * Math.sqrt(Math.abs(x));
      dLat +=
        ((20 * Math.sin(6 * x * pi) + 20 * Math.sin(2 * x * pi)) * 2) / 3 +
        ((20 * Math.sin(y * pi) + 40 * Math.sin((y / 3) * pi)) * 2) / 3 +
        ((160 * Math.sin((y / 12) * pi) + 320 * Math.sin((y * pi) / 30)) * 2) /
          3;
      let dLon =
        300 +
        x +
        2 * y +
        0.1 * x * x +
        0.1 * x * y +
        0.1 * Math.sqrt(Math.abs(x));
      dLon +=
        ((20 * Math.sin(6 * x * pi) + 20 * Math.sin(2 * x * pi)) * 2) / 3 +
        ((20 * Math.sin(x * pi) + 40 * Math.sin((x / 3) * pi)) * 2) / 3 +
        ((150 * Math.sin((x / 12) * pi) + 300 * Math.sin((x / 30) * pi)) * 2) /
          3;
      const rad = (lat / 180) * pi,
        magic = 1 - ee * Math.sin(rad) * Math.sin(rad),
        sqrt = Math.sqrt(magic);
      dLat = (dLat * 180) / (((a * (1 - ee)) / (magic * sqrt)) * pi);
      dLon = (dLon * 180) / ((a / sqrt) * Math.cos(rad) * pi);
      return [lat - dLat, lon - dLon];
    },
    placeType(p) {
      return ["town", "cave", "performance", "culture"].includes(p.category)
        ? "scenic"
        : p.category;
    },
    placeIcon(p) {
      return (
        {
          scenic: "⛰",
          hotel: "▣",
          restaurant: "♨",
          commercial: "◆",
          transport: "▰",
        }[this.placeType(p)] || "📍"
      );
    },
    renderMarkers() {
      this.markers.forEach((x) => this.map.removeLayer(x.marker));
      this.markers = [];
      this.places.forEach((p) => {
        if (!p.latitude || !p.longitude) return;
        const legend = this.legends.find((x) => x.type === this.placeType(p));
        const icon = L.divIcon({
          className: "poi",
          html: `<div style="background:${
            legend ? legend.color : "#e3a526"
          }">${this.placeIcon(p)}</div><span>${p.name}</span>`,
          iconSize: [92, 42],
          iconAnchor: [18, 18],
        });
        const marker = L.marker([p.latitude, p.longitude], { icon })
          .addTo(this.map)
          .on("click", (event) => {
            if (event && event.originalEvent) {
              L.DomEvent.stopPropagation(event.originalEvent);
            }
            this.selected = p;
            this.map.panTo([p.latitude, p.longitude]);
          });
        this.markers.push({ marker, place: p });
      });
    },
    filterMarkers() {
      const q = this.keyword.trim().toLowerCase();
      const zoom = this.map.getZoom();
      const container = this.map.getContainer();
      container.classList.toggle("labels-hidden", zoom < 14);
      this.markers.forEach((x) => {
        const legend = this.legends.find(
          (y) => y.type === this.placeType(x.place)
        );
        const show = !legend || legend.show;
        const type = this.placeType(x.place);
        const denseOk =
          q ||
          zoom >= 13 ||
          (zoom === 12 &&
            ((type === "scenic" && x.place.id % 2 === 0) ||
              (type === "hotel" && x.place.id % 3 === 0) ||
              type === "transport")) ||
          (zoom < 12 && (type === "transport" || x.place.id % 6 === 0));
        const yes =
          show &&
          denseOk &&
          (!q ||
            ((x.place.name || "") + (x.place.address || ""))
              .toLowerCase()
              .includes(q));
        if (yes && !this.map.hasLayer(x.marker)) x.marker.addTo(this.map);
        if (!yes && this.map.hasLayer(x.marker)) this.map.removeLayer(x.marker);
      });
    },
    async loadWeather() {
      try {
        const r = await this.$http.get("/weather/current", {
          params: { city: "Guilin,CN" },
        });
        this.weather = Math.round(r.data.temp);
      } catch (e) {}
    },
    quickPlan() {
      this.planTitle = `${this.quick.days}天${this.planSetup.destination}${this.quick.style}之旅`;
      this.input = `请规划${this.quick.days}天${this.planSetup.destination}${this.quick.style}路线，${this.quick.people}人出行，人均预算${this.quick.budget}。按天安排真实景点，给出交通、门票、住宿和游玩建议。请为路线生成有辨识度的中文标题，结构化数据必须是包含title和waypoints的JSON对象并直接用于右侧面板，不要在可见回复里展示JSON。`;
      this.send();
    },
    async send() {
      if (!this.input.trim() || this.loading) return;
      this.aiUsed = true;
      this.chatOpen = true;
      const text = this.input;
      this.input = "";
      this.messages.push({ role: "user", content: text });
      this.loading = true;
      try {
        const r = await this.$http.post("/route/ai-plan", {
          sessionId: this.sessionId,
          message: text,
        });
        this.sessionId = r.data.sessionId || this.sessionId;
        if (r.data.title) this.planTitle = r.data.title;
        this.messages.push({
          role: "assistant",
          content: this.conciseReply(r.data.reply),
        });
        if (Array.isArray(r.data.waypoints) && r.data.waypoints.length)
          this.importWaypoints(r.data.waypoints);
        else if (!this.importAI(r.data.reply)) this.createFallbackPlan();
      } catch (e) {
        this.messages.push({
          role: "assistant",
          content:
            "AI服务响应较慢，已根据你的天数、偏好和预算生成一份可继续DIY的基础路线。",
        });
        this.createFallbackPlan();
      } finally {
        this.loading = false;
        this.$nextTick(() => (this.$refs.messages.scrollTop = 99999));
      }
    },
    importAI(reply) {
      try {
        const m = String(reply || "").match(/```(?:json)?\s*([\s\S]*?)```/i);
        if (!m) return false;
        const j = JSON.parse(m[1]),
          a = j.waypoints || j;
        if (Array.isArray(a)) {
          if (j.title) this.planTitle = j.title;
          this.importWaypoints(a);
          return true;
        }
      } catch (e) {}
      return false;
    },
    createFallbackPlan() {
      const iconic = [
        "象鼻山",
        "独秀峰王城景区",
        "两江四湖景区",
        "七星公园",
        "芦笛岩",
        "漓江阳朔段",
        "阳朔西街",
        "遇龙河",
        "龙脊梯田",
      ];
      const scenic = this.places.filter((p) => this.placeType(p) === "scenic");
      const ordered = [
        ...iconic
          .map((name) => scenic.find((p) => p.name.includes(name)))
          .filter(Boolean),
        ...scenic.filter((p) => !iconic.some((name) => p.name.includes(name))),
      ];
      const unique = ordered
        .filter((p, i, a) => a.findIndex((x) => x.id === p.id) === i)
        .slice(0, Math.min(this.quick.days * 3, 15));
      const raw = unique.map((p, i) => ({
        name: p.name,
        day: Math.min(this.quick.days, Math.floor(i / 3) + 1),
        note: `${this.quick.style}推荐 · ${p.address || "桂林"}`,
      }));
      this.importWaypoints(raw);
    },
    importWaypoints(a) {
      const used = new Set();
      let replaced = 0;
      const mapped = (Array.isArray(a) ? a : [])
        .map((x, i) => {
          const requestedName = String(x.name || "").trim();
          let p = this.places.find(
            (place) =>
              (x.sourceId && Number(place.sourceId) === Number(x.sourceId)) ||
              (requestedName &&
                (place.name === requestedName ||
                  place.name.includes(requestedName) ||
                  requestedName.includes(place.name)))
          );
          if (!p) {
            const requestedType = x.placeType || "scenic";
            p = this.places.find(
              (place) =>
                !used.has(place.id) &&
                this.placeType(place) ===
                  (requestedType === "hotel" ? "hotel" : "scenic")
            );
            if (p) replaced += 1;
          }
          if (!p) return null;
          used.add(p.id);
          return {
            ...x,
            name: p.name,
            latitude: p.latitude,
            longitude: p.longitude,
            placeId: p.sourceId || null,
            sourceId: p.sourceId || null,
            placeType: this.placeType(p),
            cover: p.cover,
            note:
              x.note ||
              (requestedName && requestedName !== p.name
                ? `已替换为数据库核验地点 · ${p.address || "桂林"}`
                : p.address),
            day: x.day || 1,
            visitDate: x.visitDate || this.dateForDay(x.day || 1),
            uid: Date.now() + i,
          };
        })
        .filter(Boolean);
      if (!mapped.length) {
        this.$message.warning(
          "AI 返回地点未通过资源校验，已切换为桂林经典路线"
        );
        this.createFallbackPlan();
        return;
      }
      if (replaced)
        this.$message.info(`已将 ${replaced} 个未核验地点替换为数据库真实资源`);
      this.waypoints = this.withHotelRecommendations(mapped);
      this.drawRoute(true);
      this.persistDraft();
    },
    withHotelRecommendations(waypoints) {
      const hotels = this.places.filter(
        (place) => this.placeType(place) === "hotel"
      );
      if (!hotels.length || !waypoints.length) return waypoints;
      const dayNumbers = [
        ...new Set(waypoints.map((item) => Number(item.day || 1))),
      ].sort((a, b) => a - b);
      const overnightDays =
        dayNumbers.length > 1 ? dayNumbers.slice(0, -1) : dayNumbers;
      const result = [];
      let previousHotel = null;
      dayNumbers.forEach((day) => {
        const items = waypoints.filter(
          (item) => Number(item.day || 1) === day && !item.autoRecommended
        );
        const manualHotels = items.filter((item) => item.placeType === "hotel");
        const dayStops = items.filter((item) => item.placeType !== "hotel");
        result.push(...dayStops, ...manualHotels);
        if (!overnightDays.includes(day) || manualHotels.length) return;
        const anchor = [...dayStops]
          .reverse()
          .find((item) => item.latitude && item.longitude);
        if (!anchor) return;
        const nextDay = dayNumbers.find((number) => number > day);
        const nextAnchor = nextDay
          ? waypoints.find(
              (item) =>
                Number(item.day || 1) === nextDay &&
                item.placeType !== "hotel" &&
                item.latitude &&
                item.longitude
            )
          : null;
        const budgetCap = this.hotelBudgetCap();
        const nearest = hotels
          .filter((hotel) => hotel.latitude && hotel.longitude)
          .map((hotel) => {
            const distance = this.distanceKm(anchor, hotel);
            const nextDistance = nextAnchor
              ? this.distanceKm(hotel, nextAnchor)
              : 0;
            const price = Number(hotel.priceMin || 0);
            const budgetPenalty =
              price && price > budgetCap ? (price - budgetCap) / 80 : 0;
            const stayBonus =
              previousHotel && previousHotel.name === hotel.name ? -1.5 : 0;
            return {
              hotel,
              distance,
              score:
                distance * 0.65 +
                nextDistance * 0.25 +
                budgetPenalty +
                stayBonus,
            };
          })
          .sort((a, b) => a.score - b.score)[0];
        if (!nearest) return;
        previousHotel = nearest.hotel;
        result.push({
          uid: Date.now() + 1000 + day,
          day,
          name: nearest.hotel.name,
          note: `智能住宿推荐 · 距当日最后地点约${nearest.distance.toFixed(
            1
          )}公里${
            nearest.hotel.priceMin ? ` · ¥${nearest.hotel.priceMin}起` : ""
          } · 可按需预订`,
          latitude: nearest.hotel.latitude,
          longitude: nearest.hotel.longitude,
          placeType: "hotel",
          placeId: nearest.hotel.sourceId || null,
          sourceId: nearest.hotel.sourceId || null,
          cover: nearest.hotel.cover,
          autoRecommended: true,
          visitDate: this.dateForDay(day),
        });
      });
      return result;
    },
    hotelBudgetCap() {
      const value = String(this.quick.budget || "");
      if (value.includes("500内")) return 260;
      if (value.includes("500-1500")) return 600;
      if (value.includes("1500-3000")) return 1200;
      return 2600;
    },
    dateForDay(day) {
      if (this.planSetup.timeMode !== "date" || !this.planSetup.startDate)
        return "";
      const d = new Date(this.planSetup.startDate + "T00:00:00");
      d.setDate(d.getDate() + Number(day || 1) - 1);
      return this.localDate(d);
    },
    localDate(date) {
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, "0");
      const day = String(date.getDate()).padStart(2, "0");
      return `${year}-${month}-${day}`;
    },
    cleanReply(reply) {
      return (reply || "")
        .replace(/```(?:json)?[\s\S]*?```/gi, "")
        .replace(/\[\s*\{[\s\S]*?\}\s*\]/g, "")
        .replace(/^#{0,6}\s*\d*[.、]?\s*.*(?:waypoints|JSON).*$/gim, "")
        .replace(/^\s*[-*]?\s*(?:waypoints|JSON)\s*[：:].*$/gim, "")
        .replace(/\n{3,}/g, "\n\n")
        .trim();
    },
    conciseReply(reply) {
      const cleaned = this.cleanReply(reply)
        .replace(/^#{1,6}\s*/gm, "")
        .replace(/\*\*/g, "")
        .replace(/\n{2,}/g, "\n");
      const summary =
        cleaned.length > 180 ? `${cleaned.slice(0, 180)}…` : cleaned;
      return `${
        summary || "路线已生成。"
      }\n\n酒店推荐、逐日里程、交通方式和邻近交通枢纽已同步到右侧规划面板，可继续DIY。`;
    },
    addPlace(p) {
      const center = this.map.getCenter(),
        zoom = this.map.getZoom();
      this.waypoints.push({
        uid: Date.now(),
        day: this.groupedDays.length || 1,
        name: p.name,
        note: p.address,
        latitude: p.latitude,
        longitude: p.longitude,
        placeType: this.placeType(p),
        placeId: p.sourceId || null,
        visitDate: this.dateForDay(this.groupedDays.length || 1),
      });
      this.waypoints = this.withHotelRecommendations(this.waypoints);
      this.selected = null;
      this.persistDraft();
      this.drawRoute(false).finally(() =>
        this.map.setView(center, zoom, { animate: false })
      );
    },
    remove(x) {
      this.waypoints = this.waypoints.filter((y) => y.uid !== x.uid);
      this.drawRoute(false);
      this.persistDraft();
    },
    move(x, d) {
      const i = this.waypoints.indexOf(x),
        n = i + d;
      if (n < 0 || n >= this.waypoints.length) return;
      this.waypoints.splice(i, 1);
      this.waypoints.splice(n, 0, x);
      this.waypoints = [...this.waypoints];
      this.drawRoute(false);
      this.persistDraft();
    },
    async drawRoute(fit = false) {
      return this.drawRoutesByDay(fit);
      if (this.polyline) this.map.removeLayer(this.polyline);
      const pts = this.waypoints
        .filter((x) => x.latitude && x.longitude)
        .map((x) => [x.latitude, x.longitude]);
      if (pts.length < 2) return;
      let line = pts;
      try {
        const coords = pts.map((x) => x[1] + "," + x[0]).join(";");
        const controller = new AbortController();
        const timer = setTimeout(() => controller.abort(), 10000);
        const response = await fetch(
          `https://router.project-osrm.org/route/v1/driving/${coords}?overview=full&geometries=geojson`,
          { signal: controller.signal }
        );
        clearTimeout(timer);
        const json = await response.json();
        if (json.routes && json.routes[0])
          line = json.routes[0].geometry.coordinates.map((x) => [x[1], x[0]]);
      } catch (e) {
        /* 路由服务超时时回退到直线，界面不中断 */
      }
      this.polyline = L.polyline(line, {
        color: "#655cf6",
        weight: 5,
        opacity: 0.85,
      }).addTo(this.map);
      if (fit)
        this.map.fitBounds(this.polyline.getBounds(), { padding: [80, 320] });
    },
    async drawRoutesByDay(fit = false) {
      this.polylines.forEach((x) => this.map.removeLayer(x));
      this.polylines = [];
      const allPts = this.waypoints
        .filter((x) => x.latitude && x.longitude)
        .map((x) => [Number(x.latitude), Number(x.longitude)]);
      if (!allPts.length) return;
      await Promise.all(
        this.groupedDays.map(async (day, index) => {
          const pts = day.items
            .filter((x) => x.latitude && x.longitude)
            .map((x) => [Number(x.latitude), Number(x.longitude)]);
          if (pts.length < 2) return;
          let line = pts;
          try {
            const coords = pts.map((x) => x[1] + "," + x[0]).join(";");
            const controller = new AbortController();
            const timer = setTimeout(() => controller.abort(), 8000);
            const response = await fetch(
              `https://router.project-osrm.org/route/v1/driving/${coords}?overview=full&geometries=geojson`,
              { signal: controller.signal }
            );
            clearTimeout(timer);
            const json = await response.json();
            if (json.routes && json.routes[0])
              line = json.routes[0].geometry.coordinates.map((x) => [
                x[1],
                x[0],
              ]);
          } catch (e) {}
          const poly = L.polyline(line, {
            color: this.dayColors[index % this.dayColors.length],
            weight: 6,
            opacity: 0.88,
            dashArray: index % 2 ? "10 6" : null,
          }).addTo(this.map);
          this.polylines.push(poly);
        })
      );
      if (fit)
        this.map.fitBounds(L.latLngBounds(allPts), {
          paddingTopLeft: [this.chatOpen ? 400 : 90, 150],
          paddingBottomRight: [350, 100],
          maxZoom: 14,
          animate: true,
        });
    },
    async importSaved(id) {
      const r = await this.$http.get("/route/detail/" + id);
      this.currentPlanId = Number(id);
      this.planTitle = r.data.plan.title || this.planTitle;
      this.setupVisible = false;
      const raw = r.data.plan.waypoints;
      this.waypoints = this.withHotelRecommendations(
        (typeof raw === "string" ? JSON.parse(raw) : raw).map((x, i) => {
          const place = this.places.find(
            (item) =>
              item.name === x.name ||
              item.name.includes(x.name || "") ||
              (x.name || "").includes(item.name)
          );
          return {
            ...x,
            ...(place
              ? {
                  latitude: place.latitude,
                  longitude: place.longitude,
                  placeType: x.placeType || this.placeType(place),
                  placeId: x.placeId || place.sourceId || null,
                  sourceId: x.sourceId || place.sourceId || null,
                  cover: x.cover || place.cover,
                  note: x.note || place.address,
                }
              : {}),
            uid: Date.now() + i,
          };
        })
      );
      this.drawRoute(true);
      this.persistDraft();
    },
    openDateAction() {
      if (!this.isLogin) return this.$router.push("/login?redirect=/route");
      if (!this.waypoints.length)
        return this.$message.warning("请先规划路线或从地图加入地点");
      this.actionStartDate =
        this.planSetup.startDate ||
        (this.waypoints.find((x) => x.visitDate) || {}).visitDate ||
        "";
      this.dateActionVisible = true;
    },
    async createScheduleNow() {
      if (!this.actionStartDate) return this.$message.warning("请选择出发日期");
      if (this.isPastDate(this.actionStartDate))
        return this.$message.warning("出发日期不能早于今天");
      this.planSetup.timeMode = "date";
      this.planSetup.startDate = this.actionStartDate;
      const base = new Date(this.actionStartDate + "T00:00:00");
      this.waypoints.forEach((item) => {
        const date = new Date(base);
        date.setDate(date.getDate() + Number(item.day || 1) - 1);
        item.visitDate = this.localDate(date);
      });
      this.dateActionVisible = false;
      this.savingSchedule = true;
      try {
        await this.saveRoute(true);
      } finally {
        this.savingSchedule = false;
      }
    },
    routePayload() {
      return {
        title: this.planTitle.trim() || `桂林${this.quick.days}日之旅`,
        description: "AI规划、真实资源推荐与用户DIY路线",
        waypoints: this.waypoints,
        totalDays: Math.max(...this.waypoints.map((item) => item.day || 1)),
      };
    },
    async ensureSavedPlan(silent = false) {
      if (!this.waypoints.length)
        throw new Error("请先规划路线或从地图加入地点");
      const payload = this.routePayload();
      if (this.currentPlanId) {
        await this.$http.put("/route/update", payload, {
          params: { id: this.currentPlanId },
        });
      } else {
        const response = await this.$http.post("/route/save", payload);
        this.currentPlanId = response.data.id;
      }
      this.persistDraft();
      if (!silent) this.$message.success("行程已保存");
      return { id: this.currentPlanId };
    },
    async saveRoute(generateSchedule = false) {
      if (!this.isLogin) {
        this.$router.push("/login");
        return;
      }
      if (!this.waypoints.length)
        return this.$message.warning("请先让AI生成路线或从地图加入地点");
      const saved = await this.ensureSavedPlan(true);
      await this.loadResources();
      if (generateSchedule) {
        await this.$http.delete(`/schedule/plan/${saved.id}/generated`);
        const preservedResponse = await this.$http.get("/schedule/my-list", {
          params: { planId: saved.id },
        });
        const bookedHotelSchedules = (preservedResponse.data || []).filter(
          (item) => item.referenceId && item.scheduleType === "hotel"
        );
        const dated = this.waypoints
          .filter((x) => x.visitDate)
          .sort((a, b) => Number(a.day || 1) - Number(b.day || 1));
        const reference = dated[0];
        const base = new Date(
          (this.planSetup.startDate || reference.visitDate) + "T00:00:00"
        );
        if (!this.planSetup.startDate && reference)
          base.setDate(base.getDate() - (Number(reference.day || 1) - 1));
        for (const group of this.groupedDays) {
          const day = Number(group.day || 1);
          const d = new Date(base);
          d.setDate(d.getDate() + day - 1);
          const scheduleDate =
            (group.items.find((item) => item.visitDate) || {}).visitDate ||
            this.localDate(d);
          const traffic = this.transportPlan(group.items);
          const trafficTime = this.transportScheduleTime(traffic);
          const first = group.items[0];
          const last = group.items[group.items.length - 1];
          await this.$http.post("/schedule/save", {
            planId: saved.id,
            scheduleDate,
            startTime: trafficTime[0],
            endTime: trafficTime[1],
            title: `第${day}天交通 · ${first.name}至${last.name}`,
            scheduleType: "transport",
            location: traffic.hub || first.name,
            notes: `预计路线里程 ${traffic.distanceKm} 公里 · 推荐${traffic.mode}`,
            travelAdvice: traffic.summary,
            status: "planned",
          });
          let activityPosition = 0;
          for (let index = 0; index < group.items.length; index += 1) {
            const item = group.items[index];
            const itemDate = item.visitDate || scheduleDate;
            const hotelBooking =
              item.placeType === "hotel"
                ? this.hotelBookingFor(item, itemDate, saved.id)
                : null;
            const hasReferenceSchedule =
              hotelBooking &&
              bookedHotelSchedules.some(
                (schedule) =>
                  Number(schedule.referenceId) === Number(hotelBooking.id) &&
                  schedule.scheduleDate === itemDate
              );
            if (hasReferenceSchedule) continue;
            const time =
              item.placeType === "hotel"
                ? ["19:30:00", "22:00:00"]
                : this.scheduleTime(activityPosition++);
            await this.$http.post("/schedule/save", {
              planId: saved.id,
              scheduleDate: itemDate,
              startTime: time[0],
              endTime: time[1],
              title: item.name,
              scheduleType:
                item.placeType === "hotel"
                  ? "hotel"
                  : item.placeType === "restaurant"
                  ? "meal"
                  : "activity",
              location: item.name,
              notes:
                (hotelBooking
                  ? `已预订住宿 · ${hotelBooking.roomName || "酒店房型"} · ${
                      hotelBooking.checkIn
                    }至${hotelBooking.checkOut}`
                  : item.note) ||
                (item.autoRecommended
                  ? "系统智能推荐住宿，尚未预订"
                  : "由行程规划自动生成"),
              travelAdvice: this.stopTravelAdvice(group.items, index),
              status: "planned",
            });
          }
        }
        this.$message.success("路线已按出发日期自动生成日程");
        this.$router.push("/profile/schedules?planId=" + saved.id);
        return;
      }
      this.$message.success("路线已保存，可继续订票、订酒店或选择日期生成日程");
    },
    hotelBookingFor(item, date, planId) {
      const activeStatuses = ["paid", "confirmed", "completed"];
      return this.allOrders.find(
        (order) =>
          order.kind === "hotel" &&
          activeStatuses.includes(order.status) &&
          Number(order.planId) === Number(planId) &&
          (order.hotelName === item.name ||
            String(order.hotelName || "").includes(item.name) ||
            String(item.name || "").includes(order.hotelName || "")) &&
          order.checkIn <= date &&
          date < order.checkOut
      );
    },
    isPastDate(value) {
      if (!value) return false;
      const selected = new Date(value + "T00:00:00");
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      return selected < today;
    },
    scheduleTime(position) {
      const slots = [
        ["08:30:00", "10:15:00"],
        ["10:30:00", "12:15:00"],
        ["13:30:00", "15:15:00"],
        ["15:30:00", "17:15:00"],
        ["17:30:00", "19:00:00"],
        ["19:15:00", "20:45:00"],
        ["21:00:00", "22:15:00"],
        ["22:20:00", "23:20:00"],
      ];
      return slots[Math.min(Number(position || 0), slots.length - 1)];
    },
    render(x) {
      return sanitizeHtml(marked(x || ""));
    },
  },
};
</script>
<style lang="less" scoped>
.map-page {
  height: calc(100vh - 60px);
  position: relative;
  overflow: hidden;
  background: #eef2f1;
}
.setup-mask {
  position: absolute;
  inset: 0;
  z-index: 1300;
  background: linear-gradient(
    120deg,
    rgba(232, 242, 255, 0.97),
    rgba(255, 255, 255, 0.93)
  );
  display: grid;
  place-items: center;
}
.setup-card {
  width: min(760px, calc(100vw - 40px));
  max-height: calc(100vh - 150px);
  overflow-y: auto;
  box-sizing: border-box;
  background: #fff;
  border-radius: 24px;
  padding: 34px 40px;
  box-shadow: 0 24px 70px rgba(58, 85, 140, 0.22);
}
.setup-card .el-form {
  display: grid;
  grid-template-columns: 1fr 1fr;
  column-gap: 20px;
}
.setup-card .el-form > .el-button {
  grid-column: 1/-1;
  width: 100%;
  margin-top: 4px;
}
.setup-card /deep/ .el-select {
  width: 100%;
}
.setup-card h1 {
  margin: 0;
  color: #13274a;
}
.setup-card p {
  color: #71809c;
  margin-bottom: 25px;
}
.flow-guide {
  display: flex;
  gap: 7px;
  align-items: center;
  background: #f1f5ff;
  color: #5263c9;
  border-radius: 12px;
  padding: 10px 12px;
  margin-bottom: 18px;
  font-size: 12px;
}
.flow-guide span {
  color: #aab4cf;
}
.setup-card .el-date-editor {
  margin: 10px 0 0;
  width: 100%;
}
.mode-choices {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 18px;
}
.mode-choices button {
  background: #f7f9fd;
  border: 2px solid transparent;
  border-radius: 14px;
  padding: 15px;
  text-align: left;
  cursor: pointer;
}
.mode-choices button.active {
  border-color: #5368f5;
  background: #eef0ff;
}
.mode-choices b,
.mode-choices small {
  display: block;
}
.mode-choices small {
  color: #8892a5;
  margin-top: 5px;
}
.stop-date {
  width: 132px !important;
  margin-top: 6px;
}
header {
  height: 64px;
  background: rgba(255, 255, 255, 0.96);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 28px;
  position: absolute;
  z-index: 900;
  top: 0;
  left: 0;
  right: 0;
  box-shadow: 0 2px 10px rgba(20, 40, 35, 0.08);
}
header b {
  font-size: 18px;
  color: #24362f;
}
header span {
  color: #7d8c86;
  font-size: 13px;
}
.layer-switch {
  display: flex;
  gap: 5px;
}
.layer-switch button {
  border: 1px solid #dce4e1;
  background: #fff;
  padding: 7px 12px;
  border-radius: 7px;
  cursor: pointer;
}
.layer-switch .active {
  background: #655cf6;
  color: #fff;
  border-color: #655cf6;
}
#routeMap {
  position: absolute;
  inset: 0;
  top: 64px;
}
.search {
  position: absolute;
  z-index: 800;
  top: 145px;
  left: 24px;
  width: 330px;
}
.search /deep/ input {
  border: 0;
  box-shadow: 0 8px 25px rgba(0, 0, 0, 0.13);
  height: 48px;
}
.whale {
  position: absolute;
  z-index: 1000;
  left: 25px;
  top: 208px;
  width: 58px;
  height: 58px;
  border: 3px solid #fff;
  border-radius: 50%;
  background: #655cf6;
  font-size: 30px;
  box-shadow: 0 7px 22px rgba(70, 60, 220, 0.35);
  cursor: pointer;
}
.whale small {
  display: block;
  color: #fff;
  font-size: 8px;
  margin-top: -5px;
}
.chat,
.route-panel,
.legend,
.place-card {
  position: absolute;
  z-index: 850;
  background: rgba(255, 255, 255, 0.97);
  box-shadow: 0 12px 35px rgba(24, 43, 37, 0.18);
  border-radius: 14px;
}
.chat {
  left: 20px;
  top: 274px;
  width: 390px;
  height: calc(100% - 295px);
  display: flex;
  flex-direction: column;
}
.panel-head {
  padding: 14px 16px;
  border-bottom: 1px solid #edf0ef;
  display: flex;
  justify-content: space-between;
}
.panel-head button,
.close {
  border: 0;
  background: #f2f3f5;
  border-radius: 50%;
  width: 28px;
  height: 28px;
  cursor: pointer;
}
.panel-summary {
  display: flex;
  align-items: center;
  gap: 10px;
  white-space: nowrap;
}
.panel-head .clear-plan-btn {
  width: auto;
  height: 28px;
  padding: 0 10px;
  border-radius: 6px;
  color: #f56c6c;
  background: #fef0f0;
}
.quick {
  display: grid;
  grid-template-columns: 70px 1fr 70px 1fr auto;
  gap: 5px;
  padding: 10px;
}
.messages {
  flex: 1;
  overflow: auto;
  padding: 12px;
  background: #f8faf9;
}
.messages > div {
  margin-bottom: 10px;
  max-width: 88%;
  padding: 9px 11px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.55;
}
.messages .assistant {
  background: #fff;
}
.messages .user {
  background: #655cf6;
  color: #fff;
  margin-left: auto;
}
.send {
  display: flex;
  padding: 10px;
  gap: 5px;
}
.route-panel {
  right: 22px;
  top: 145px;
  width: 330px;
  max-height: calc(100% - 175px);
  overflow: auto;
}
.empty {
  text-align: center;
  color: #9aa6a1;
  padding: 45px 10px;
}
.empty i {
  font-size: 38px;
}
.days {
  padding: 10px;
}
.day h4 {
  color: var(--day-color);
}
.day h4 small {
  float: right;
  color: #aaa;
}
.stop {
  display: flex;
  gap: 9px;
  align-items: center;
  border-left: 4px solid var(--day-color);
  padding: 8px;
  margin-bottom: 5px;
  background: #f8f8fe;
}
.stop > span {
  background: var(--day-color);
  color: #fff;
  border-radius: 50%;
  width: 21px;
  height: 21px;
  text-align: center;
}
.stop > div:nth-child(2) {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.stop small {
  color: #999;
  margin-top: 3px;
}
.booking-guide {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-top: 7px;
  padding: 6px 8px;
  border-radius: 8px;
  background: #fff6e8;
  color: #9a6416;
  font-size: 11px;
}
.booking-guide button {
  flex: none;
  border: 0;
  border-radius: 7px;
  padding: 4px 8px;
  background: #ff8a22;
  color: #fff;
  cursor: pointer;
}
.route-actions {
  position: sticky;
  bottom: -10px;
  display: grid;
  grid-template-columns: 1fr 1.35fr;
  gap: 8px;
  padding: 10px 0 2px;
  background: rgba(255, 255, 255, 0.98);
}
.route-actions .el-button {
  margin: 0;
}
.date-action {
  box-shadow: 0 7px 18px rgba(230, 162, 60, 0.38);
  animation: date-action-pulse 1.8s ease-in-out infinite;
}
.date-action-tip {
  margin: 0 0 18px;
  color: #6d788c;
  line-height: 1.7;
}
@keyframes date-action-pulse {
  50% {
    transform: translateY(-2px);
    box-shadow: 0 10px 25px rgba(230, 162, 60, 0.54);
  }
}
.traffic-advice {
  margin: 6px 0 9px;
  padding: 8px 10px;
  border-radius: 10px;
  background: linear-gradient(135deg, #eef7ff, #f5f2ff);
  border: 1px solid #dbe8ff;
  color: #52627d;
  font-size: 12px;
  line-height: 1.55;
}
.ops button {
  border: 0;
  background: none;
  cursor: pointer;
}
.legend {
  right: 370px;
  top: 145px;
  width: 200px;
  padding: 13px;
}
.legend label {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-top: 10px;
  font-size: 13px;
}
.legend label i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.legend label span {
  margin-left: auto;
  color: #999;
}
.legend-toggle {
  float: right;
  border: 0;
  background: #eef2ff;
  color: #5060d8;
  border-radius: 12px;
  padding: 3px 9px;
  cursor: pointer;
}
.resource-bar {
  position: absolute;
  z-index: 910;
  top: 76px;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  gap: 9px;
  align-items: center;
  padding: 8px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 15px;
  box-shadow: 0 8px 25px rgba(39, 58, 90, 0.16);
  white-space: nowrap;
}
.resource-bar button {
  border: 0;
  background: #fff;
  border-radius: 10px;
  padding: 10px 13px;
  font-weight: 600;
  color: #28354a;
  box-shadow: 0 3px 10px rgba(35, 52, 80, 0.1);
  cursor: pointer;
}
.resource-bar button span {
  font-size: 18px;
  margin-right: 5px;
}
.resource-bar em {
  font-style: normal;
  background: #ff6a00;
  color: #fff;
  border-radius: 9px;
  padding: 1px 5px;
  font-size: 10px;
  margin-left: 4px;
}
.resource-bar .collapse-resource {
  color: #5c6fe8;
  background: #eef1ff;
  box-shadow: none;
}
.resource-bar.collapsed {
  left: auto;
  right: 22px;
  transform: none;
  padding: 5px;
}
.resource-drawer {
  position: absolute;
  z-index: 920;
  top: 139px;
  left: 50%;
  transform: translateX(-50%);
  width: 420px;
  max-height: 360px;
  overflow: auto;
  background: #fff;
  border-radius: 14px;
  padding: 14px;
  box-shadow: 0 16px 45px rgba(31, 47, 78, 0.22);
}
.drawer-head,
.resource-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.drawer-head {
  padding-bottom: 10px;
  border-bottom: 1px solid #edf0f5;
}
.drawer-head button,
.resource-item button {
  border: 0;
  background: #eef1ff;
  color: #5267e8;
  border-radius: 8px;
  padding: 6px 10px;
  cursor: pointer;
}
.resource-item {
  padding: 12px 3px;
  border-bottom: 1px solid #f0f2f6;
}
.resource-item small {
  display: block;
  color: #98a1b1;
  margin-top: 4px;
}
.resource-item > span {
  color: #ff6500;
}
.plan-title {
  width: 205px;
}
.plan-title /deep/ input {
  font-weight: 700;
  color: #26344b;
}
.place-card {
  left: 50%;
  top: 52%;
  transform: translate(-50%, -50%);
  width: 390px;
  overflow: hidden;
}
.place-card > img {
  width: 100%;
  height: 205px;
  object-fit: cover;
}
.place-card > div {
  padding: 18px;
}
.place-card h2 {
  margin: 7px 0;
}
.place-card p {
  color: #65736e;
  line-height: 1.5;
  max-height: 45px;
  overflow: hidden;
}
.place-card small {
  color: #ef6a6a;
}
.coords {
  color: #9ba5a1;
  margin: 12px 0;
}
.close {
  position: absolute;
  right: 12px;
  top: 12px;
  z-index: 2;
}
.card-enter-active,
.card-leave-active {
  transition: 0.2s;
}
.card-enter,
.card-leave-to {
  opacity: 0;
  transform: translate(-50%, -45%);
}
@media (max-width: 900px) {
  .legend {
    display: none;
  }
  .route-panel {
    width: 260px;
  }
  .chat {
    width: 310px;
  }
}
</style>
<style>
.poi {
  background: transparent !important;
  border: 0 !important;
}
.poi div {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: #e3a526;
  border: 3px solid #fff;
  display: grid;
  place-items: center;
  box-shadow: 0 3px 8px rgba(0, 0, 0, 0.25);
}
.poi span {
  display: block;
  background: #fff;
  padding: 2px 5px;
  border-radius: 3px;
  font-size: 10px;
  width: max-content;
  max-width: 90px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.labels-hidden .poi span {
  display: none;
}
.labels-hidden .poi div {
  transform: scale(0.82);
}
</style>
