<template>
  <div class="page-container" style="padding:30px 20px" v-if="spot">
    <el-breadcrumb separator="/">
      <el-breadcrumb-item :to="{path:'/'}">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{path:'/scenic'}">景点</el-breadcrumb-item>
      <el-breadcrumb-item>{{ spot.name }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div style="margin-top:24px;display:grid;grid-template-columns:1fr 380px;gap:30px">
      <div>
        <img :src="spot.cover||'https://picsum.photos/seed/'+spot.id+'/800/400'"
             style="width:100%;height:360px;object-fit:cover;border-radius:12px"/>
        <h1 style="margin:20px 0 8px;font-size:26px">{{ spot.name }}</h1>
        <div style="color:#999;margin-bottom:16px">
          <i class="el-icon-location"/> {{ spot.province }} {{ spot.city }} · {{ spot.address }}
        </div>
        <div style="line-height:1.8;color:#555">{{ spot.description }}</div>

        <!-- 评论 -->
        <div style="margin-top:30px">
          <div class="section-title" style="margin-bottom:16px">用户评价</div>
          <div v-for="c in comments" :key="c.id" style="padding:12px 0;border-bottom:1px solid #f0f0f0">
            <div style="display:flex;gap:10px;align-items:center">
              <el-avatar :size="32" :src="'https://api.dicebear.com/7.x/avataaars/svg?seed='+c.userId"/>
              <div>
                <div style="font-weight:500">用户{{ c.userId }}</div>
                <el-rate :value="c.rating" disabled size="small" style="line-height:1"/>
              </div>
            </div>
            <div style="margin-top:8px;color:#555;padding-left:42px">{{ c.content }}</div>
          </div>
        </div>
      </div>

      <div>
        <!-- 价格购票 -->
        <el-card shadow="always" style="border-radius:12px;margin-bottom:16px">
          <div style="text-align:center">
            <div style="font-size:32px;color:#f56c6c;font-weight:700">
              {{ spot.price > 0 ? '¥'+spot.price : '免费' }}
            </div>
            <div style="color:#999;font-size:13px;margin:4px 0">门票价格(参考)</div>
            <el-button type="primary" style="width:100%;margin-top:12px" @click="$router.push('/ticket')">立即预订</el-button>
            <el-button style="width:100%;margin-top:8px" @click="toggleFav">
              <i :class="isFav?'el-icon-star-on':'el-icon-star-off'"/>
              {{ isFav ? '已收藏' : '收藏景点' }}
            </el-button>
          </div>
        </el-card>
        <!-- 基本信息 -->
        <el-card shadow="never" style="border-radius:12px;margin-bottom:16px">
          <div slot="header">基本信息</div>
          <div class="info-item"><span>开放时间</span><span>{{ spot.openTime }}</span></div>
          <div class="info-item"><span>景区等级</span><span>{{ spot.level }}</span></div>
          <div class="info-item"><span>浏览量</span><span>{{ spot.viewCount }}</span></div>
        </el-card>
        <!-- 天气 -->
        <el-card shadow="never" style="border-radius:12px">
          <div slot="header">当地天气</div>
          <div v-if="weather" class="weather-info">
            <div style="display:flex;align-items:center;gap:12px">
              <img v-if="weather.icon" :src="weather.icon" style="width:48px"/>
              <div>
                <div style="font-size:28px;font-weight:700">{{ Math.round(weather.temp) }}°C</div>
                <div style="color:#666">{{ weather.description }}</div>
              </div>
            </div>
            <div style="margin-top:12px;display:grid;grid-template-columns:1fr 1fr;gap:8px;font-size:13px">
              <div>体感: {{ Math.round(weather.feelsLike) }}°C</div>
              <div>湿度: {{ weather.humidity }}%</div>
              <div>风速: {{ weather.windSpeed }}m/s</div>
              <div>最高/低: {{ Math.round(weather.tempMax) }}/{{ Math.round(weather.tempMin) }}°C</div>
            </div>
          </div>
          <div v-else style="color:#999;text-align:center;padding:16px">天气加载中...</div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  data() { return { spot: null, comments: [], isFav: false, weather: null } },
  async created() {
    const id = this.$route.params.id
    const [s, c] = await Promise.all([
      this.$http.get('/scenic/detail/' + id),
      this.$http.get('/comment/list', { params: { page:1, size:5, targetId:id, targetType:'spot' } })
    ])
    this.spot = s.data
    this.comments = c.data?.records || []
    if (this.spot?.city) {
      this.$http.get('/weather/current', { params: { city: this.spot.city + ',CN' } })
        .then(r => { this.weather = r.data }).catch(() => {})
    }
  },
  methods: {
    async toggleFav() {
      if (!this.$store.getters.isLogin) { this.$router.push('/login'); return }
      await this.$http.post('/favorite/add', { targetId: this.spot.id, targetType: 'spot' })
      this.isFav = !this.isFav
    }
  }
}
</script>

<style lang="less" scoped>
.info-item { display:flex; justify-content:space-between; padding:8px 0;
  border-bottom:1px solid #f5f5f5; font-size:14px;
  span:first-child { color:#999 } span:last-child { font-weight:500 } }
</style>
