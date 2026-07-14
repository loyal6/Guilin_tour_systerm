<template>
  <div>
    <el-card shadow="never" style="border-radius:12px;margin-bottom:20px">
      <div style="display:flex;align-items:center;gap:16px">
        <el-avatar :size="60" :src="admin&&admin.avatar"/>
        <div>
          <div style="font-size:22px;font-weight:700;color:#2c3e50">
            ☀️ 欢迎回来，{{ admin&&(admin.nickname||admin.username) }}
          </div>
          <div style="color:#999;font-size:13px;margin-top:4px">{{ now }} &nbsp; 开启美好的旅游管理之旅</div>
          <el-tag size="small" type="success" style="margin-top:8px">系统管理员</el-tag>
        </div>
      </div>
    </el-card>

    <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:16px;margin-bottom:20px">
      <el-card v-for="s in stats" :key="s.label" shadow="hover" style="border-radius:12px;cursor:pointer" @click.native="$router.push(s.path)">
        <div style="display:flex;align-items:center;gap:14px">
          <div :style="{background:s.color+'20',color:s.color,borderRadius:'10px',width:'48px',height:'48px',display:'flex',alignItems:'center',justifyContent:'center',fontSize:'22px'}">{{ s.icon }}</div>
          <div>
            <div style="font-size:22px;font-weight:700">{{ s.value }}</div>
            <div style="color:#999;font-size:13px">{{ s.label }}</div>
          </div>
        </div>
      </el-card>
    </div>

    <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:16px">
      <el-card v-for="m in menus" :key="m.title" shadow="hover"
        style="border-radius:12px;text-align:center;cursor:pointer;padding:8px 0;transition:all .2s"
        @click.native="$router.push(m.path)" class="menu-card">
        <div style="font-size:36px;margin-bottom:8px">{{ m.icon }}</div>
        <div style="font-weight:600;font-size:15px">{{ m.title }}</div>
        <div style="color:#999;font-size:12px;margin-top:4px">{{ m.desc }}</div>
      </el-card>
    </div>
  </div>
</template>
<script>
import { mapGetters } from 'vuex'
export default {
  computed: { ...mapGetters(['admin']) },
  data() {
    return {
      now: new Date().toLocaleString('zh-CN'),
      stats: [
        {icon:'🏞',label:'景点总数',value:'-',path:'/scenic',  color:'#409EFF'},
        {icon:'👥',label:'注册用户',value:'-',path:'/users',   color:'#67C23A'},
        {icon:'🎟',label:'门票订单',value:'-',path:'/orders',  color:'#E6A23C'},
        {icon:'🏨',label:'住宿数量',value:'-',path:'/hotels',  color:'#F56C6C'},
      ],
      menus: [
        {icon:'🗺',title:'景点管理',desc:'管理旅游景点信息',path:'/scenic'},
        {icon:'🏠',title:'住宿管理',desc:'管理酒店住宿信息',path:'/hotels'},
        {icon:'📖',title:'攻略管理',desc:'管理旅游攻略内容',path:'/guides'},
        {icon:'👥',title:'用户管理',desc:'管理系统用户信息',path:'/users'},
        {icon:'💬',title:'评论管理',desc:'管理用户评论信息',path:'/comments'},
        {icon:'🎟',title:'门票管理',desc:'管理景点门票信息',path:'/tickets'},
        {icon:'🖼',title:'轮播图管理',desc:'管理首页轮播图片',path:'/banners'},
        {icon:'⭐',title:'收藏管理',desc:'管理用户收藏信息',path:'/favorites'},
      ]
    }
  },
  async created() {
    const reqs = [
      this.$http.get('/scenic/list',{params:{page:1,size:1}}),
      this.$http.get('/user/list',{params:{page:1,size:1}}),
      this.$http.get('/order/list',{params:{page:1,size:1}}),
      this.$http.get('/hotel/list',{params:{page:1,size:1}}),
    ]
    const results = await Promise.allSettled(reqs)
    results.forEach((r,i) => { if(r.status==='fulfilled') this.stats[i].value = r.value.data?.total||0 })
  }
}
</script>
<style lang="less" scoped>
.menu-card:hover { transform: translateY(-4px); box-shadow: 0 8px 24px rgba(0,0,0,.1) !important; }
</style>
