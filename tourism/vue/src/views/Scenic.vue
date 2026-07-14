<template>
  <div class="page-container" style="padding-top:30px">
    <h2 style="margin-bottom:6px">🏞 探索彩色景点</h2>
    <p style="color:#999;margin-bottom:24px">发现桂林各地的美丽风景和文化遗产</p>

    <!-- 搜索 -->
    <el-card class="search-box" shadow="never">
      <div style="display:flex;gap:12px;flex-wrap:wrap">
        <el-input v-model="query.keyword" placeholder="搜索景点名称、地区或描述..." style="flex:1;min-width:200px" clearable/>
        <el-input v-model="query.city" placeholder="地区筛选" style="width:160px" clearable/>
        <el-button type="primary" icon="el-icon-search" @click="fetchList">搜索</el-button>
        <el-button icon="el-icon-refresh" @click="resetQuery">重置</el-button>
      </div>
      <div style="margin-top:12px;display:flex;gap:10px;align-items:center;flex-wrap:wrap">
        <span style="color:#666;font-size:13px">景点分类：</span>
        <el-tag :type="query.categoryId===null?'':'info'" @click="query.categoryId=null;fetchList()" style="cursor:pointer">全部</el-tag>
        <el-tag v-for="c in categories" :key="c.id"
                :type="query.categoryId===c.id?'':'info'"
                @click="query.categoryId=c.id;fetchList()" style="cursor:pointer">{{ c.name }}</el-tag>
      </div>
    </el-card>

    <!-- 列表 -->
    <div class="card-grid" style="margin-top:24px">
      <div class="scenic-card" v-for="s in list" :key="s.id" @click="$router.push('/scenic/'+s.id)">
        <div style="position:relative">
          <img :src="s.cover||'https://picsum.photos/seed/'+s.id+'/400/220'" class="card-img"/>
          <div class="price-tag">{{ s.price > 0 ? '¥'+s.price : '免费' }}</div>
          <el-tag size="mini" style="position:absolute;top:8px;left:8px">{{ getCategoryName(s.categoryId) }}</el-tag>
        </div>
        <div class="card-body">
          <div class="card-title">{{ s.name }}</div>
          <div style="color:#999;font-size:12px;margin:4px 0"><i class="el-icon-location"/> {{ s.city }} · {{ s.address }}</div>
          <div class="card-desc">{{ s.description }}</div>
          <div style="margin-top:10px;display:flex;justify-content:space-between;align-items:center">
            <span style="color:#999;font-size:12px"><i class="el-icon-view"/> {{ s.viewCount }} 次浏览</span>
            <el-button size="mini" type="primary">查看详情</el-button>
          </div>
        </div>
      </div>
    </div>

    <!-- 分页 -->
    <div style="text-align:center;margin-top:30px">
      <el-pagination :total="total" :page-size="query.size" :current-page="query.page"
        layout="total, prev, pager, next" @current-change="p=>{query.page=p;fetchList()}"/>
    </div>
  </div>
</template>

<script>
export default {
  data() {
    return {
      list: [], total: 0, categories: [],
      query: { page: 1, size: 9, keyword: '', city: '', categoryId: null }
    }
  },
  async created() {
    const q = this.$route.query
    if (q.keyword)    this.query.keyword = q.keyword
    if (q.categoryId) this.query.categoryId = Number(q.categoryId)
    const c = await this.$http.get('/category/list')
    this.categories = c.data?.records || c.data || []
    this.fetchList()
  },
  methods: {
    async fetchList() {
      const params = { ...this.query }
      if (!params.categoryId) delete params.categoryId
      if (!params.keyword)    delete params.keyword
      if (!params.city)       delete params.city
      const res = await this.$http.get('/scenic/list', { params })
      this.list  = res.data?.records || []
      this.total = Number(res.data?.total || 0)
    },
    resetQuery() { this.query = { page:1, size:9, keyword:'', city:'', categoryId:null }; this.fetchList() },
    getCategoryName(id) { return this.categories.find(c=>c.id===id)?.name || '' }
  }
}
</script>

<style lang="less" scoped>
.search-box { border-radius: 10px; margin-bottom: 4px; }
.price-tag { position:absolute;bottom:8px;left:8px;background:rgba(0,0,0,.55);
  color:#fff;padding:2px 8px;border-radius:4px;font-size:13px;font-weight:700; }
</style>
