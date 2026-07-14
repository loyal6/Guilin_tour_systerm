<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
      <div class="page-title">订单管理</div>
      <el-button type="primary" size="small" icon="el-icon-plus" @click="openAdd">新建</el-button>
    </div>
    <el-card shadow="never" style="margin-bottom:16px;border-radius:10px">
      <el-input v-model="keyword" placeholder="搜索..." style="width:260px" clearable @clear="fetchList">
        <el-button slot="append" icon="el-icon-search" @click="fetchList"/>
      </el-input>
      <el-button style="margin-left:8px" icon="el-icon-refresh" @click="fetchList">刷新</el-button>
    </el-card>
    <el-card shadow="never" style="border-radius:10px">
      <el-table :data="list" border stripe style="width:100%">
        <el-table-column prop="id" label="ID" width="60"/>
        <el-table-column prop="orderNo" label="订单号" width="160"/>
        <el-table-column prop="ticketName" label="票种" width="160"/>
        <el-table-column prop="quantity" label="数量"/>
        <el-table-column prop="totalAmount" label="总价"/>
        <el-table-column prop="status" label="状态"/>
        <el-table-column prop="createTime" label="创建时间" width="160"/>
        <el-table-column label="操作" width="160" fixed="right">
          <template slot-scope="{row}">
            <el-button size="mini" @click="openEdit(row)">编辑</el-button>
            <el-button size="mini" type="danger" @click="del(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="text-align:right;margin-top:16px">
        <el-pagination :total="total" :page-size="pageSize" :current-page="page"
          layout="total,prev,pager,next" @current-change="handlePage"/>
      </div>
    </el-card>

    <el-dialog :title="isEdit?'编辑':'新建'" :visible.sync="showForm" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="订单号"><el-input v-model="form.orderNo" placeholder="请输入订单号"/></el-form-item>
        <el-form-item label="票种"><el-input v-model="form.ticketName" placeholder="请输入票种"/></el-form-item>
        <el-form-item label="数量"><el-input v-model="form.quantity" placeholder="请输入数量"/></el-form-item>
        <el-form-item label="总价"><el-input v-model="form.totalAmount" placeholder="请输入总价"/></el-form-item>
        <el-form-item label="状态"><el-input v-model="form.status" placeholder="请输入状态"/></el-form-item>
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
    return {
      list: [], total: 0, page: 1, pageSize: 10, keyword: '',
      showForm: false, isEdit: false, saving: false, form: {}
    }
  },
  created() { this.fetchList() },
  methods: {
    async fetchList() {
      const res = await this.$http.get('/order/list', { params: { page: this.page, size: this.pageSize } })
      this.list  = res.data?.records || []
      this.total = Number(res.data?.total || 0)
    },
    handlePage(p) { this.page = p; this.fetchList() },
    openAdd()     { this.isEdit = false; this.form = {}; this.showForm = true },
    openEdit(row) { this.isEdit = true;  this.form = { ...row }; this.showForm = true },
    async save() {
      this.saving = true
      try {
        if (this.isEdit) await this.$http.put('/order/update', this.form)
        else             await this.$http.post('/order/add',    this.form)
        this.$message.success('保存成功'); this.showForm = false; this.fetchList()
      } finally { this.saving = false }
    },
    del(id) {
      this.$confirm('确认删除该条记录？', '提示', { type: 'warning' }).then(async () => {
        await this.$http.delete('/order/delete/' + id)
        this.$message.success('删除成功'); this.fetchList()
      }).catch(() => {})
    }
  }
}
</script>
