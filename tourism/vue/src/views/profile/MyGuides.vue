<template>
  <el-card shadow="never"
    ><div slot="header" class="head">
      <b>我的攻略</b
      ><el-button size="small" type="primary" @click="$router.push('/guide')"
        >发布新攻略</el-button
      >
    </div>
    <el-empty v-if="!list.length" description="还没有发布攻略" /><el-table
      v-else
      :data="list"
      ><el-table-column prop="title" label="标题" /><el-table-column
        prop="viewCount"
        label="浏览"
        width="80"
      /><el-table-column
        prop="createTime"
        label="发布时间"
        width="170"
      /><el-table-column label="操作" width="190"
        ><template slot-scope="{ row }"
          ><el-button type="text" @click="$router.push('/guide/' + row.id)"
            >查看</el-button
          ><el-button type="text" @click="edit(row)">修改</el-button
          ><el-button type="text" class="danger" @click="remove(row)"
            >删除</el-button
          ></template
        ></el-table-column
      ></el-table><el-dialog title="修改攻略" :visible.sync="visible" width="600px"><el-form :model="form" label-width="70px"><el-form-item label="标题"><el-input v-model="form.title"/></el-form-item><el-form-item label="封面"><el-input v-model="form.cover"/></el-form-item><el-form-item label="内容"><el-input type="textarea" :rows="10" v-model="form.content"/></el-form-item></el-form><span slot="footer"><el-button @click="visible=false">取消</el-button><el-button type="primary" @click="save">保存</el-button></span></el-dialog
    ></el-card
  >
</template>
<script>
export default {
  data() {
    return { list: [], visible: false, form: {} };
  },
  created() {
    this.load();
  },
  methods: {
    edit(row) { this.form = { ...row }; this.visible = true; },
    async save() { await this.$http.put('/guide/update', this.form); this.visible=false; this.$message.success('攻略已更新'); this.load(); },
    async load() {
      const r = await this.$http.get("/guide/my-list", {
        params: { page: 1, size: 50 },
      });
      this.list = r.data?.records || [];
    },
    async remove(row) {
      await this.$confirm("确定删除这篇攻略？", "提示");
      await this.$http.delete("/guide/delete/" + row.id);
      this.$message.success("已删除");
      this.load();
    },
  },
};
</script>
<style scoped>
.head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.danger {
  color: #f56c6c;
}
</style>
