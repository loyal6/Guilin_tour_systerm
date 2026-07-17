<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-title">个人信息</div>
        <div class="page-desc">维护当前登录账号的公开资料和登录密码。</div>
      </div>
    </div>

    <el-row :gutter="18">
      <el-col :xs="24" :md="8">
        <el-card shadow="never" class="profile-card" v-loading="loading">
          <el-avatar :size="88" :src="form.avatar"><i class="el-icon-user-solid" /></el-avatar>
          <h3>{{ form.nickname || form.username }}</h3>
          <p>@{{ form.username }}</p>
          <el-tag :type="form.role === 'admin' ? 'danger' : 'warning'">{{ roleName(form.role) }}</el-tag>
          <el-tag :type="form.status === 1 ? 'success' : 'info'" style="margin-left:8px">{{ form.status === 1 ? '正常' : '已禁用' }}</el-tag>
          <el-divider />
          <div class="meta"><span>账号 ID</span><b>{{ form.id || '-' }}</b></div>
          <div class="meta"><span>创建时间</span><b>{{ form.createTime || '-' }}</b></div>
        </el-card>
      </el-col>

      <el-col :xs="24" :md="16">
        <el-card shadow="never" class="form-card" v-loading="loading">
          <div slot="header" class="card-title"><span>基本资料</span><el-button type="text" @click="loadProfile">重新加载</el-button></div>
          <el-form ref="profileForm" :model="form" :rules="profileRules" label-width="90px">
            <el-form-item label="用户名"><el-input :value="form.username" disabled /></el-form-item>
            <el-form-item label="昵称" prop="nickname"><el-input v-model.trim="form.nickname" maxlength="50" show-word-limit /></el-form-item>
            <el-form-item label="邮箱" prop="email"><el-input v-model.trim="form.email" maxlength="100" /></el-form-item>
            <el-form-item label="手机号" prop="phone"><el-input v-model.trim="form.phone" maxlength="11" /></el-form-item>
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="form.gender"><el-radio :label="0">未设置</el-radio><el-radio :label="1">男</el-radio><el-radio :label="2">女</el-radio></el-radio-group>
            </el-form-item>
            <el-form-item label="头像地址" prop="avatar"><el-input v-model.trim="form.avatar" maxlength="500" placeholder="填写 HTTPS 图片地址" /></el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="saving" @click="saveProfile">保存资料</el-button>
              <el-button icon="el-icon-lock" @click="passwordDialog=true">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog title="修改登录密码" :visible.sync="passwordDialog" width="460px" @closed="resetPasswordForm">
      <el-alert title="修改成功后请使用新密码登录；请勿与其他网站共用密码。" type="warning" :closable="false" style="margin-bottom:18px" />
      <el-form ref="passwordForm" :model="passwordForm" :rules="passwordRules" label-width="100px">
        <el-form-item label="当前密码" prop="currentPassword"><el-input v-model="passwordForm.currentPassword" type="password" show-password maxlength="64" /></el-form-item>
        <el-form-item label="新密码" prop="newPassword"><el-input v-model="passwordForm.newPassword" type="password" show-password maxlength="64" /></el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword"><el-input v-model="passwordForm.confirmPassword" type="password" show-password maxlength="64" /></el-form-item>
      </el-form>
      <span slot="footer"><el-button @click="passwordDialog=false">取消</el-button><el-button type="primary" :loading="changingPassword" @click="changePassword">确认修改</el-button></span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  data() {
    const optionalPhone = (rule, value, callback) => {
      if (!value || /^1\d{10}$/.test(value)) callback()
      else callback(new Error('请输入正确的11位手机号'))
    }
    const confirmPassword = (rule, value, callback) => {
      if (!value) callback(new Error('请再次输入新密码'))
      else if (value !== this.passwordForm.newPassword) callback(new Error('两次输入的新密码不一致'))
      else callback()
    }
    return {
      loading: false, saving: false, changingPassword: false, passwordDialog: false,
      form: { id: null, username: '', nickname: '', email: '', phone: '', avatar: '', gender: 0, role: '', status: 1 },
      passwordForm: { currentPassword: '', newPassword: '', confirmPassword: '' },
      profileRules: {
        nickname: [{ max: 50, message: '昵称不能超过50位', trigger: 'blur' }],
        email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
        phone: [{ validator: optionalPhone, trigger: 'blur' }],
        avatar: [{ max: 500, message: '头像地址过长', trigger: 'blur' }]
      },
      passwordRules: {
        currentPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
        newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 8, max: 64, message: '长度为8到64位', trigger: 'blur' }],
        confirmPassword: [{ validator: confirmPassword, trigger: 'blur' }]
      }
    }
  },
  created() { this.loadProfile() },
  methods: {
    async loadProfile() {
      this.loading = true
      try { const res = await this.$http.get('/user/me'); this.form = { ...this.form, ...(res.data || {}) } }
      finally { this.loading = false }
    },
    async saveProfile() {
      await this.$refs.profileForm.validate()
      this.saving = true
      try {
        const payload = { nickname: this.form.nickname, email: this.form.email, phone: this.form.phone, avatar: this.form.avatar, gender: this.form.gender }
        const res = await this.$http.put('/user/me', payload)
        this.form = { ...this.form, ...(res.data || {}) }
        this.$store.commit('SET_ADMIN', { user: this.form, token: this.$store.state.token })
        this.$message.success('个人资料已更新')
      } finally { this.saving = false }
    },
    async changePassword() {
      await this.$refs.passwordForm.validate()
      this.changingPassword = true
      try {
        await this.$http.put('/user/me/password', { currentPassword: this.passwordForm.currentPassword, newPassword: this.passwordForm.newPassword })
        this.$message.success('密码修改成功，请重新登录')
        this.passwordDialog = false
        this.$store.commit('LOGOUT')
        this.$router.replace('/login')
      } finally { this.changingPassword = false }
    },
    resetPasswordForm() { this.passwordForm = { currentPassword: '', newPassword: '', confirmPassword: '' }; this.$refs.passwordForm && this.$refs.passwordForm.clearValidate() },
    roleName(role) { return ({ admin: '系统管理员', merchant: '商家' })[role] || '普通用户' }
  }
}
</script>

<style scoped>
.page-head{margin-bottom:16px}.page-desc{color:#909399;font-size:13px;margin-top:5px}.profile-card,.form-card{border-radius:10px}.profile-card{text-align:center}.profile-card h3{margin:14px 0 4px}.profile-card p{color:#909399;margin:0 0 14px}.meta{display:flex;justify-content:space-between;text-align:left;font-size:13px;margin:12px 0}.meta span{color:#909399}.meta b{font-weight:500;color:#606266}.card-title{display:flex;justify-content:space-between;align-items:center}
</style>
