<template>
  <div class="faq-page">
    <section class="faq-hero">
      <p>{{ locale === 'zh' ? 'TRAVEL SUPPORT' : '旅行帮助' }}</p>
      <h1>{{ locale === 'zh' ? '常见问题' : 'Frequently Asked Questions' }}</h1>
      <span>{{ locale === 'zh' ? '规划、预订、地图与账号使用说明' : 'Planning, booking, maps and account help' }}</span>
    </section>
    <div class="faq-list">
      <el-collapse accordion>
        <el-collapse-item v-for="(item, index) in questions" :key="index" :name="index">
          <template slot="title"><b>{{ index + 1 }}. {{ item.q }}</b></template>
          <p>{{ item.a }}</p>
        </el-collapse-item>
      </el-collapse>
    </div>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  computed: {
    ...mapGetters(['locale']),
    questions() {
      const zh = [
        ['如何开始规划桂林行程？','进入“路线规划”，选择地点或使用 AI 建议，调整天数与顺序后保存到“我的行程”。'],
        ['为什么保存行程后还要生成日程？','行程保存地点与顺序；日程会结合出发日期生成每天的具体时间、交通、门票和住宿安排。'],
        ['日程会因为切换页面而丢失吗？','不会。日程保存在数据库中，返回“我的日程”时会加载当前账号的全部日程，也可按行程筛选。'],
        ['门票和酒店是否真实扣款？','当前为课程项目的模拟预订与支付流程，不会连接真实支付渠道，请勿填写真实银行卡信息。'],
        ['地图无法显示怎么办？','请检查网络和天地图配置；系统会在地图服务不可用时显示简洁地图，地点列表仍可使用。'],
        ['如何收藏景点或攻略？','登录后在详情页点击收藏按钮，可在“个人中心—我的收藏”查看或取消收藏。'],
        ['评价为什么没有立即公开？','新评价需要管理员审核。被驳回时会在“我的评价”显示为“待修改”，修改后可重新提交。'],
        ['忘记密码如何处理？','在用户登录页点击“忘记密码”，依次完成图形验证码和邮箱验证码后设置新密码。'],
        ['AI 行程规划为什么偶尔不可用？','AI 依赖外部服务、网络和调用额度；不可用时仍可手动选择地点完成路线规划。'],
        ['如何切换中文和英文？','点击页面顶部醒目的“EN/中文”按钮，即可切换主导航和帮助内容语言。']
      ]
      const en = [
        ['How do I start planning a Guilin trip?','Open Route Plan, select places or use AI suggestions, adjust days and order, then save the plan.'],
        ['Why generate a schedule after saving a route?','A route stores places and order; a schedule adds dates, times, transport, tickets and hotels.'],
        ['Will schedules disappear when I change pages?','No. Schedules are stored in the database and all schedules for your account are loaded when no plan filter is selected.'],
        ['Are ticket and hotel payments real?','No. This course project uses simulated booking and payment and is not connected to a real payment gateway.'],
        ['What if the map does not load?','Check the network and Tianditu configuration. A simplified map is used as fallback and the place list remains available.'],
        ['How do I favorite a place or guide?','Sign in and use the favorite button on a detail page. Manage saved items under Profile — Favorites.'],
        ['Why is my review not public immediately?','Reviews require admin approval. Rejected reviews appear as Needs changes under My Reviews and can be resubmitted.'],
        ['What if I forget my password?','Choose Forgot password on the user login page, then pass the image and email verification steps.'],
        ['Why can AI route planning be unavailable?','AI depends on an external service, network access and quota. Manual route planning remains available.'],
        ['How do I switch languages?','Use the prominent EN/中文 button in the top navigation to switch navigation and help content.']
      ]
      return (this.locale === 'zh' ? zh : en).map(([q, a]) => ({ q, a }))
    }
  }
}
</script>

<style scoped>
.faq-page{max-width:980px;margin:0 auto;padding:42px 20px 70px}.faq-hero{text-align:center;padding:42px;border-radius:18px;color:#fff;background:linear-gradient(125deg,#174f43,#318b73)}.faq-hero p{letter-spacing:4px;color:#e4c886}.faq-hero h1{font-size:36px;margin:8px 0 12px}.faq-list{margin-top:28px;padding:12px 28px;background:#fff;border-radius:14px;box-shadow:0 8px 30px rgba(25,72,61,.08)}.faq-list p{color:#606b68;line-height:1.8;padding:0 18px 16px}
</style>
