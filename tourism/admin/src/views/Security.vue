<template>
  <div>
    <div class="page-title">安全中心</div>
    <el-alert title="审计记录不保存密码、Token、验证码和请求体；可通过 traceId 关联服务器日志。"
              type="info" show-icon :closable="false" />

    <el-row :gutter="16" class="summary">
      <el-col :span="6"><el-card><div class="metric">{{ summary.total || 0 }}</div><div>24小时事件</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric danger">{{ summary.failed || 0 }}</div><div>失败事件</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric warning">{{ summary.highRisk || 0 }}</div><div>高危事件</div></el-card></el-col>
      <el-col :span="6"><el-card><div class="metric">{{ risks.length }}</div><div>待定位风险</div></el-card></el-col>
    </el-row>

    <el-tabs v-model="tab">
      <el-tab-pane label="审计回溯" name="logs">
        <el-card>
          <el-form inline size="small">
            <el-form-item label="事件"><el-select v-model="filters.eventType" clearable placeholder="全部">
              <el-option v-for="x in eventTypes" :key="x" :label="x" :value="x" />
            </el-select></el-form-item>
            <el-form-item label="级别"><el-select v-model="filters.severity" clearable placeholder="全部">
              <el-option v-for="x in ['INFO','WARN','HIGH','CRITICAL']" :key="x" :label="x" :value="x" />
            </el-select></el-form-item>
            <el-form-item label="账号"><el-input v-model.trim="filters.username" clearable /></el-form-item>
            <el-form-item label="来源IP"><el-input v-model.trim="filters.ip" clearable /></el-form-item>
            <el-button type="primary" size="small" @click="search">查询</el-button>
          </el-form>
          <el-table :data="logs" border stripe size="small">
            <el-table-column prop="createdAt" label="时间" width="160" />
            <el-table-column prop="eventType" label="事件" width="140" />
            <el-table-column label="级别" width="95"><template slot-scope="{row}">
              <el-tag :type="severityType(row.severity)" size="mini">{{ row.severity }}</el-tag>
            </template></el-table-column>
            <el-table-column label="结果" width="75"><template slot-scope="{row}">
              <el-tag :type="row.success===1?'success':'danger'" size="mini">{{ row.success===1?'成功':'失败' }}</el-tag>
            </template></el-table-column>
            <el-table-column prop="username" label="账号" width="110" />
            <el-table-column prop="role" label="角色" width="85" />
            <el-table-column prop="ipAddress" label="IP" width="130" />
            <el-table-column prop="requestPath" label="接口" min-width="190" show-overflow-tooltip />
            <el-table-column prop="detail" label="摘要" min-width="180" show-overflow-tooltip />
            <el-table-column prop="traceId" label="Trace ID" min-width="180" show-overflow-tooltip />
          </el-table>
          <el-pagination :total="total" :page-size="pageSize" :current-page="page"
                         layout="total,prev,pager,next" @current-change="changePage" />
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="风险定位" name="risks">
        <el-card>
          <el-table :data="risks" border stripe>
            <el-table-column prop="eventType" label="问题类型" width="150" />
            <el-table-column prop="severity" label="级别" width="100" />
            <el-table-column prop="ipAddress" label="来源IP" width="150" />
            <el-table-column prop="username" label="账号" width="130" />
            <el-table-column prop="count" label="次数" width="80" />
            <el-table-column prop="lastSeen" label="最近发生" width="170" />
            <el-table-column prop="suggestion" label="定位建议" min-width="260" />
            <el-table-column prop="traceId" label="Trace ID" min-width="180" />
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane label="数据库备份" name="backup">
        <el-card>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="定时备份">{{ backup.scheduledEnabled ? '已启用' : '未启用' }}</el-descriptions-item>
            <el-descriptions-item label="运行状态">{{ backup.running ? '执行中' : '空闲' }}</el-descriptions-item>
            <el-descriptions-item label="保留天数">{{ backup.retentionDays || '-' }}</el-descriptions-item>
            <el-descriptions-item label="最近成功">{{ backup.lastSuccessAt || '暂无' }}</el-descriptions-item>
            <el-descriptions-item label="最近文件">{{ backup.lastFileName || '暂无' }}</el-descriptions-item>
            <el-descriptions-item label="最近错误">{{ backup.lastError || '无' }}</el-descriptions-item>
          </el-descriptions>
          <el-button type="primary" :loading="backingUp" class="backup-button" @click="runBackup">立即备份</el-button>
          <div class="hint">定时任务默认关闭；启用前须安装 mysqldump，并配置 DB_BACKUP_ENABLED=true。</div>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script>
export default {
  data() {
    return {
      tab: 'logs', logs: [], risks: [], summary: {}, backup: {}, total: 0,
      page: 1, pageSize: 20, backingUp: false,
      filters: { eventType: '', severity: '', username: '', ip: '' },
      eventTypes: ['LOGIN_SUCCESS','LOGIN_FAILED','TOKEN_REJECTED','ACCESS_DENIED','DATA_WRITE','SYSTEM_ERROR','BACKUP_SUCCESS','BACKUP_FAILED']
    }
  },
  created() { this.loadAll() },
  methods: {
    async loadAll() { await Promise.all([this.loadLogs(), this.loadSummary(), this.loadRisks(), this.loadBackup()]) },
    async loadLogs() {
      const r = await this.$http.get('/security/audit-logs', { params: { page: this.page, size: this.pageSize, ...this.filters } })
      this.logs = r.data?.records || []; this.total = Number(r.data?.total || 0)
    },
    async loadSummary() { const r = await this.$http.get('/security/audit-summary', { params: { hours: 24 } }); this.summary = r.data || {} },
    async loadRisks() { const r = await this.$http.get('/security/risks', { params: { hours: 24 } }); this.risks = r.data || [] },
    async loadBackup() { const r = await this.$http.get('/security/backups/status'); this.backup = r.data || {} },
    search() { this.page = 1; this.loadLogs() },
    changePage(page) { this.page = page; this.loadLogs() },
    severityType(value) { return value === 'CRITICAL' ? 'danger' : value === 'HIGH' ? 'warning' : value === 'WARN' ? 'info' : 'success' },
    async runBackup() {
      await this.$confirm('确认立即创建数据库备份？', '安全确认')
      this.backingUp = true
      try { await this.$http.post('/security/backups/run'); this.$message.success('数据库备份完成'); await this.loadAll() }
      finally { this.backingUp = false }
    }
  }
}
</script>

<style scoped>
.page-title{font-size:22px;font-weight:bold;margin-bottom:16px}.summary{margin:16px 0}.metric{font-size:28px;font-weight:700;color:#409EFF;margin-bottom:6px}.metric.danger{color:#F56C6C}.metric.warning{color:#E6A23C}.el-pagination{text-align:right;margin-top:16px}.backup-button{margin-top:18px}.hint{margin-top:12px;color:#909399;font-size:13px}
</style>
