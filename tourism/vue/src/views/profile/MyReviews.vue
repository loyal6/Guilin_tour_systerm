<template>
  <el-card shadow="never">
    <div slot="header" class="head">
      <div><b>我的评价</b><small>被驳回的评价会标记为“待修改”，修改后重新进入审核。</small></div>
      <el-button size="small" icon="el-icon-refresh" @click="load">刷新</el-button>
    </div>
    <el-empty v-if="!list.length" description="暂无评价" />
    <el-table v-else :data="list" stripe>
      <el-table-column label="评价对象" width="130">
        <template slot-scope="{ row }">{{ targetText[row.targetType] || row.targetType }} #{{ row.targetId }}</template>
      </el-table-column>
      <el-table-column label="评分" width="150">
        <template slot-scope="{ row }"><el-rate :value="row.rating" disabled /></template>
      </el-table-column>
      <el-table-column prop="content" label="评价内容" min-width="260" show-overflow-tooltip />
      <el-table-column label="状态" width="110">
        <template slot-scope="{ row }">
          <el-tag :type="statusType[row.status]">{{ statusText[row.status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template slot-scope="{ row }">
          <el-button v-if="row.status === 2" type="text" @click="edit(row)">修改并重审</el-button>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="修改被驳回的评价" :visible.sync="visible" width="480px">
      <el-form label-position="top">
        <el-form-item label="评分"><el-rate v-model="form.rating" /></el-form-item>
        <el-form-item label="评价内容">
          <el-input v-model="form.content" type="textarea" :rows="5" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">提交重新审核</el-button>
      </span>
    </el-dialog>
  </el-card>
</template>

<script>
export default {
  data() {
    return {
      list: [], visible: false, saving: false, form: {},
      targetText: { spot: '景点', system: '系统体验', hotel: '住宿', guide: '攻略' },
      statusText: { 0: '待审核', 1: '已通过', 2: '待修改' },
      statusType: { 0: 'warning', 1: 'success', 2: 'danger' }
    }
  },
  created() { this.load() },
  methods: {
    async load() {
      const res = await this.$http.get('/comment/my-list', { params: { page: 1, size: 100 } })
      this.list = res.data?.records || []
    },
    edit(row) {
      this.form = { id: row.id, rating: row.rating, content: row.content }
      this.visible = true
    },
    async save() {
      if (!String(this.form.content || '').trim()) return this.$message.warning('请填写评价内容')
      this.saving = true
      try {
        await this.$http.put('/comment/my-update', this.form)
        this.$message.success('已重新提交审核')
        this.visible = false
        await this.load()
      } finally {
        this.saving = false
      }
    }
  }
}
</script>

<style scoped>
.head{display:flex;align-items:center;justify-content:space-between}.head small{display:block;color:#909399;margin-top:6px}.muted{color:#c0c4cc}
</style>
