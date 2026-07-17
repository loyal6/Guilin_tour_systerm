<template>
  <el-card shadow="never"
    ><div slot="header" class="head">
      <div>
        <b>我的日程</b
        ><small>选择日期生成后显示当前行程；门票、酒店和时间仍可继续调整</small>
      </div>
      <div>
        <el-button
          type="warning"
          size="small"
          icon="el-icon-upload2"
          class="import-guide"
          @click="openImport()"
          >导入行程</el-button
        ><el-button size="small" @click="add">添加安排</el-button
        ><el-button
          type="primary"
          size="small"
          :disabled="!list.length"
          @click="exportSchedule"
          >导出移动日程</el-button
        >
      </div>
    </div>
    <el-alert
      v-if="list.length"
      title="完成规划和模拟支付后，相关内容会自动进入这里。导出后可为本次桂林之旅评分。"
      type="success"
      show-icon
      :closable="false"
    />
    <el-empty
      v-if="!list.length"
      description="尚未生成日程，请先从规划页面选择日期或导入已保存行程"
    >
      <el-button
        type="warning"
        icon="el-icon-upload2"
        class="empty-import"
        @click="openImport()"
        >导入行程</el-button
      >
    </el-empty>
    <div v-else class="schedule-groups">
      <section
        v-for="(day, dayIndex) in groupedScheduleDays"
        :key="day.date"
        class="schedule-day"
      >
        <div class="day-header">
          <span class="day-index">第 {{ dayIndex + 1 }} 天</span>
          <b>{{ day.date }}</b>
          <small>{{ day.items.length }} 项安排</small>
        </div>
        <el-timeline class="timeline">
          <el-timeline-item
            v-for="x in day.items"
            :key="x.id"
            :timestamp="x.startTime || '时间待定'"
            placement="top"
            color="#4b7cff"
          >
            <el-card>
              <div class="item-head">
                <div>
                  <el-tag size="mini">{{
                    typeText[x.scheduleType] || x.scheduleType
                  }}</el-tag>
                  <b>{{ x.title }}</b>
                </div>
                <div>
                  <el-button type="text" @click="edit(x)">修改</el-button>
                  <el-button type="text" class="danger" @click="remove(x)">
                    删除
                  </el-button>
                </div>
              </div>
              <p>
                <i class="el-icon-location" />
                {{ x.location || "待确定地点" }}　{{ x.startTime || "" }} -
                {{ x.endTime || "" }}
              </p>
              <p v-if="x.notes">{{ x.notes }}</p>
              <p v-if="x.travelAdvice" class="advice">
                💡 {{ x.travelAdvice }}
              </p>
              <div v-if="bookingKind(x)" class="booking-action">
                <el-tag v-if="isScheduleBooked(x)" type="success" size="small">
                  <i class="el-icon-success" /> 已预订
                </el-tag>
                <el-button
                  v-else
                  :type="bookingKind(x) === 'hotel' ? 'success' : 'primary'"
                  size="mini"
                  :icon="bookingKind(x) === 'hotel' ? 'el-icon-office-building' : 'el-icon-tickets'"
                  @click="goScheduleBooking(x)"
                >
                  {{ bookingKind(x) === "hotel" ? "预订酒店" : "预订门票" }}
                </el-button>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
      </section>
    </div>
    <el-dialog
      title="从我的行程生成日程"
      :visible.sync="importVisible"
      width="520px"
    >
      <el-alert
        title="选择已保存行程和出发日期，系统会自动按天次生成游览时间与出行建议"
        type="info"
        :closable="false"
        show-icon
      />
      <el-form :model="importForm" label-width="90px" class="import-form">
        <el-form-item label="选择行程">
          <el-select
            v-model="importForm.planId"
            placeholder="请选择行程"
            style="width: 100%"
          >
            <el-option
              v-for="plan in plans"
              :key="plan.id"
              :label="plan.title + ' · ' + plan.totalDays + '天'"
              :value="plan.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="出发日期">
          <el-date-picker
            v-model="importForm.startDate"
            value-format="yyyy-MM-dd"
            type="date"
            :picker-options="futureDatePicker"
            placeholder="选择第1天日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="importVisible = false">取消</el-button>
        <el-button type="primary" :loading="importing" @click="importPlan">
          生成日程
        </el-button>
      </span>
    </el-dialog>
    <el-dialog title="安排日程" :visible.sync="visible" width="560px"
      ><el-form :model="form" label-width="85px"
        ><el-form-item label="已有预订"
          ><el-select
            v-model="booking"
            clearable
            @change="useBooking"
            placeholder="选择门票或酒店订单"
            ><el-option
              v-for="o in bookings"
              :key="o.kind + o.id"
              :label="
                (o.kind === 'hotel' ? '酒店 · ' : '门票 · ') +
                (o.hotelName || o.ticketName)
              "
              :value="o.kind + ':' + o.id" /></el-select></el-form-item
        ><el-form-item label="类型"
          ><el-select v-model="form.scheduleType"
            ><el-option
              v-for="(v, k) in typeText"
              :key="k"
              :label="v"
              :value="k" /></el-select></el-form-item
        ><el-form-item label="标题"
          ><el-input v-model="form.title" /></el-form-item
        ><el-form-item label="日期"
          ><el-date-picker
            v-model="form.scheduleDate"
            :picker-options="futureDatePicker"
            value-format="yyyy-MM-dd" /></el-form-item
        ><el-form-item label="时间"
          ><el-time-picker
            is-range
            v-model="timeRange"
            value-format="HH:mm:ss"
            range-separator="至"
            start-placeholder="开始"
            end-placeholder="结束" /></el-form-item
        ><el-form-item label="地点"
          ><el-input v-model="form.location" /></el-form-item
        ><el-form-item label="出行建议"
          ><el-input
            type="textarea"
            v-model="form.travelAdvice" /></el-form-item></el-form
      ><span slot="footer"
        ><el-button @click="visible = false">取消</el-button
        ><el-button type="primary" @click="save">保存</el-button></span
      ></el-dialog
    >
    <el-dialog
      title="为本次旅程评分"
      :visible.sync="reviewVisible"
      width="440px"
      ><p>日程已导出。你的评价将在管理员审核通过后展示。</p>
      <el-rate v-model="review.rating" show-text /><el-input
        class="review"
        type="textarea"
        :rows="4"
        v-model="review.content"
        placeholder="分享规划、预订和日程体验…"
      /><span slot="footer"
        ><el-button @click="reviewVisible = false">稍后评价</el-button
        ><el-button type="primary" @click="submitReview"
          >提交评价</el-button
        ></span
      ></el-dialog
    ></el-card
  >
</template>
<script>
export default {
  watch: {
    "$route.query.planId"() {
      this.load();
    },
  },
  computed: {
    groupedScheduleDays() {
      const groups = {};
      this.list.forEach((item) => {
        const date = item.scheduleDate || "日期待定";
        (groups[date] || (groups[date] = [])).push(item);
      });
      return Object.keys(groups)
        .sort()
        .map((date) => ({ date, items: groups[date] }));
    },
  },
  data() {
    return {
      list: [],
      plans: [],
      bookings: [],
      allBookings: [],
      places: [],
      visible: false,
      importVisible: false,
      importing: false,
      importForm: { planId: null, startDate: "" },
      reviewVisible: false,
      review: { rating: 5, content: "" },
      form: {},
      timeRange: [],
      booking: null,
      futureDatePicker: {
        disabledDate: (date) =>
          date.getTime() < new Date().setHours(0, 0, 0, 0),
      },
      typeText: {
        activity: "游览活动",
        ticket: "门票预订",
        hotel: "酒店住宿",
        transport: "交通出行",
        meal: "餐饮",
      },
      loadVersion: 0,
    };
  },
  async created() {
    await this.load();
    if (this.$route.query.importPlanId)
      this.openImport(Number(this.$route.query.importPlanId));
  },
  methods: {
    async load() {
      const loadVersion = ++this.loadVersion;
      const activePlanId = Number(this.$route.query.planId || 0) || null;
      const [s, p, t, h, places, hotelCatalog] = await Promise.all([
        this.$http.get("/schedule/my-list", {
          params: activePlanId ? { planId: activePlanId } : {},
        }),
        this.$http.get("/route/my-list"),
        this.$http.get("/order/list", { params: { page: 1, size: 100 } }),
        this.$http.get("/hotel/my-orders"),
        this.$http.get("/map/places"),
        this.$http.get("/hotel/list", { params: { page: 1, size: 100 } }),
      ]);
      if (loadVersion !== this.loadVersion) return;
      this.list = s.data || [];
      this.plans = p.data || [];
      this.allBookings = [
        ...(t.data?.records || []).map((x) => ({ ...x, kind: "ticket" })),
        ...(h.data || []).map((x) => ({ ...x, kind: "hotel" })),
      ].filter((item) => !["cancelled", "refunded"].includes(item.status));
      this.bookings = this.allBookings.filter((item) =>
        ["paid", "confirmed", "completed"].includes(item.status)
      );
      const hotels = hotelCatalog.data?.records || [];
      const mapPlaces = (places.data || []).map((place) => {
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
            }
          : place;
      });
      const missingHotels = hotels
        .filter(
          (hotel) =>
            !mapPlaces.some(
              (place) =>
                place.category === "hotel" &&
                (Number(place.sourceId) === Number(hotel.id) ||
                  place.name === hotel.name)
            )
        )
        .map((hotel) => ({
          id: 10000 + Number(hotel.id),
          sourceId: hotel.id,
          name: hotel.name,
          category: "hotel",
          latitude: hotel.latitude,
          longitude: hotel.longitude,
          address: hotel.address,
          description: hotel.description,
          cover: hotel.cover,
        }));
      this.places = mapPlaces.concat(missingHotels);
    },
    openImport(planId) {
      this.importForm = {
        planId: planId || (this.plans[0] && this.plans[0].id) || null,
        startDate: "",
      };
      this.importVisible = true;
    },
    async importPlan() {
      if (!this.importForm.planId || !this.importForm.startDate)
        return this.$message.warning("请选择行程和出发日期");
      if (this.isPastDate(this.importForm.startDate))
        return this.$message.warning("出发日期不能早于今天");
      const plan = this.plans.find(
        (x) => Number(x.id) === Number(this.importForm.planId)
      );
      if (!plan) return this.$message.warning("未找到所选行程");
      const sourceWaypoints =
        typeof plan.waypoints === "string"
          ? JSON.parse(plan.waypoints || "[]")
          : plan.waypoints || [];
      const waypoints = this.withHotelRecommendations(
        sourceWaypoints.map((item) => {
          const expectedType = item.placeType || "scenic";
          const candidates = this.places.filter(
            (place) => this.placeType(place) === expectedType
          );
          const matched =
            candidates.find((place) => place.name === item.name) ||
            candidates.find(
              (place) =>
                item.sourceId &&
                Number(place.sourceId) === Number(item.sourceId)
            ) ||
            candidates.find(
              (place) =>
                place.name.includes(item.name || "") ||
                (item.name || "").includes(place.name)
            );
          return matched
            ? {
                ...item,
                name: matched.name,
                sourceId: item.sourceId || matched.sourceId,
                placeId: item.placeId || matched.sourceId,
                placeType: item.placeType || this.placeType(matched),
                latitude: matched.latitude,
                longitude: matched.longitude,
                cover: item.cover || matched.cover,
              }
            : item;
        })
      );
      if (!waypoints.length)
        return this.$message.warning("该行程暂无可导入地点");
      const existing = await this.$http.get("/schedule/my-list", {
        params: { planId: plan.id },
      });
      const bookedHotelSchedules = (existing.data || []).filter(
        (item) => item.referenceId && item.scheduleType === "hotel"
      );
      this.importing = true;
      try {
        await this.$http.delete(`/schedule/plan/${plan.id}/generated`);
        const base = new Date(this.importForm.startDate + "T00:00:00");
        const dayPositions = {};
        const dayGroups = {};
        waypoints.forEach((x) =>
          (dayGroups[x.day || 1] || (dayGroups[x.day || 1] = [])).push(x)
        );
        for (const dayKey of Object.keys(dayGroups).sort(
          (a, b) => Number(a) - Number(b)
        )) {
          const day = Number(dayKey);
          const date = new Date(base);
          date.setDate(date.getDate() + day - 1);
          const scheduleDate = this.localDate(date);
          const sameDay = dayGroups[day] || [];
          const first = sameDay[0] && sameDay[0].name;
          const last =
            sameDay[sameDay.length - 1] && sameDay[sameDay.length - 1].name;
          const traffic = this.transportPlan(sameDay);
          const trafficTime = this.transportScheduleTime(traffic);
          await this.$http.post("/schedule/save", {
            planId: plan.id,
            scheduleDate,
            startTime: trafficTime[0],
            endTime: trafficTime[1],
            title: `第${day}天交通 · ${first}至${last}`,
            scheduleType: "transport",
            location: traffic.hub || first,
            notes: `预计路线里程 ${traffic.distanceKm} 公里 · 推荐${traffic.mode}`,
            travelAdvice: traffic.summary,
            status: "planned",
          });
          for (let index = 0; index < sameDay.length; index += 1) {
            const x = sameDay[index];
            const hotelBooking =
              x.placeType === "hotel"
                ? this.hotelBookingFor(x, scheduleDate, plan.id)
                : null;
            const hasReferenceSchedule =
              hotelBooking &&
              bookedHotelSchedules.some(
                (schedule) =>
                  Number(schedule.referenceId) === Number(hotelBooking.id) &&
                  schedule.scheduleDate === scheduleDate
              );
            if (hasReferenceSchedule) continue;
            const position = dayPositions[day] || 0;
            if (x.placeType !== "hotel") dayPositions[day] = position + 1;
            const time =
              x.placeType === "hotel"
                ? ["19:30:00", "22:00:00"]
                : this.scheduleTime(position);
            await this.$http.post("/schedule/save", {
              planId: plan.id,
              scheduleDate,
              startTime: time[0],
              endTime: time[1],
              title: x.name,
              scheduleType:
                x.placeType === "hotel"
                  ? "hotel"
                  : x.placeType === "restaurant"
                  ? "meal"
                  : "activity",
              location: x.name,
              notes:
                (hotelBooking
                  ? `已预订住宿 · ${hotelBooking.roomName || "酒店房型"} · ${
                      hotelBooking.checkIn
                    }至${hotelBooking.checkOut}`
                  : x.note) ||
                (x.autoRecommended
                  ? "系统智能推荐住宿，尚未预订"
                  : "由已保存行程自动生成"),
              travelAdvice: this.stopTravelAdvice(sameDay, index),
              status: "planned",
            });
          }
        }
        this.importVisible = false;
        this.$message.success("行程已按天次自动生成日程");
        await this.$router.replace("/profile/schedules?planId=" + plan.id);
        await this.load();
      } finally {
        this.importing = false;
      }
    },
    placeType(place) {
      return ["town", "cave", "performance", "culture"].includes(place.category)
        ? "scenic"
        : place.category;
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
    waypointCoordinates(item) {
      if (item.latitude && item.longitude) return item;
      const expectedType = item.placeType || "scenic";
      const candidates = this.places.filter(
        (place) => this.placeType(place) === expectedType
      );
      const matched =
        candidates.find((place) => place.name === item.name) ||
        candidates.find(
          (place) =>
          place.name === item.name ||
          place.name.includes(item.name || "") ||
          (item.name || "").includes(place.name)
        );
      return matched || item;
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
        const anchor = this.waypointCoordinates(dayStops[dayStops.length - 1]);
        const nextDay = dayNumbers.find((number) => number > day);
        const nextStop = nextDay
          ? waypoints.find(
              (item) =>
                Number(item.day || 1) === nextDay && item.placeType !== "hotel"
            )
          : null;
        const nextAnchor = nextStop ? this.waypointCoordinates(nextStop) : null;
        const nearest = hotels
          .filter((hotel) => hotel.latitude && hotel.longitude)
          .map((hotel) => {
            const distance = this.distanceKm(anchor, hotel);
            const nextDistance = nextAnchor
              ? this.distanceKm(hotel, nextAnchor)
              : 0;
            return {
              hotel,
              distance,
              score:
                distance * 0.7 +
                nextDistance * 0.3 +
                (previousHotel && previousHotel.name === hotel.name ? -1.5 : 0),
            };
          })
          .sort((a, b) => a.score - b.score)[0];
        if (!nearest) return;
        previousHotel = nearest.hotel;
        result.push({
          name: nearest.hotel.name,
          day,
          placeType: "hotel",
          placeId: nearest.hotel.sourceId,
          sourceId: nearest.hotel.sourceId,
          latitude: nearest.hotel.latitude,
          longitude: nearest.hotel.longitude,
          autoRecommended: true,
          note: `智能住宿推荐 · 距当日最后地点约${nearest.distance.toFixed(
            1
          )}公里 · 可按需预订`,
        });
      });
      return result;
    },
    hotelBookingFor(item, date, planId) {
      return this.bookings.find(
        (order) =>
          order.kind === "hotel" &&
          Number(order.planId) === Number(planId) &&
          (order.hotelName === item.name ||
            String(order.hotelName || "").includes(item.name) ||
            String(item.name || "").includes(order.hotelName || "")) &&
          order.checkIn <= date &&
          date < order.checkOut
      );
    },
    bookingKind(item) {
      if (item.scheduleType === "hotel") return "hotel";
      if (item.scheduleType === "ticket") return "ticket";
      if (!["activity"].includes(item.scheduleType)) return "";
      const place = this.bookingPlace(item);
      return place && this.placeType(place) === "scenic" ? "ticket" : "";
    },
    bookingPlace(item) {
      const text = `${item.title || ""} ${item.location || ""}`;
      const expectedType = item.scheduleType === "hotel" ? "hotel" : "scenic";
      const candidates = this.places.filter(
        (place) => this.placeType(place) === expectedType
      );
      return candidates
        .filter(
          (place) =>
            text.includes(place.name) ||
            (!!item.title && place.name.includes(item.title)) ||
            (!!item.location && place.name.includes(item.location))
        )
        .sort((a, b) => b.name.length - a.name.length)[0];
    },
    scheduleBooking(item) {
      const kind = this.bookingKind(item);
      if (!kind) return null;
      if (item.referenceId) {
        const byReference = this.allBookings.find(
          (order) => order.kind === kind && Number(order.id) === Number(item.referenceId)
        );
        if (byReference) return byReference;
      }
      const place = this.bookingPlace(item);
      return this.allBookings.find((order) => {
        if (order.kind !== kind) return false;
        if (item.planId && order.planId && Number(order.planId) !== Number(item.planId)) return false;
        if (kind === "hotel") {
          const sameHotel =
            (place && place.sourceId && Number(order.hotelId) === Number(place.sourceId)) ||
            String(item.title || "").includes(order.hotelName || "") ||
            String(item.location || "").includes(order.hotelName || "");
          return sameHotel && (!item.scheduleDate || !order.checkIn ||
            (order.checkIn <= item.scheduleDate && item.scheduleDate < order.checkOut));
        }
        return (
          (place && place.sourceId && Number(order.spotId) === Number(place.sourceId)) ||
          String(item.title || "").includes(order.ticketName || "") ||
          String(order.ticketName || "").includes(item.title || "")
        ) && (!item.scheduleDate || !order.visitDate || order.visitDate === item.scheduleDate);
      }) || null;
    },
    isScheduleBooked(item) {
      return !!this.scheduleBooking(item);
    },
    goScheduleBooking(item) {
      const kind = this.bookingKind(item);
      const place = this.bookingPlace(item);
      const query = {
        returnTo: this.$route.fullPath,
        planId: item.planId || this.$route.query.planId || undefined,
        fromPlan: "1",
      };
      if (kind === "hotel") {
        query.checkIn = item.scheduleDate || "";
        const hotelId = place && place.sourceId;
        if (hotelId) this.$router.push({ path: `/hotel/${hotelId}`, query });
        else this.$router.push({ path: "/hotel", query: { ...query, keyword: item.location || item.title || "" } });
        return;
      }
      query.visitDate = item.scheduleDate || "";
      const spotId = place && place.sourceId;
      this.$router.push({
        path: "/ticket",
        query: spotId ? { ...query, spotId } : { ...query, keyword: item.location || item.title || "" },
      });
    },
    transportPlan(items) {
      if (!items.length)
        return {
          distanceKm: "0.0",
          mode: "步行",
          hub: "",
          summary: "当天暂无地点",
        };
      const located = items.map((item) => this.waypointCoordinates(item));
      let total = 0;
      for (let index = 1; index < located.length; index += 1)
        total += this.distanceKm(located[index - 1], located[index]);
      const first = located[0];
      const last = located[located.length - 1];
      const mode =
        total <= 2.5
          ? "步行或共享单车"
          : total <= 12
          ? "公交或网约车"
          : total <= 35
          ? "旅游专线或包车"
          : "城际大巴、动车或包车";
      const buffer =
        total <= 2.5
          ? "景点间预留15分钟"
          : total <= 12
          ? "景点间预留30分钟"
          : total <= 35
          ? "建议提前出发并预留60分钟"
          : "跨区域行程建议至少提前90分钟";
      const nearest = this.places
        .filter((place) => this.placeType(place) === "transport")
        .map((place) => ({ place, distance: this.distanceKm(first, place) }))
        .sort((a, b) => a.distance - b.distance)[0];
      const hub = nearest && nearest.distance <= 10 ? nearest.place.name : "";
      return {
        distanceKm: total.toFixed(1),
        mode,
        hub,
        summary: `地图距离估算：${items[0].name} → ${
          items[items.length - 1].name
        }，推荐${mode}，${buffer}`,
      };
    },
    stopTravelAdvice(items, index) {
      const current = items[index];
      if (current.placeType === "hotel")
        return `建议19:30前抵达${current.name}办理入住；该酒店为规划推荐，预订非必选`;
      if (index === 0) return this.transportPlan(items).summary;
      const previous = this.waypointCoordinates(items[index - 1]);
      const target = this.waypointCoordinates(current);
      const distance = this.distanceKm(previous, target);
      const mode =
        distance <= 2.5
          ? "步行或共享单车"
          : distance <= 12
          ? "公交或网约车"
          : "旅游专线或包车";
      return `${items[index - 1].name} → ${current.name}约${distance.toFixed(
        1
      )}公里，建议${mode}`;
    },
    transportScheduleTime(plan) {
      const distance = Number(plan.distanceKm || 0);
      if (distance > 35) return ["06:30:00", "08:30:00"];
      if (distance > 12) return ["07:00:00", "08:20:00"];
      if (distance > 2.5) return ["07:20:00", "08:20:00"];
      return ["07:45:00", "08:20:00"];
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
    localDate(date) {
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, "0");
      const day = String(date.getDate()).padStart(2, "0");
      return `${year}-${month}-${day}`;
    },
    isPastDate(value) {
      if (!value) return false;
      const selected = new Date(value + "T00:00:00");
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      return selected < today;
    },
    add() {
      this.form = {
        planId: Number(this.$route.query.planId || 0) || null,
        scheduleType: "activity",
        status: "planned",
      };
      this.timeRange = [];
      this.booking = null;
      this.visible = true;
    },
    edit(x) {
      this.form = { ...x };
      this.timeRange = x.startTime && x.endTime ? [x.startTime, x.endTime] : [];
      this.visible = true;
    },
    useBooking(v) {
      const [kind, id] = v.split(":");
      const o = this.bookings.find(
        (x) => x.kind === kind && String(x.id) === id
      );
      if (!o) return;
      if (kind === "hotel")
        Object.assign(this.form, {
          scheduleType: "hotel",
          referenceId: o.id,
          title: o.hotelName + " · " + o.roomName,
          scheduleDate: o.checkIn,
          location: o.hotelName,
          travelAdvice: "建议14:00后办理入住，提前确认入住人和酒店地址。",
        });
      else
        Object.assign(this.form, {
          scheduleType: "ticket",
          referenceId: o.id,
          title: o.ticketName,
          scheduleDate: o.visitDate,
          location: o.ticketName,
          travelAdvice: "建议提前30分钟到达，携带有效证件。",
        });
    },
    async save() {
      if (this.timeRange.length) {
        this.form.startTime = this.timeRange[0];
        this.form.endTime = this.timeRange[1];
      }
      await this.$http.post("/schedule/save", this.form);
      this.visible = false;
      this.load();
    },
    async remove(x) {
      await this.$http.delete("/schedule/" + x.id);
      this.load();
    },
    imagePlaceFor(item) {
      const text = `${item.title || ""} ${item.location || ""}`;
      const expectedType = item.scheduleType === "hotel" ? "hotel" :
        ["activity", "ticket"].includes(item.scheduleType) ? "scenic" : null;
      return this.places
        .filter((place) =>
          place.cover &&
          (!expectedType || this.placeType(place) === expectedType) &&
          text.includes(place.name)
        )
        .sort((a, b) => b.name.length - a.name.length)[0];
    },
    scheduleImageUrl(item) {
      const place = this.imagePlaceFor(item);
      if (!place) return "";
      return /^https?:\/\//.test(place.cover)
        ? `/api/map/place-image/${place.id}`
        : place.cover;
    },
    loadScheduleImage(url) {
      return new Promise((resolve) => {
        if (!url) return resolve(null);
        const image = new Image();
        const timer = setTimeout(() => resolve(null), 9000);
        image.crossOrigin = "anonymous";
        image.onload = () => {
          clearTimeout(timer);
          resolve(image);
        };
        image.onerror = () => {
          clearTimeout(timer);
          resolve(null);
        };
        image.src = url;
      });
    },
    drawCover(ctx, image, x, y, width, height) {
      if (!image) return false;
      const ratio = Math.max(width / image.width, height / image.height);
      const sourceWidth = width / ratio;
      const sourceHeight = height / ratio;
      const sourceX = (image.width - sourceWidth) / 2;
      const sourceY = (image.height - sourceHeight) / 2;
      ctx.drawImage(
        image,
        sourceX,
        sourceY,
        sourceWidth,
        sourceHeight,
        x,
        y,
        width,
        height
      );
      return true;
    },
    async exportSchedule() {
      if (!this.list.length) return this.$message.warning("暂无可导出的日程");
      const scale = 2,
        width = 1100,
        left = 55,
        scheduleWidth = 650,
        memoX = 755,
        memoWidth = 290,
        itemHeight = 76,
        dayHeight = 58,
        height = Math.max(
          920,
          235 +
            this.list.length * itemHeight +
            this.groupedScheduleDays.length * dayHeight
        );
      const canvas = document.createElement("canvas");
      canvas.width = width * scale;
      canvas.height = height * scale;
      const ctx = canvas.getContext("2d");
      ctx.scale(scale, scale);
      ctx.fillStyle = "#fff59b";
      ctx.fillRect(0, 0, width, height);
      ctx.fillStyle = "#101010";
      ctx.font = "bold 58px Georgia, 'Times New Roman', serif";
      ctx.fillText("TRAVEL TO", left, 73);
      ctx.fillText("GUILIN", left, 132);
      ctx.font = "bold 20px Microsoft YaHei, sans-serif";
      ctx.fillText("桂林旅行日程 · 行程 / 门票 / 酒店 / 交通", left, 170);

      const dates = this.groupedScheduleDays.map((day) => day.date);
      ctx.fillStyle = "#222";
      ctx.font = "bold 16px Microsoft YaHei, sans-serif";
      ctx.fillText(`D-DAY ${String(dates.length).padStart(2, "0")}`, 930, 58);
      ctx.font = "15px Microsoft YaHei, sans-serif";
      ctx.fillText(
        dates.length > 1
          ? `${dates[0]} — ${dates[dates.length - 1]}`
          : dates[0],
        820,
        88
      );

      ctx.font = "bold 17px Georgia, serif";
      ctx.fillText("SCHEDULE", left, 210);
      ctx.fillText("MEMO", memoX, 210);
      ctx.fillRect(left, 220, scheduleWidth, 3);
      ctx.fillRect(memoX, 220, memoWidth, 3);

      const wrap = (text, x, y, maxWidth, lineHeight, maxLines = 2) => {
        let line = "";
        let lines = 0;
        for (const ch of String(text || "")) {
          if (ctx.measureText(line + ch).width > maxWidth) {
            ctx.fillText(line, x, y);
            line = ch;
            y += lineHeight;
            lines += 1;
            if (lines >= maxLines - 1) break;
          } else line += ch;
        }
        if (line) ctx.fillText(line, x, y);
        return y;
      };

      let y = 252;
      this.groupedScheduleDays.forEach((day, dayIndex) => {
        ctx.fillStyle = dayIndex % 2 ? "#198c69" : "#111";
        ctx.font = "bold 19px Microsoft YaHei, sans-serif";
        ctx.fillText(`DAY ${dayIndex + 1}`, left, y);
        ctx.font = "16px Microsoft YaHei, sans-serif";
        ctx.fillText(day.date, left + 88, y);
        y += 27;
        day.items.forEach((item) => {
          const time = String(item.startTime || "待定").slice(0, 5);
          ctx.strokeStyle = "#1d1d1d";
          ctx.lineWidth = 1.5;
          ctx.beginPath();
          ctx.moveTo(left + 42, y + 8);
          ctx.lineTo(left + 42, y + itemHeight - 9);
          ctx.stroke();
          ctx.fillStyle = "#fffbe0";
          ctx.fillRect(left, y, 78, 29);
          ctx.strokeRect(left, y, 78, 29);
          ctx.fillStyle = "#151515";
          ctx.font = "bold 15px Microsoft YaHei, sans-serif";
          ctx.fillText(time, left + 12, y + 20);
          ctx.font = "bold 18px Microsoft YaHei, sans-serif";
          wrap(item.title || "旅行安排", left + 98, y + 20, 500, 22, 2);
          ctx.fillStyle = "#5c5c52";
          ctx.font = "14px Microsoft YaHei, sans-serif";
          wrap(
            item.travelAdvice || item.location || "请提前查看交通与天气",
            left + 98,
            y + 47,
            500,
            18,
            1
          );
          y += itemHeight;
        });
        y += 28;
      });

      const memoItems = [];
      const usedPlaces = new Set();
      for (const item of this.list) {
        const place = this.imagePlaceFor(item);
        if (place && !usedPlaces.has(place.id)) {
          usedPlaces.add(place.id);
          memoItems.push({ item, place, url: this.scheduleImageUrl(item) });
        }
      }
      const memoLimit = Math.min(
        3,
        Math.max(2, Math.floor((height - 260) / 205))
      );
      const selectedMemoItems = memoItems.slice(0, memoLimit);
      const images = await Promise.all(
        selectedMemoItems.map((entry) => this.loadScheduleImage(entry.url))
      );
      ctx.fillStyle = "rgba(255,255,255,.48)";
      ctx.fillRect(memoX, 235, memoWidth, height - 280);
      selectedMemoItems.forEach((entry, index) => {
        const top = 260 + index * 205;
        ctx.fillStyle = "#fff";
        ctx.fillRect(memoX + 24, top, memoWidth - 48, 143);
        const drawn = this.drawCover(
          ctx,
          images[index],
          memoX + 34,
          top + 10,
          memoWidth - 68,
          123
        );
        if (!drawn) {
          ctx.fillStyle = index % 2 ? "#d7eadf" : "#e6dfc1";
          ctx.fillRect(memoX + 34, top + 10, memoWidth - 68, 123);
          ctx.fillStyle = "#6f765f";
          ctx.font = "15px Microsoft YaHei, sans-serif";
          ctx.fillText("地点图片加载中", memoX + 82, top + 77);
        }
        ctx.fillStyle = "#222";
        ctx.font = "bold 15px Microsoft YaHei, sans-serif";
        wrap(
          `• ${entry.place.name}`,
          memoX + 20,
          top + 168,
          memoWidth - 40,
          18,
          1
        );
        ctx.fillStyle = "#1e1e1e";
        ctx.fillRect(memoX + 105, top - 7, 74, 16);
      });

      ctx.fillStyle = "#313126";
      ctx.font = "13px Microsoft YaHei, sans-serif";
      ctx.fillText("图片来源：桂林旅游资源数据库", memoX + 20, height - 35);
      const a = document.createElement("a");
      a.href = canvas.toDataURL("image/jpeg", 0.94);
      a.download = "桂林旅行日程.jpg";
      a.click();
      const user = this.$store.getters.userInfo || {};
      const userId = user.id || user.userId;
      if (userId) {
        localStorage.removeItem(`guilin_route_draft_${userId}`);
        sessionStorage.setItem(
          `guilin_route_reset_after_export_${userId}`,
          "1"
        );
      }
      localStorage.removeItem("guilin_route_draft");
      sessionStorage.removeItem("guilin_route_draft_guest");
      this.reviewVisible = true;
    },
    async submitReview() {
      if (!this.review.content.trim())
        return this.$message.warning("请填写评价内容");
      await this.$http.post("/comment/add", {
        targetId: 0,
        targetType: "system",
        rating: this.review.rating,
        content: this.review.content,
      });
      this.reviewVisible = false;
      this.$message.success("评价已提交，审核通过后展示");
    },
  },
};
</script>
<style scoped>
.head,
.item-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.head small {
  display: block;
  color: #999;
  margin-top: 5px;
}
.schedule-groups {
  margin-top: 24px;
}
.schedule-day {
  margin-bottom: 30px;
  padding: 0 18px 12px;
  border: 1px solid #e3eaf7;
  border-left: 6px solid #4b7cff;
  border-radius: 14px;
  background: linear-gradient(180deg, #f7faff 0, #fff 82px);
  box-shadow: 0 8px 22px rgba(41, 77, 137, 0.08);
}
.schedule-day:nth-child(2n) {
  border-left-color: #20b486;
  background: linear-gradient(180deg, #f2fbf8 0, #fff 82px);
}
.day-header {
  display: flex;
  align-items: center;
  gap: 13px;
  min-height: 70px;
  color: #273754;
}
.day-index {
  padding: 7px 13px;
  border-radius: 18px;
  color: #fff;
  background: #4b7cff;
  font-weight: 700;
}
.schedule-day:nth-child(2n) .day-index {
  background: #20b486;
}
.day-header b {
  font-size: 18px;
}
.day-header small {
  margin-left: auto;
  color: #8491a6;
}
.timeline {
  margin: 8px 0 0;
  padding-left: 8px;
}
.item-head b {
  margin-left: 10px;
}
.el-card p {
  color: #71807a;
}
.advice {
  background: #f0f8f5;
  padding: 9px;
  border-radius: 6px;
}
.booking-action {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #dfe7f3;
}
.danger {
  color: #f56c6c;
}
.review {
  margin-top: 20px;
}
.import-guide,
.empty-import {
  box-shadow: 0 6px 18px rgba(230, 162, 60, 0.34);
}
.empty-import {
  animation: import-pulse 1.8s ease-in-out infinite;
}
.import-form {
  margin-top: 22px;
}
@keyframes import-pulse {
  50% {
    transform: translateY(-2px);
    box-shadow: 0 9px 24px rgba(230, 162, 60, 0.52);
  }
}
</style>
