<template>
  <div class="page-container detail" v-if="hotel">
    <div class="hero">
      <img :src="hotel.cover || '/img/lijiang.jpg'" />
      <div>
        <h1>{{ hotel.name }}</h1>
        <el-rate :value="hotel.rating" disabled />
        <p>
          <i class="el-icon-location" /> {{ hotel.city }} · {{ hotel.address }}
        </p>
        <p>{{ hotel.description }}</p>
      </div>
    </div>
    <h2>可订房型</h2>
    <div class="rooms">
      <el-card v-for="room in rooms" :key="room.id">
        <h3>{{ room.roomName }}</h3>
        <p>{{ room.bedType }} · {{ room.breakfast ? "含早餐" : "不含早餐" }}</p>
        <b>¥{{ room.price }} <small>/晚</small></b>
        <span>剩余 {{ room.stock }} 间</span>
        <el-button type="primary" @click="open(room)">立即预订</el-button>
      </el-card>
    </div>
    <el-dialog title="确认住宿信息" :visible.sync="visible" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="入住人"
          ><el-input v-model="form.guestName"
        /></el-form-item>
        <el-form-item label="联系电话"
          ><el-input v-model="form.guestPhone"
        /></el-form-item>
        <el-form-item label="入住日期">
          <el-date-picker v-model="form.checkIn" value-format="yyyy-MM-dd" />
        </el-form-item>
        <el-form-item label="离店日期">
          <el-date-picker v-model="form.checkOut" value-format="yyyy-MM-dd" />
        </el-form-item>
        <el-form-item label="房间数量">
          <el-input-number
            v-model="form.quantity"
            :min="1"
            :max="selected.stock"
          />
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="book">确认预订并支付</el-button>
      </span>
    </el-dialog>
    <MockPaymentDialog :visible.sync="payVisible" :order="payment" @pay="pay" />
  </div>
</template>

<script>
import MockPaymentDialog from "../components/MockPaymentDialog.vue";

export default {
  components: { MockPaymentDialog },
  data() {
    return {
      hotel: null,
      rooms: [],
      visible: false,
      payVisible: false,
      selected: {},
      form: { quantity: 1 },
      createdOrder: null,
    };
  },
  computed: {
    payment() {
      const order = this.createdOrder || {};
      return {
        title: `${order.hotelName || ""} · ${order.roomName || ""}`,
        orderNo: order.orderNo,
        date: `${order.checkIn || ""} 至 ${order.checkOut || ""}`,
        quantity: `${order.quantity || 0} 间 / ${order.nights || 0} 晚`,
        amount: order.totalAmount,
      };
    },
  },
  async created() {
    await this.load();
  },
  methods: {
    localDate(date) {
      const year = date.getFullYear();
      const month = String(date.getMonth() + 1).padStart(2, "0");
      const day = String(date.getDate()).padStart(2, "0");
      return `${year}-${month}-${day}`;
    },
    async load() {
      const id = this.$route.params.id;
      const [hotel, rooms] = await Promise.all([
        this.$http.get("/hotel/detail/" + id),
        this.$http.get("/hotel/rooms/" + id),
      ]);
      this.hotel = hotel.data;
      this.rooms = rooms.data || [];
    },
    open(room) {
      if (!this.$store.getters.isLogin)
        return this.$router.push("/login?redirect=" + this.$route.fullPath);
      const checkIn = this.$route.query.checkIn || "";
      const nextDay = checkIn ? new Date(checkIn + "T00:00:00") : null;
      if (nextDay) nextDay.setDate(nextDay.getDate() + 1);
      this.selected = room;
      this.form = {
        hotelId: this.hotel.id,
        roomId: room.id,
        planId: this.$route.query.planId || undefined,
        quantity: 1,
        checkIn,
        checkOut: nextDay ? this.localDate(nextDay) : "",
        guestName: "",
        guestPhone: "",
      };
      this.visible = true;
    },
    async book() {
      if (
        !this.form.guestName ||
        !this.form.guestPhone ||
        !this.form.checkIn ||
        !this.form.checkOut
      )
        return this.$message.warning("请完整填写入住信息");
      const response = await this.$http.post("/hotel/book", this.form);
      this.createdOrder = response.data;
      this.visible = false;
      this.payVisible = true;
      await this.load();
    },
    async pay(method, done) {
      try {
        await this.$http.post("/hotel/pay/" + this.createdOrder.id, null, {
          params: { method, planId: this.$route.query.planId || undefined },
        });
        done();
        const returnTo = this.$route.query.returnTo;
        if (returnTo) {
          sessionStorage.setItem(
            "guilin_route_booking_notice",
            "酒店预订成功，已返回规划；你可以继续调整路线或选择日期生成日程"
          );
          await this.$router.push(returnTo);
        } else {
          this.$message.success("模拟支付成功，可在我的订单中查看住宿");
          await this.$router.push("/profile/orders");
        }
      } catch (error) {
        done();
      }
    },
  },
};
</script>

<style scoped>
.detail {
  padding: 30px 20px;
}
.hero {
  display: grid;
  grid-template-columns: 1.2fr 1fr;
  gap: 30px;
  margin-bottom: 40px;
}
.hero img {
  width: 100%;
  height: 360px;
  object-fit: cover;
  border-radius: 16px;
}
.hero p {
  color: #66736e;
  line-height: 1.8;
}
.rooms {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}
.rooms b {
  font-size: 23px;
  color: #ff6500;
}
.rooms span {
  display: block;
  color: #999;
  margin: 12px 0;
}
.rooms .el-button {
  width: 100%;
}
</style>
