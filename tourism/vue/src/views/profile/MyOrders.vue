<template>
  <el-card shadow="never">
    <div slot="header" class="head">
      <div>
        <b>我的订单</b>
        <small>门票与酒店统一展示；来自规划的订单会进入同一份日程</small>
      </div>
      <el-tag>{{ list.length }} 笔</el-tag>
    </div>
    <el-empty v-if="!list.length" description="还没有订单">
      <el-button type="primary" @click="$router.push('/route')"
        >先去规划行程</el-button
      >
    </el-empty>
    <el-table v-else :data="list">
      <el-table-column label="类型" width="80">
        <template slot-scope="{ row }">
          <el-tag
            size="mini"
            :type="row.kind === 'hotel' ? 'success' : 'primary'"
          >
            {{ row.kind === "hotel" ? "酒店" : "门票" }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="orderNo" label="订单号" width="165" />
      <el-table-column label="项目">
        <template slot-scope="{ row }">
          <b>{{ row.kind === "hotel" ? row.hotelName : row.ticketName }}</b>
          <small class="sub">
            {{ row.kind === "hotel" ? row.roomName : "数量 × " + row.quantity }}
          </small>
        </template>
      </el-table-column>
      <el-table-column label="日期" width="180">
        <template slot-scope="{ row }">
          {{
            row.kind === "hotel"
              ? row.checkIn + " 至 " + row.checkOut
              : row.visitDate
          }}
        </template>
      </el-table-column>
      <el-table-column label="金额" width="100">
        <template slot-scope="{ row }">¥{{ row.totalAmount }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template slot-scope="{ row }">
          <el-tag
            size="mini"
            :type="
              row.status === 'paid'
                ? 'success'
                : row.status === 'cancelled'
                ? 'info'
                : 'warning'
            "
          >
            {{ statusText[row.status] || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="205">
        <template slot-scope="{ row }">
          <el-button
            v-if="row.status === 'pending'"
            type="primary"
            size="mini"
            @click="pay(row)"
          >
            模拟支付
          </el-button>
          <el-button
            v-if="row.status === 'paid'"
            type="text"
            @click="openSchedule(row)"
          >
            {{ row.planId ? "查看对应日程" : "从行程生成日程" }}
          </el-button>
          <el-button
            v-if="row.status === 'pending'"
            type="text"
            @click="cancel(row)"
          >
            取消
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script>
export default {
  data() {
    return {
      list: [],
      statusText: {
        pending: "待支付",
        paid: "已支付",
        cancelled: "已取消",
        refunded: "已退款",
        confirmed: "已确认",
        completed: "已完成",
      },
    };
  },
  created() {
    this.load();
  },
  methods: {
    async load() {
      const [tickets, hotels] = await Promise.all([
        this.$http.get("/order/list", { params: { page: 1, size: 100 } }),
        this.$http.get("/hotel/my-orders"),
      ]);
      this.list = [
        ...(tickets.data?.records || []).map((item) => ({
          ...item,
          kind: "ticket",
        })),
        ...(hotels.data || []).map((item) => ({ ...item, kind: "hotel" })),
      ].sort((a, b) =>
        String(b.createTime || "").localeCompare(String(a.createTime || ""))
      );
    },
    async pay(row) {
      await this.$confirm(
        "这是演示支付，不会产生真实扣款。确认完成支付并加入对应日程？",
        "模拟支付"
      );
      await this.$http.post(
        row.kind === "hotel" ? "/hotel/pay/" + row.id : "/order/pay/" + row.id,
        null,
        { params: { planId: row.planId || undefined, method: "mock" } }
      );
      this.$message.success("支付成功，订单已加入对应日程");
      await this.load();
    },
    openSchedule(row) {
      this.$router.push(
        row.planId
          ? "/profile/schedules?planId=" + row.planId
          : "/profile/schedules"
      );
    },
    async cancel(row) {
      await this.$confirm(
        "取消后库存会立即返还，确认取消该订单？",
        "取消订单",
        {
          type: "warning",
        }
      );
      if (row.kind === "hotel") await this.$http.put("/hotel/cancel/" + row.id);
      else
        await this.$http.put("/order/update", {
          id: row.id,
          status: "cancelled",
        });
      await this.load();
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
.head small,
.sub {
  display: block;
  color: #999;
  margin-top: 5px;
}
</style>
