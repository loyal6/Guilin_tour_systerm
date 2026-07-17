<template>
  <el-container style="height:100vh">
    <el-aside :width="collapsed?'64px':'210px'" style="background:linear-gradient(180deg,#1a6b3c,#0f4d2d);transition:width .3s;overflow:hidden">
      <div style="height:60px;display:flex;align-items:center;justify-content:center;border-bottom:1px solid rgba(255,255,255,.1)">
        <i class="el-icon-location" style="font-size:22px;color:#67C23A"/>
        <span v-if="!collapsed" style="margin-left:8px;font-weight:700;font-size:14px;color:#fff;white-space:nowrap">桂林旅游管理</span>
      </div>
      <el-menu router :default-active="$route.path" background-color="transparent"
               text-color="rgba(255,255,255,.8)" active-text-color="#fff"
               :collapse="collapsed" :collapse-transition="false" style="border:none">
        <el-menu-item v-if="isMerchant" index="/merchant"><i class="el-icon-s-shop"/><span slot="title">商家工作台</span></el-menu-item>
        <template v-else><el-menu-item index="/"><i class="el-icon-s-home"/><span slot="title">首页</span></el-menu-item>
        <el-menu-item index="/analytics"><i class="el-icon-data-analysis"/><span slot="title">业务可视化</span></el-menu-item>
        <el-menu-item index="/users"><i class="el-icon-user"/><span slot="title">用户管理</span></el-menu-item>
        <el-menu-item index="/profile"><i class="el-icon-s-custom"/><span slot="title">个人信息</span></el-menu-item>
        <el-menu-item index="/scenic"><i class="el-icon-location-outline"/><span slot="title">景点管理</span></el-menu-item>
        <el-menu-item index="/category"><i class="el-icon-s-grid"/><span slot="title">分类管理</span></el-menu-item>
        <el-menu-item index="/comments"><i class="el-icon-chat-dot-round"/><span slot="title">评论管理</span></el-menu-item>
        <el-menu-item index="/guides"><i class="el-icon-document"/><span slot="title">攻略管理</span></el-menu-item>
        <el-menu-item index="/favorites"><i class="el-icon-star-off"/><span slot="title">收藏管理</span></el-menu-item>
        <el-menu-item index="/tickets"><i class="el-icon-tickets"/><span slot="title">门票管理</span></el-menu-item>
        <el-menu-item index="/orders"><i class="el-icon-s-order"/><span slot="title">订单管理</span></el-menu-item>
        <el-menu-item index="/hotels"><i class="el-icon-office-building"/><span slot="title">住宿管理</span></el-menu-item>
        <el-menu-item index="/banners"><i class="el-icon-picture"/><span slot="title">轮播图管理</span></el-menu-item>
        <el-menu-item index="/security"><i class="el-icon-lock"/><span slot="title">安全中心</span></el-menu-item></template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="background:#fff;display:flex;align-items:center;justify-content:space-between;box-shadow:0 2px 8px rgba(0,0,0,.06);padding:0 20px">
        <i :class="collapsed?'el-icon-s-unfold':'el-icon-s-fold'" style="cursor:pointer;font-size:20px;color:#666" @click="collapsed=!collapsed"/>
        <el-dropdown @command="handleCmd">
          <div style="display:flex;align-items:center;gap:8px;cursor:pointer">
            <el-avatar :size="30" :src="admin&&admin.avatar"/>
            <span style="font-size:14px">{{ admin&&(admin.nickname||admin.username) }}</span>
            <i class="el-icon-arrow-down"/>
          </div>
          <el-dropdown-menu slot="dropdown">
            <el-dropdown-item command="profile">个人信息</el-dropdown-item>
            <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </el-dropdown>
      </el-header>
      <el-main style="background:#f0f2f5;overflow-y:auto"><router-view/></el-main>
    </el-container>
  </el-container>
</template>
<script>
import { mapGetters } from 'vuex'
export default {
  data() { return { collapsed: false } },
  computed: {
    ...mapGetters(['admin']),
    isMerchant() { return this.admin && this.admin.role === 'merchant' }
  },
  methods: {
    handleCmd(cmd) {
      if (cmd === 'logout') { this.$store.commit('LOGOUT'); this.$router.push('/login') }
      else if (cmd === 'profile') this.$router.push('/profile')
    }
  }
}
</script>
