<template>
  <div class="page-container page">
    <div class="title">
      <div>
        <h1>精选门票预订</h1>
        <p>实时余票 · 订单保留15分钟 · 模拟支付不产生真实扣款</p>
      </div>
      <el-input v-model="keyword" placeholder="搜索门票" clearable />
    </div>
    <div class="grid">
      <el-card v-for="t in filtered" :key="t.id" class="ticket"
        ><div class="top">
          <el-tag>{{ t.type }}</el-tag
          ><span
            >余票 <b>{{ t.stock }}</b> 张</span
          >
        </div>
        <h3>{{ t.name }}</h3>
        <p class="desc">{{ t.description }}</p>
        <div class="bottom">
          <strong>¥{{ t.price }}</strong
          ><el-button
            type="primary"
            :disabled="t.stock < 1"
            @click="openOrder(t)"
            >立即预订</el-button
          >
        </div></el-card
      >
    </div>
    <el-pagination
      :total="total"
      :page-size="12"
      :current-page="page"
      layout="total,prev,pager,next"
      @current-change="
        (p) => {
          page = p;
        }
      "
    />
    <el-dialog
      :title="'预订 ' + selected.name"
      :visible.sync="orderVisible"
      width="480px"
      ><el-form :model="form" label-width="90px"
        ><el-form-item label="联系人"
          ><el-input v-model="form.contactName" /></el-form-item
        ><el-form-item label="联系电话"
          ><el-input v-model="form.contactPhone" /></el-form-item
        ><el-form-item label="游览日期"
          ><el-date-picker
            v-model="form.visitDate"
            value-format="yyyy-MM-dd"
            :picker-options="picker"
            style="width: 100%" /></el-form-item
        ><el-form-item label="门票数量"
          ><el-input-number
            v-model="form.quantity"
            :min="1"
            :max="Math.min(10, selected.stock || 1)" /></el-form-item
        ><el-form-item label="订单金额"
          ><b class="amount">¥{{ amount }}</b></el-form-item
        ></el-form
      ><span slot="footer"
        ><el-button @click="orderVisible = false">取消</el-button
        ><el-button type="primary" :loading="creating" @click="createOrder"
          >确认预订并支付</el-button
        ></span
      ></el-dialog
    >
    <MockPaymentDialog :visible.sync="payVisible" :order="payment" @pay="pay" />
  </div>
</template>
<script>
import MockPaymentDialog from "../components/MockPaymentDialog.vue";
export default {
  components: { MockPaymentDialog },
  data() {
    return {
      list: [],
      page: 1,
      keyword: "",
      selected: {},
      form: { quantity: 1 },
      orderVisible: false,
      payVisible: false,
      creating: false,
      createdOrder: null,
      picker: { disabledDate: (d) => d < Date.now() - 86400000 },
    };
  },
  computed: {
    allFiltered() {
      const k = this.keyword.trim(),
        spot = Number(this.$route.query.spotId || 0);
      return this.list.filter(
        (x) =>
          (!spot || Number(x.spotId) === spot) &&
          (!k || (x.name + x.description).includes(k))
      );
    },
    filtered() {
      const start = (this.page - 1) * 12;
      return this.allFiltered.slice(start, start + 12);
    },
    total() {
      return this.allFiltered.length;
    },
    amount() {
      return Number(this.selected.price || 0) * Number(this.form.quantity || 1);
    },
    payment() {
      const o = this.createdOrder || {};
      return {
        title: o.ticketName,
        orderNo: o.orderNo,
        date: o.visitDate,
        quantity: o.quantity + " 张",
        amount: o.totalAmount,
      };
    },
  },
  created() {
    this.keyword = this.$route.query.keyword || "";
    this.load();
  },
  watch: {
    keyword() {
      this.page = 1;
    },
  },
  methods: {
    async load() {
      const r = await this.$http.get("/ticket/list", {
        params: { page: 1, size: 100 },
      });
      this.list = r.data?.records || [];
      this.page = 1;
    },
    openOrder(t) {
      if (!this.$store.getters.isLogin)
        return this.$router.push(
          "/login?redirect=" + encodeURIComponent(this.$route.fullPath)
        );
      this.selected = t;
      this.form = {
        quantity: 1,
        visitDate: this.$route.query.visitDate || "",
        contactName: "",
        contactPhone: "",
      };
      this.orderVisible = true;
    },
    async createOrder() {
      if (
        !this.form.contactName ||
        !this.form.contactPhone ||
        !this.form.visitDate
      )
        return this.$message.warning("请完整填写订单信息");
      this.creating = true;
      try {
        const r = await this.$http.post("/order/add", {
          ticketId: this.selected.id,
          planId: this.$route.query.planId || undefined,
          ...this.form,
        });
        this.createdOrder = r.data;
        this.orderVisible = false;
        this.payVisible = true;
        await this.load();
      } finally {
        this.creating = false;
      }
    },
    async pay(method, done) {
      try {
        await this.$http.post("/order/pay/" + this.createdOrder.id, null, {
          params: { method, planId: this.$route.query.planId || undefined },
        });
        done();
        const returnTo = this.$route.query.returnTo;
        if (returnTo) {
          sessionStorage.setItem(
            "guilin_route_booking_notice",
            "门票预订成功，已返回规划；你可以继续调整路线或预订其他资源"
          );
          await this.$router.push(returnTo);
        } else {
          this.$message.success("模拟支付成功，可在我的订单中查看门票");
          await this.$router.push("/profile/orders");
        }
      } catch (e) {
        done();
      }
    },
  },
};
</script>
<style scoped>
.page {
  padding: 34px 20px;
}
.title {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.title p {
  color: #8a94a6;
}
.title .el-input {
  width: 320px;
}
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(270px, 1fr));
  gap: 18px;
  margin: 25px 0;
}
.ticket {
  border-radius: 14px;
  min-height: 285px;
}
.ticket /deep/ .el-card__body {
  min-height: 245px;
  display: flex;
  flex-direction: column;
}
.top,
.bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.top span {
  color: #8791a2;
}
.top b {
  color: #ff6500;
}
.desc {
  min-height: 66px;
  margin: 8px 0 18px;
  color: #788395;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.bottom {
  margin-top: auto;
  padding-top: 12px;
}
.bottom strong,
.amount {
  font-size: 26px;
  color: #ff6500;
}
</style>
