<template>
  <div class="page-container" style="padding:30px 20px">
    <h2 style="margin-bottom:4px">📖 旅游攻略</h2>
    <p style="color:#999;margin-bottom:24px">探索旅行者分享的精彩旅游体验和实用建议</p>
    <el-card shadow="never" style="margin-bottom:24px;border-radius:10px">
      <div style="display:flex;gap:12px">
        <el-input v-model="keyword" placeholder="搜索攻略标题或内容..." style="flex:1" clearable/>
        <el-button type="primary" @click="fetchList">搜索</el-button>
        <el-button @click="keyword='';fetchList()">重置</el-button>
        <el-button type="success" @click="showAdd=true" v-if="isLogin">✏️ 发布攻略</el-button>
      </div>
    </el-card>
    <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(260px,1fr));gap:20px">
      <div class="guide-card" v-for="g in list" :key="g.id" @click="$router.push('/guide/'+g.id)">
        <img :src="g.cover||'https://picsum.photos/seed/g'+g.id+'/400/240'" class="guide-img"/>
        <div class="guide-body">
          <div class="guide-title">{{ g.title }}</div>
          <div class="guide-meta">
            <span style="color:#999;font-size:12px"><i class="el-icon-view"/> {{ g.viewCount }}</span>
            <span style="color:#e6a23c;font-size:12px"><i class="el-icon-star-on"/> {{ Number(g.favoriteCount || 0) }}</span>
          </div>
        </div>
      </div>
    </div>
    <div style="text-align:center;margin-top:24px">
      <el-pagination :total="total" :page-size="10" :current-page="page"
        layout="total,prev,pager,next" @current-change="p=>{page=p;fetchList()}"/>
    </div>

    <!-- 发布攻略对话框 -->
    <el-dialog title="发布攻略" :visible.sync="showAdd" width="600px">
      <el-form :model="addForm" label-width="70px">
        <el-form-item label="标题"><el-input v-model="addForm.title" placeholder="请输入攻略标题"/></el-form-item>
        <el-form-item label="封面URL"><el-input v-model="addForm.cover" placeholder="封面图片URL"/></el-form-item>
        <el-form-item label="内容">
          <el-input v-model="addForm.content" type="textarea" :rows="8" placeholder="支持Markdown格式"/>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="showAdd=false">取消</el-button>
        <el-button type="primary" @click="submitGuide">发布</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  computed: { ...mapGetters(['isLogin']) },
  data() { return { list:[], total:0, page:1, keyword:'', showAdd:false, addForm:{title:'',cover:'',content:''} }},
  created() { this.fetchList() },
  methods: {
    async fetchList() {
      const res = await this.$http.get('/guide/list', { params:{page:this.page,size:10,keyword:this.keyword||undefined} })
      this.list = res.data?.records||[]; this.total = Number(res.data?.total||0)
    },
    async submitGuide() {
      await this.$http.post('/guide/add', this.addForm)
      this.$message.success('发布成功'); this.showAdd=false; this.fetchList()
    }
  }
}
</script>

<style lang="less" scoped>
.guide-card { background:#fff;border-radius:12px;overflow:hidden;cursor:pointer;
  box-shadow:0 2px 8px rgba(0,0,0,.07);transition:all .2s;
  &:hover{transform:translateY(-4px);box-shadow:0 8px 24px rgba(0,0,0,.12)}
  .guide-img{width:100%;height:190px;object-fit:cover}
  .guide-body{padding:14px}
  .guide-title{font-size:15px;font-weight:600;margin-bottom:8px;line-height:1.4}
  .guide-meta{display:flex;justify-content:space-between} }
</style>
