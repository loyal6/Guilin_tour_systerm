<template>
  <div>
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:16px">
      <div class="page-title">门票管理</div>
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
        <el-table-column prop="name" label="名称" width="160"/>
        <el-table-column prop="type" label="类型"/>
        <el-table-column prop="price" label="价格"/>
        <el-table-column prop="originalPrice" label="原价"/>
        <el-table-column prop="stock" label="库存"/>
        <el-table-column prop="status" label="状态"/>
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
        <el-form-item label="名称"><el-input v-model="form.name" placeholder="请输入名称"/></el-form-item>
        <el-form-item label="类型"><el-input v-model="form.type" placeholder="请输入类型"/></el-form-item>
        <el-form-item label="价格"><el-input v-model="form.price" placeholder="请输入价格"/></el-form-item>
        <el-form-item label="原价"><el-input v-model="form.originalPrice" placeholder="请输入原价"/></el-form-item>
        <el-form-item label="库存"><el-input v-model="form.stock" placeholder="请输入库存"/></el-form-item>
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
      const res = await this.$http.get('/ticket/list', { params: { page: this.page, size: this.pageSize } })
      this.list  = res.data?.records || []
      this.total = Number(res.data?.total || 0)
    },
    handlePage(p) { this.page = p; this.fetchList() },
    openAdd()     { this.isEdit = false; this.form = {}; this.showForm = true },
    openEdit(row) { this.isEdit = true;  this.form = { ...row }; this.showForm = true },
    async save() {
      this.saving = true
      try {
        if (this.isEdit) await this.$http.put('/ticket/update', this.form)
        else             await this.$http.post('/ticket/add',    this.form)
        this.$message.success('保存成功'); this.showForm = false; this.fetchList()
      } finally { this.saving = false }
    },
    del(id) {
      this.$confirm('确认删除该条记录？', '提示', { type: 'warning' }).then(async () => {
        await this.$http.delete('/ticket/delete/' + id)
        this.$message.success('删除成功'); this.fetchList()
      }).catch(() => {})
    }
  }
}
</script>
