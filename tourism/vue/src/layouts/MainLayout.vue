<template>
  <div class="layout">
    <header class="header">
      <div class="page-container header-inner">
        <div class="logo" @click="$router.push('/')">
          <el-icon class="el-icon-location-outline" style="color:#409EFF;font-size:20px;margin-right:6px"/>
          <span>{{ text.logo }}</span>
        </div>
        <nav class="nav-links">
          <router-link to="/">{{ text.home }}</router-link>
          <router-link to="/scenic">{{ text.scenic }}</router-link>
          <router-link to="/guide">{{ text.guide }}</router-link>
          <router-link to="/hotel">{{ text.hotel }}</router-link>
          <router-link to="/ticket">{{ text.ticket }}</router-link>
          <router-link to="/route" :class="{ 'router-link-exact-active': ['TripPrototype', 'TripCollaboration'].includes($route.name) }">
            <el-badge value="NEW" class="nav-badge">{{ text.route }}</el-badge>
          </router-link>
          <router-link to="/faq">{{ text.faq }}</router-link>
        </nav>
        <el-button class="language-switch" type="warning" size="mini" round @click="toggleLocale">
          <i class="el-icon-s-flag" /> {{ locale === 'zh' ? 'EN' : '中文' }}
        </el-button>
        <div class="user-area">
          <template v-if="isLogin">
            <el-dropdown @command="handleCmd">
              <span class="user-btn">
                <el-avatar :size="30" :src="user.avatar"/>
                <span style="margin-left:6px">{{ user.nickname || user.username }}</span>
                <i class="el-icon-arrow-down" style="margin-left:4px"/>
              </span>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item command="profile">{{ text.profile }}</el-dropdown-item>
                <el-dropdown-item command="guides">{{ text.myGuides }}</el-dropdown-item>
                <el-dropdown-item command="favorites">{{ text.myFavorites }}</el-dropdown-item>
                <el-dropdown-item command="reviews">{{ text.myReviews }}</el-dropdown-item>
                <el-dropdown-item command="orders">{{ text.myOrders }}</el-dropdown-item>
                <el-dropdown-item divided command="logout">{{ text.logout }}</el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button size="small" @click="$router.push('/login')">{{ text.login }}</el-button>
          </template>
        </div>
      </div>
    </header>
    <main class="main-content">
      <router-view />
    </main>
    <footer v-if="$route.name !== 'TripCollaboration'" class="footer">{{ text.footer }}</footer>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  computed: { ...mapGetters(['isLogin', 'userInfo', 'locale']),
    user() { return this.userInfo || {} },
    text() {
      const messages = {
        zh: { logo:'桂林旅游资源规划系统',home:'首页',scenic:'景点',guide:'攻略',hotel:'周边住宿',ticket:'门票预订',route:'路线规划',faq:'常见问题',profile:'个人中心',myGuides:'我的攻略',myFavorites:'我的收藏',myReviews:'我的评价',myOrders:'我的订单',logout:'退出登录',login:'登录/注册',footer:'© 2026 桂林旅游资源规划系统 | 版权所有' },
        en: { logo:'Guilin Travel Planner',home:'Home',scenic:'Places',guide:'Guides',hotel:'Hotels',ticket:'Tickets',route:'Route Plan',faq:'FAQ',profile:'Profile',myGuides:'My Guides',myFavorites:'Favorites',myReviews:'Reviews',myOrders:'Orders',logout:'Sign Out',login:'Sign In',footer:'© 2026 Guilin Travel Planner | All rights reserved' }
      }
      return messages[this.locale]
    }
  },
  methods: {
    handleCmd(cmd) {
      if (cmd === 'logout') { this.$store.commit('LOGOUT'); this.$router.push('/login') }
      else if (cmd === 'profile') this.$router.push('/profile')
      else if (cmd === 'guides') this.$router.push('/profile/guides')
      else if (cmd === 'favorites') this.$router.push('/profile/favorites')
      else if (cmd === 'reviews') this.$router.push('/profile/reviews')
      else if (cmd === 'orders') this.$router.push('/profile/orders')
    },
    toggleLocale() {
      this.$store.commit('SET_LOCALE', this.locale === 'zh' ? 'en' : 'zh')
    }
  }
}
</script>

<style lang="less" scoped>
.layout { display: flex; flex-direction: column; min-height: 100vh; }
.header {
  position: sticky; top: 0; z-index: 100;
  background: rgba(255,255,255,.95); backdrop-filter: blur(8px);
  box-shadow: 0 2px 8px rgba(0,0,0,.08);
}
.header-inner {
  display: flex; align-items: center; height: 60px; gap: 32px;
}
.logo {
  display: flex; align-items: center; font-size: 17px; font-weight: 700;
  color: #2c3e50; cursor: pointer; white-space: nowrap;
}
.nav-links {
  display: flex; gap: 24px; flex: 1;
  a { font-size: 15px; color: #555; padding: 4px 0; border-bottom: 2px solid transparent;
      transition: all .2s;
    &.router-link-exact-active { color: #409EFF; border-color: #409EFF; font-weight: 600; }
    &:hover { color: #409EFF; }
  }
}
.nav-badge { line-height: normal; }
.language-switch { font-weight: 700; box-shadow: 0 4px 12px rgba(230,162,60,.28); }
.user-area { display: flex; align-items: center; }
.user-btn  { display: flex; align-items: center; cursor: pointer; }
.main-content { flex: 1; }
.footer { text-align: center; padding: 20px; color: #999; font-size: 13px; background: #fff; border-top: 1px solid #f0f0f0; }
</style>
