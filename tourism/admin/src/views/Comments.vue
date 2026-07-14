<template>
  <div>
    <div class="page-title">评价审核</div>
    <el-alert
      title="用户评价默认待审核，只有审核通过的内容才会出现在景点和前台页面。"
      type="info"
      show-icon
      :closable="false"
    /><el-card class="table"
      ><el-table :data="list" border stripe
        ><el-table-column prop="id" label="ID" width="65" /><el-table-column
          prop="userId"
          label="用户"
          width="80"
        /><el-table-column label="评价对象" width="150"
          ><template slot-scope="{ row }"
            ><el-tag size="mini">{{
              row.targetType === "spot"
                ? "景点"
                : row.targetType === "system"
                ? "整段旅程"
                : row.targetType
            }}</el-tag>
            #{{ row.targetId }}</template
          ></el-table-column
        ><el-table-column label="星级" width="150"
          ><template slot-scope="{ row }"
            ><el-rate
              :value="row.rating"
              disabled /></template></el-table-column
        ><el-table-column
          prop="content"
          label="内容"
          min-width="300"
        /><el-table-column label="状态" width="100"
          ><template slot-scope="{ row }"
            ><el-tag
              :type="
                row.status === 1
                  ? 'success'
                  : row.status === 2
                  ? 'danger'
                  : 'warning'
              "
              >{{
                row.status === 1
                  ? "已通过"
                  : row.status === 2
                  ? "已驳回"
                  : "待审核"
              }}</el-tag
            ></template
          ></el-table-column
        ><el-table-column label="审核操作" width="210"
          ><template slot-scope="{ row }"
            ><el-button size="mini" type="success" @click="audit(row, 1)"
              >通过</el-button
            ><el-button size="mini" type="warning" @click="audit(row, 2)"
              >驳回</el-button
            ><el-button size="mini" type="danger" @click="del(row.id)"
              >删除</el-button
            ></template
          ></el-table-column
        ></el-table
      ><el-pagination
        :total="total"
        :page-size="pageSize"
        :current-page="page"
        layout="total,prev,pager,next"
        @current-change="
          (p) => {
            page = p;
            load();
          }
        "
    /></el-card>
  </div>
</template>
<script>
export default {
  data() {
    return { list: [], total: 0, page: 1, pageSize: 15 };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const r = await this.$http.get("/comment/admin-list", {
        params: { page: this.page, size: this.pageSize },
      });
      this.list = r.data?.records || [];
      this.total = Number(r.data?.total || 0);
    },
    async audit(row, status) {
      await this.$http.put("/comment/update", { id: row.id, status });
      this.$message.success(status === 1 ? "评价已公开" : "评价已驳回");
      this.load();
    },
    async del(id) {
      await this.$confirm("确认删除该评价？", "提示");
      await this.$http.delete("/comment/delete/" + id);
      this.load();
    },
  },
};
</script>
<style scoped>
.page-title {
  font-size: 22px;
  font-weight: bold;
  margin-bottom: 16px;
}
.table {
  margin-top: 16px;
}
.el-pagination {
  text-align: right;
  margin-top: 16px;
}
</style>
