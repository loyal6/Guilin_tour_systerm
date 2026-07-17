<template>
  <div class="page-container" style="padding:30px 20px;max-width:860px" v-if="guide">
    <el-breadcrumb separator="/" style="margin-bottom:20px">
      <el-breadcrumb-item :to="{path:'/'}">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{path:'/guide'}">攻略</el-breadcrumb-item>
      <el-breadcrumb-item>{{ guide.title }}</el-breadcrumb-item>
    </el-breadcrumb>
    <img v-if="guide.cover" :src="guide.cover" style="width:100%;height:320px;object-fit:cover;border-radius:12px;margin-bottom:20px"/>
    <h1 style="font-size:24px;margin-bottom:12px">{{ guide.title }}</h1>
    <div style="color:#999;font-size:13px;margin-bottom:24px">
      <i class="el-icon-view"/> {{ guide.viewCount }} 次浏览 &nbsp;
      <i class="el-icon-time"/> {{ guide.createTime }}
    </div>
    <el-button
      :type="favorited ? 'warning' : 'primary'"
      :icon="favorited ? 'el-icon-star-on' : 'el-icon-star-off'"
      :loading="favoriteLoading"
      class="favorite-button"
      @click="toggleFavorite"
    >{{ favorited ? '已收藏' : '收藏攻略' }} · {{ Number(guide.favoriteCount || 0) }}</el-button>
    <div class="markdown-body" v-html="renderedContent"/>
  </div>
</template>

<script>
import { marked } from 'marked'
import { sanitizeHtml } from '@/utils/sanitize'
import { mapGetters } from 'vuex'
export default {
  data() { return { guide: null, favorited: false, favoriteLoading: false } },
  computed: {
    ...mapGetters(['isLogin']),
    renderedContent() {
      return this.guide?.content ? sanitizeHtml(marked(this.guide.content)) : ''
    }
  },
  async created() {
    const res = await this.$http.get('/guide/detail/' + this.$route.params.id)
    this.guide = res.data
    if (this.isLogin) await this.loadFavoriteStatus()
  },
  methods: {
    async loadFavoriteStatus() {
      const res = await this.$http.get('/favorite/status', {
        params: { targetId: this.guide.id, targetType: 'guide' }
      })
      this.favorited = !!res.data.favorited
      this.guide.favoriteCount = Number(res.data.count || 0)
    },
    async toggleFavorite() {
      if (!this.isLogin) {
        return this.$router.push({ path: '/login', query: { redirect: this.$route.fullPath } })
      }
      this.favoriteLoading = true
      try {
        if (this.favorited) {
          const res = await this.$http.delete('/favorite/target', {
            params: { targetId: this.guide.id, targetType: 'guide' }
          })
          this.favorited = false
          this.guide.favoriteCount = Number(res.data?.count || 0)
          this.$message.success('已取消收藏')
        } else {
          await this.$http.post('/favorite/add', {
            targetId: this.guide.id,
            targetType: 'guide'
          })
          await this.loadFavoriteStatus()
          this.$message.success('收藏成功')
        }
      } finally {
        this.favoriteLoading = false
      }
    }
  }
}
</script>

<style>
.markdown-body h1,.markdown-body h2,.markdown-body h3{color:#2c3e50;margin:16px 0 8px}
.markdown-body p{line-height:1.8;color:#555;margin-bottom:12px}
.markdown-body ul,.markdown-body ol{padding-left:24px;margin-bottom:12px}
.markdown-body li{line-height:1.8;color:#555}
.markdown-body strong{color:#2c3e50}
.markdown-body code{background:#f5f5f5;padding:2px 6px;border-radius:4px;font-family:monospace}
.favorite-button{margin:0 0 24px}
</style>
