<template>
  <div>
    <div class="page-head">
      <div>
        <div class="page-title">用户管理</div>
        <div class="page-desc">维护普通用户、商家和管理员账号；禁用后账号将无法登录。</div>
      </div>
      <el-button type="primary" size="small" icon="el-icon-plus" @click="openAdd">新建账号</el-button>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-input v-model.trim="filters.keyword" placeholder="用户名、昵称或邮箱" clearable
                prefix-icon="el-icon-search" @keyup.enter.native="search" @clear="search" />
      <el-select v-model="filters.role" placeholder="全部角色" clearable @change="search">
        <el-option v-for="item in roles" :key="item.value" :label="item.label" :value="item.value" />
      </el-select>
      <el-select v-model="filters.status" placeholder="全部状态" clearable @change="search">
        <el-option label="正常" :value="1" />
        <el-option label="已禁用" :value="0" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button icon="el-icon-refresh" @click="resetFilters">重置</el-button>
    </el-card>

    <el-card shadow="never" class="table-card">
      <el-table v-loading="loading" :data="list" border stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" min-width="130" />
        <el-table-column prop="nickname" label="昵称" min-width="130">
          <template slot-scope="{row}">{{ row.nickname || '-' }}</template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱" min-width="190">
          <template slot-scope="{row}">{{ row.email || '-' }}</template>
        </el-table-column>
        <el-table-column prop="role" label="角色" width="100">
          <template slot-scope="{row}"><el-tag size="small" :type="roleTag(row.role)">{{ roleName(row.role) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template slot-scope="{row}"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '正常' : '已禁用' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="190" fixed="right">
          <template slot-scope="{row}">
            <el-button size="mini" @click="openEdit(row)">编辑</el-button>
            <el-button size="mini" :type="row.status === 1 ? 'danger' : 'success'"
                       :disabled="isCurrent(row)" @click="toggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination :total="total" :page-size="pageSize" :current-page="page"
          layout="total,prev,pager,next" @current-change="handlePage" />
      </div>
    </el-card>

    <el-dialog :title="isEdit ? '编辑账号' : '新建账号'" :visible.sync="showForm" width="540px" @closed="resetForm">
      <el-form ref="userForm" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model.trim="form.username" :disabled="isEdit" maxlength="30" />
        </el-form-item>
        <el-form-item :label="isEdit ? '重置密码' : '初始密码'" :prop="isEdit ? '' : 'password'">
          <el-input v-model="form.password" type="password" show-password maxlength="64"
                    :placeholder="isEdit ? '留空表示不修改密码' : '至少8位'" />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname"><el-input v-model.trim="form.nickname" maxlength="50" /></el-form-item>
        <el-form-item label="邮箱" prop="email"><el-input v-model.trim="form.email" maxlength="100" /></el-form-item>
        <el-form-item label="手机号" prop="phone"><el-input v-model.trim="form.phone" maxlength="11" /></el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width:100%" :disabled="isEdit && isCurrent(form)">
            <el-option v-for="item in roles" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-alert v-if="isEdit" title="如需限制账号登录，请在列表中使用“禁用”；不会删除其历史业务数据。" type="info" :closable="false" />
      </el-form>
      <span slot="footer">
        <el-button @click="showForm=false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </span>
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
    return {
      loading: false, saving: false, list: [], total: 0, page: 1, pageSize: 10,
      filters: { keyword: '', role: '', status: '' },
      roles: [
        { value: 'user', label: '普通用户' },
        { value: 'merchant', label: '商家' },
        { value: 'admin', label: '管理员' }
      ],
      showForm: false, isEdit: false,
      form: this.emptyForm(),
      rules: {
        username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 3, max: 30, message: '长度为3到30位', trigger: 'blur' }],
        password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }, { min: 8, max: 64, message: '长度为8到64位', trigger: 'blur' }],
        nickname: [{ max: 50, message: '昵称不能超过50位', trigger: 'blur' }],
        email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
        phone: [{ validator: optionalPhone, trigger: 'blur' }],
        role: [{ required: true, message: '请选择角色', trigger: 'change' }]
      }
    }
  },
  computed: { currentAdmin() { return this.$store.getters.admin || {} } },
  created() { this.fetchList() },
  methods: {
    emptyForm() { return { id: null, username: '', password: '', nickname: '', email: '', phone: '', gender: 0, role: 'user' } },
    async fetchList() {
      this.loading = true
      try {
        const params = { page: this.page, size: this.pageSize }
        if (this.filters.keyword) params.keyword = this.filters.keyword
        if (this.filters.role) params.role = this.filters.role
        if (this.filters.status !== '') params.status = this.filters.status
        const res = await this.$http.get('/user/list', { params })
        this.list = res.data?.records || []
        this.total = Number(res.data?.total || 0)
      } finally { this.loading = false }
    },
    search() { this.page = 1; this.fetchList() },
    resetFilters() { this.filters = { keyword: '', role: '', status: '' }; this.search() },
    handlePage(page) { this.page = page; this.fetchList() },
    openAdd() { this.isEdit = false; this.form = this.emptyForm(); this.showForm = true },
    openEdit(row) { this.isEdit = true; this.form = { ...this.emptyForm(), ...row, password: '' }; this.showForm = true },
    resetForm() { this.$refs.userForm && this.$refs.userForm.clearValidate(); this.form = this.emptyForm() },
    async save() {
      await this.$refs.userForm.validate()
      this.saving = true
      try {
        const payload = { ...this.form }
        if (!payload.password) delete payload.password
        if (this.isEdit) {
          delete payload.username
          await this.$http.put('/user/update', payload)
        } else {
          delete payload.id
          delete payload.gender
          await this.$http.post('/user/add', payload)
        }
        this.$message.success('账号信息已保存')
        this.showForm = false
        await this.fetchList()
      } finally { this.saving = false }
    },
    async toggleStatus(row) {
      const next = row.status === 1 ? 0 : 1
      const action = next === 0 ? '禁用' : '启用'
      await this.$confirm(`确定${action}账号“${row.username}”吗？`, `${action}账号`, { type: next === 0 ? 'warning' : 'success' })
      await this.$http.put(`/user/${row.id}/status`, { status: next })
      this.$message.success(`账号已${action}`)
      await this.fetchList()
    },
    isCurrent(row) { return Number(row.id) === Number(this.currentAdmin.id) },
    roleName(role) { return ({ user: '普通用户', merchant: '商家', admin: '管理员' })[role] || role },
    roleTag(role) { return ({ user: '', merchant: 'warning', admin: 'danger' })[role] || 'info' }
  }
}
</script>

<style scoped>
.page-head{display:flex;justify-content:space-between;align-items:center;margin-bottom:16px}.page-desc{color:#909399;font-size:13px;margin-top:5px}.filter-card{margin-bottom:16px;border-radius:10px}.filter-card .el-input{width:250px;margin-right:10px}.filter-card .el-select{width:140px;margin-right:10px}.table-card{border-radius:10px}.pager{text-align:right;margin-top:16px}
</style>
