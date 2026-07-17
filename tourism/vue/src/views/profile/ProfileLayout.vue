<template>
  <div class="page-container" style="padding:30px 20px;display:flex;gap:24px">
    <div style="width:200px;flex-shrink:0">
      <el-card shadow="never" style="border-radius:12px">
        <div style="text-align:center;padding:16px 0">
          <el-avatar :size="64" :src="user.avatar"/>
          <div style="font-weight:600;margin-top:10px">{{ user.nickname||user.username }}</div>
        </div>
        <el-menu router :default-active="$route.path" style="border:none">
          <el-menu-item index="/profile">个人信息</el-menu-item>
          <el-menu-item index="/profile/guides">我的攻略</el-menu-item>
          <el-menu-item index="/profile/favorites">我的收藏</el-menu-item>
          <el-menu-item index="/profile/orders">我的订单</el-menu-item>
          <el-menu-item index="/profile/trips">我的行程</el-menu-item>
          <el-menu-item index="/profile/schedules">我的日程</el-menu-item>
          <el-menu-item index="/profile/reviews">我的评价</el-menu-item>
        </el-menu>
      </el-card>
    </div>
    <div style="flex:1"><router-view/></div>
  </div>
</template>
<script>
import { mapGetters } from 'vuex'
export default { computed: { ...mapGetters(['userInfo']), user(){ return this.userInfo||{} } } }
</script>
