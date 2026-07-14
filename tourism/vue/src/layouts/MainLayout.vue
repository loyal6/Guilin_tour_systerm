<template>
  <div class="layout">
    <header class="header">
      <div class="page-container header-inner">
        <div class="logo" @click="$router.push('/')">
          <el-icon class="el-icon-location-outline" style="color:#409EFF;font-size:20px;margin-right:6px"/>
          <span>桂林旅游资源规划系统</span>
        </div>
        <nav class="nav-links">
          <router-link to="/">首页</router-link>
          <router-link to="/scenic">景点</router-link>
          <router-link to="/guide">攻略</router-link>
          <router-link to="/hotel">周边住宿</router-link>
          <router-link to="/ticket">门票预订</router-link>
          <router-link to="/route">
            <el-badge value="NEW" class="nav-badge">路线规划</el-badge>
          </router-link>
        </nav>
        <div class="user-area">
          <template v-if="isLogin">
            <el-dropdown @command="handleCmd">
              <span class="user-btn">
                <el-avatar :size="30" :src="user.avatar"/>
                <span style="margin-left:6px">{{ user.nickname || user.username }}</span>
                <i class="el-icon-arrow-down" style="margin-left:4px"/>
              </span>
              <el-dropdown-menu slot="dropdown">
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="guides">我的攻略</el-dropdown-item>
                <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button size="small" @click="$router.push('/login')">登录/注册</el-button>
          </template>
        </div>
      </div>
    </header>
    <main class="main-content">
      <router-view />
    </main>
    <footer class="footer">© 2026 桂林旅游资源规划系统 | 版权所有</footer>
  </div>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  computed: { ...mapGetters(['isLogin', 'userInfo']),
    user() { return this.userInfo || {} }
  },
  methods: {
    handleCmd(cmd) {
      if (cmd === 'logout') { this.$store.commit('LOGOUT'); this.$router.push('/login') }
      else if (cmd === 'profile') this.$router.push('/profile')
      else if (cmd === 'guides') this.$router.push('/profile/guides')
      else if (cmd === 'favorites') this.$router.push('/profile/favorites')
      else if (cmd === 'orders') this.$router.push('/profile/orders')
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
.user-area { display: flex; align-items: center; }
.user-btn  { display: flex; align-items: center; cursor: pointer; }
.main-content { flex: 1; }
.footer { text-align: center; padding: 20px; color: #999; font-size: 13px; background: #fff; border-top: 1px solid #f0f0f0; }
</style>
