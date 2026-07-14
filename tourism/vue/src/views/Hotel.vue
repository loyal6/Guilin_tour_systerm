<template>
  <div class="page-container" style="padding: 30px 20px">
    <h2 style="margin-bottom: 4px">🏨 精选住宿推荐</h2>
    <p style="color: #999; margin-bottom: 24px">
      为您推荐桂林最佳住宿选择，让旅程更加完美
    </p>
    <el-card shadow="never" style="margin-bottom: 24px; border-radius: 10px">
      <div style="display: flex; gap: 12px; flex-wrap: wrap">
        <el-input
          v-model="keyword"
          placeholder="搜索住宿名称或地址..."
          style="flex: 1; min-width: 200px"
          clearable
        />
        <el-input
          v-model="city"
          placeholder="城市/地区"
          style="width: 140px"
          clearable
        />
        <el-button type="primary" @click="fetchList">搜索</el-button>
        <el-button
          @click="
            keyword = '';
            city = '';
            fetchList();
          "
          >重置</el-button
        >
      </div>
    </el-card>
    <div
      style="
        display: grid;
        grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
        gap: 20px;
      "
    >
      <div class="hotel-card" v-for="h in filtered" :key="h.id">
        <div style="position: relative">
          <img
            :src="
              h.cover || 'https://picsum.photos/seed/hotel' + h.id + '/400/220'
            "
            class="card-img"
          />
          <div class="price-badge">¥{{ h.priceMin }}-{{ h.priceMax }}</div>
        </div>
        <div class="card-body">
          <div
            style="
              display: flex;
              justify-content: space-between;
              align-items: center;
            "
          >
            <div class="card-title">{{ h.name }}</div>
            <el-rate
              :value="h.rating"
              disabled
              :max="5"
              size="small"
              style="line-height: 1"
            />
          </div>
          <div style="color: #999; font-size: 12px; margin: 4px 0">
            <i class="el-icon-location" /> {{ h.city }} · {{ h.address }}
          </div>
          <div class="card-desc">{{ h.description }}</div>
          <div
            style="margin-top: 10px; display: flex; flex-wrap: wrap; gap: 4px"
          >
            <el-tag
              v-for="f in (h.facilities || '').split(',')"
              :key="f"
              size="mini"
              type="info"
              >{{ f }}</el-tag
            >
          </div>
          <el-button
            type="primary"
            size="small"
            style="width: 100%; margin-top: 10px"
            @click="openHotel(h.id)"
            >查看详情</el-button
          >
        </div>
      </div>
    </div>
    <div style="text-align: center; margin-top: 24px">
      <el-pagination
        :total="total"
        :page-size="12"
        :current-page="page"
        layout="total,prev,pager,next"
        @current-change="
          (p) => {
            page = p;
          }
        "
      />
    </div>
  </div>
</template>

<script>
export default {
  data() {
    return { list: [], page: 1, keyword: "", city: "" };
  },
  computed: {
    allFiltered() {
      const k = this.keyword.trim(),
        c = this.city.trim();
      return this.list.filter(
        (x) =>
          (!k || ((x.name || "") + (x.address || "")).includes(k)) &&
          (!c || (x.city || "").includes(c))
      );
    },
    filtered() {
      const start = (this.page - 1) * 12;
      return this.allFiltered.slice(start, start + 12);
    },
    total() {
      return this.allFiltered.length;
    },
  },
  watch: {
    keyword() {
      this.page = 1;
    },
    city() {
      this.page = 1;
    },
  },
  created() {
    this.keyword = this.$route.query.keyword || "";
    this.fetchList();
  },
  methods: {
    openHotel(id) {
      this.$router.push({
        path: "/hotel/" + id,
        query: {
          returnTo: this.$route.query.returnTo || undefined,
          checkIn: this.$route.query.checkIn || undefined,
          fromPlan: this.$route.query.fromPlan || undefined,
          planId: this.$route.query.planId || undefined,
        },
      });
    },
    async fetchList() {
      const res = await this.$http.get("/hotel/list", {
        params: { page: 1, size: 100 },
      });
      this.list = res.data?.records || [];
      this.page = 1;
    },
  },
};
</script>

<style lang="less" scoped>
.hotel-card {
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.07);
  transition: all 0.2s;
  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12);
  }
}
.price-badge {
  position: absolute;
  top: 10px;
  left: 10px;
  background: #e6a23c;
  color: #fff;
  padding: 3px 10px;
  border-radius: 12px;
  font-size: 13px;
  font-weight: 600;
}
</style>
