<template>
  <el-card shadow="never">
    <div slot="header" class="head">
      <div>
        <b>我的行程</b>
        <small>选择行程生成日程，系统会按天次安排日期和游览时间</small>
      </div>
      <el-button type="primary" size="small" @click="$router.push('/route')">
        规划新行程
      </el-button>
    </div>

    <el-alert
      v-if="list.length"
      title="下一步：点击“生成日程”，选择出发日期，把收藏的路线落实为每日安排"
      type="warning"
      show-icon
      :closable="false"
      class="guide"
    />

    <el-empty v-if="!list.length" description="暂无已保存行程" />
    <el-table v-else :data="list">
      <el-table-column prop="title" label="行程名称" />
      <el-table-column prop="totalDays" label="天数" width="80" />
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="350">
        <template slot-scope="{ row }">
          <el-button
            type="text"
            @click="$router.push('/route?planId=' + row.id)"
          >
            导入规划
          </el-button>
          <el-button
            class="schedule-guide"
            type="warning"
            size="mini"
            icon="el-icon-date"
            @click="$router.push('/profile/schedules?importPlanId=' + row.id)"
          >
            生成日程
          </el-button>
          <el-button type="text" @click="edit(row)">修改</el-button>
          <el-button type="text" class="danger" @click="remove(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog title="修改行程" :visible.sync="visible">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称"
          ><el-input v-model="form.title"
        /></el-form-item>
        <el-form-item label="说明">
          <el-input type="textarea" v-model="form.description" />
        </el-form-item>
        <el-form-item label="天数">
          <el-input-number v-model="form.totalDays" :min="1" />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </span>
    </el-dialog>
  </el-card>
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
    async load() {
      const r = await this.$http.get("/route/my-list");
      this.list = r.data || [];
    },
    edit(x) {
      this.form = {
        ...x,
        waypoints:
          typeof x.waypoints === "string"
            ? JSON.parse(x.waypoints)
            : x.waypoints,
      };
      this.visible = true;
    },
    async save() {
      await this.$http.put(
        "/route/update",
        {
          title: this.form.title,
          description: this.form.description,
          totalDays: this.form.totalDays,
          waypoints: this.form.waypoints,
        },
        { params: { id: this.form.id } }
      );
      this.visible = false;
      this.load();
    },
    async remove(x) {
      await this.$confirm("删除后无法恢复，确定继续？");
      await this.$http.delete("/route/delete/" + x.id);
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
.head small {
  display: block;
  margin-top: 6px;
  color: #8a94a6;
}
.guide {
  margin-bottom: 18px;
}
.schedule-guide {
  box-shadow: 0 5px 14px rgba(230, 162, 60, 0.3);
  animation: guide-pulse 1.8s ease-in-out infinite;
}
.danger {
  color: #f56c6c;
}
@keyframes guide-pulse {
  50% {
    transform: translateY(-1px);
    box-shadow: 0 7px 20px rgba(230, 162, 60, 0.5);
  }
}
</style>
