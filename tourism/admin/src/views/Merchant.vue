<template>
  <div class="merchant-page" v-loading="loading">
    <section class="hero">
      <div>
        <div class="eyebrow">HOTEL OPERATIONS</div>
        <h1>{{ currentHotel ? currentHotel.name : '商家经营工作台' }}</h1>
        <p>订单处理、房态库存和酒店资料统一管理；当前账号仅能维护名下酒店。</p>
      </div>
      <div class="identity" v-if="currentHotel">
        <span>酒店 ID</span><strong>#{{ currentHotel.id }}</strong>
        <el-tag size="small" :type="currentHotel.status === 1 ? 'success' : 'info'">
          {{ currentHotel.status === 1 ? '营业中' : '已下架' }}
        </el-tag>
      </div>
    </section>

    <el-alert
      v-if="!loading && !currentHotel"
      title="该商家账号尚未关联酒店，请联系管理员完成酒店分配"
      type="warning"
      :closable="false"
      show-icon
      class="empty-alert"
    />

    <div class="metric-grid">
      <div class="metric-card"><i class="el-icon-s-order blue"/><div><span>待处理订单</span><strong>{{ overview.pendingOrders || 0 }}</strong><small>待支付确认 / 待确认</small></div></div>
      <div class="metric-card"><i class="el-icon-house green"/><div><span>可售库存</span><strong>{{ overview.availableStock || 0 }}</strong><small>{{ overview.roomTypeCount || 0 }} 个房型</small></div></div>
      <div class="metric-card"><i class="el-icon-tickets orange"/><div><span>累计订单</span><strong>{{ overview.totalOrders || 0 }}</strong><small>当前酒店全部订单</small></div></div>
      <div class="metric-card"><i class="el-icon-coin purple"/><div><span>有效订单金额</span><strong>¥{{ money(overview.revenue) }}</strong><small>已支付 / 已确认 / 已完成</small></div></div>
    </div>

    <el-card shadow="never" class="process-card">
      <div class="process-title">今日经营流程</div>
      <div class="process-flow">
        <span><b>1</b> 核对已支付订单</span><i class="el-icon-right"/>
        <span><b>2</b> 确认入住信息</span><i class="el-icon-right"/>
        <span><b>3</b> 更新房价与库存</span><i class="el-icon-right"/>
        <span><b>4</b> 完成离店订单</span>
      </div>
    </el-card>

    <el-tabs v-model="tab" type="border-card" class="workspace" @tab-click="handleTab">
      <el-tab-pane label="酒店资料" name="hotel">
        <div v-if="currentHotel" class="hotel-profile">
          <img :src="currentHotel.cover || fallbackCover" alt="酒店封面" />
          <div class="hotel-copy">
            <div class="section-heading">
              <div><h2>{{ currentHotel.name }}</h2><p>{{ currentHotel.type || '酒店' }} · {{ currentHotel.city || '桂林市' }}</p></div>
              <el-button type="primary" icon="el-icon-edit" @click="editHotel">修改酒店资料</el-button>
            </div>
            <p class="address"><i class="el-icon-location-outline"/> {{ currentHotel.address || '暂未填写地址' }}</p>
            <p class="description">{{ currentHotel.description || '暂未填写酒店介绍' }}</p>
            <div class="fact-list">
              <span>价格区间 <b>¥{{ money(currentHotel.priceMin) }} - ¥{{ money(currentHotel.priceMax) }}</b></span>
              <span>评分 <b>{{ currentHotel.rating || '暂无' }}</b></span>
              <span>可售库存 <b>{{ currentHotel.roomCount || 0 }} 间</b></span>
            </div>
            <div class="facilities"><el-tag v-for="item in facilityList" :key="item" size="small">{{ item }}</el-tag></div>
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="房型与库存" name="room">
        <div class="table-toolbar">
          <div><h3>房型与实时库存</h3><p>用户预订后库存会自动扣减，请及时补充可售房量。</p></div>
          <el-button type="primary" icon="el-icon-plus" :disabled="!currentHotel" @click="editRoom()">新增房型</el-button>
        </div>
        <el-table :data="rooms" stripe empty-text="当前酒店暂无房型">
          <el-table-column label="房型" min-width="180"><template slot-scope="{ row }"><div class="room-name"><img :src="row.cover || currentHotel && currentHotel.cover || fallbackCover"/><div><strong>{{ row.roomName }}</strong><small>{{ row.bedType || '床型待完善' }}</small></div></div></template></el-table-column>
          <el-table-column prop="price" label="每晚价格" width="120"><template slot-scope="{ row }"><b class="price">¥{{ money(row.price) }}</b></template></el-table-column>
          <el-table-column prop="stock" label="剩余库存" width="110"><template slot-scope="{ row }"><el-tag :type="row.stock <= 2 ? 'danger' : row.stock <= 5 ? 'warning' : 'success'">{{ row.stock }} 间</el-tag></template></el-table-column>
          <el-table-column label="早餐" width="90"><template slot-scope="{ row }">{{ row.breakfast === 1 ? '含早餐' : '不含早' }}</template></el-table-column>
          <el-table-column label="状态" width="90"><template slot-scope="{ row }"><el-tag size="small" :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '在售' : '下架' }}</el-tag></template></el-table-column>
          <el-table-column label="操作" width="150" fixed="right"><template slot-scope="{ row }"><el-button type="text" @click="editRoom(row)">修改</el-button><el-button type="text" class="danger" @click="deleteRoom(row)">删除</el-button></template></el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane name="order">
        <span slot="label">住宿订单 <el-badge v-if="overview.pendingOrders" :value="overview.pendingOrders" /></span>
        <div class="table-toolbar">
          <div><h3>名下酒店订单</h3><p>只显示当前商家酒店产生的订单，订单归属和金额不可修改。</p></div>
          <div>
            <el-select v-model="orderStatus" clearable placeholder="全部状态" size="small" @change="changeOrderFilter">
              <el-option v-for="item in statusList" :key="item.value" :label="item.label" :value="item.value"/>
            </el-select>
            <el-button size="small" icon="el-icon-refresh" @click="loadOrders">刷新</el-button>
          </div>
        </div>
        <el-table :data="orders" stripe empty-text="当前筛选条件下暂无订单">
          <el-table-column prop="orderNo" label="订单号" width="175"/>
          <el-table-column label="房型 / 客人" min-width="190"><template slot-scope="{ row }"><strong>{{ row.roomName }}</strong><div class="subtext">{{ row.guestName }} · {{ maskPhone(row.guestPhone) }}</div></template></el-table-column>
          <el-table-column label="入住日期" width="190"><template slot-scope="{ row }">{{ row.checkIn }} 至 {{ row.checkOut }}<div class="subtext">{{ row.nights }}晚 · {{ row.quantity }}间</div></template></el-table-column>
          <el-table-column label="金额" width="105"><template slot-scope="{ row }"><b class="price">¥{{ money(row.totalAmount) }}</b></template></el-table-column>
          <el-table-column label="状态" width="135"><template slot-scope="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
          <el-table-column label="订单处理" width="190" fixed="right"><template slot-scope="{ row }">
            <el-select v-if="nextStatuses(row.status).length" :value="row.status" size="mini" placeholder="变更状态" @change="saveOrder(row, $event)">
              <el-option :label="statusLabel(row.status)" :value="row.status" disabled/>
              <el-option v-for="status in nextStatuses(row.status)" :key="status" :label="statusLabel(status)" :value="status"/>
            </el-select>
            <span v-else class="subtext">状态已结束</span>
            <el-button v-if="['completed','cancelled'].includes(row.status)" type="text" class="danger" @click="deleteOrder(row)">删除</el-button>
          </template></el-table-column>
        </el-table>
        <div class="pager"><el-pagination background layout="total, prev, pager, next" :total="orderTotal" :page-size="pageSize" :current-page="page" @current-change="changePage"/></div>
      </el-tab-pane>
    </el-tabs>

    <el-dialog title="维护酒店资料" :visible.sync="hotelDialog" width="680px" append-to-body>
      <el-form :model="hotelForm" label-width="92px">
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="酒店名称"><el-input v-model="hotelForm.name"/></el-form-item></el-col><el-col :span="12"><el-form-item label="经营状态"><el-radio-group v-model="hotelForm.status"><el-radio :label="1">营业</el-radio><el-radio :label="0">下架</el-radio></el-radio-group></el-form-item></el-col></el-row>
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="类型"><el-input v-model="hotelForm.type"/></el-form-item></el-col><el-col :span="12"><el-form-item label="城市"><el-input v-model="hotelForm.city"/></el-form-item></el-col></el-row>
        <el-form-item label="详细地址"><el-input v-model="hotelForm.address"/></el-form-item>
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="最低价"><el-input-number v-model="hotelForm.priceMin" :min="0" :precision="2"/></el-form-item></el-col><el-col :span="12"><el-form-item label="最高价"><el-input-number v-model="hotelForm.priceMax" :min="0" :precision="2"/></el-form-item></el-col></el-row>
        <el-form-item label="酒店封面"><el-input v-model="hotelForm.cover" placeholder="图片地址"/></el-form-item>
        <el-form-item label="配套设施"><el-input v-model="hotelForm.facilities" placeholder="使用逗号分隔，如 WiFi,停车场,餐厅"/></el-form-item>
        <el-form-item label="酒店介绍"><el-input type="textarea" :rows="4" v-model="hotelForm.description"/></el-form-item>
      </el-form>
      <span slot="footer"><el-button @click="hotelDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveHotel">保存修改</el-button></span>
    </el-dialog>

    <el-dialog :title="roomForm.id ? '修改房型与库存' : '新增房型'" :visible.sync="roomDialog" width="620px" append-to-body>
      <el-form :model="roomForm" label-width="88px">
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="房型名称"><el-input v-model="roomForm.roomName"/></el-form-item></el-col><el-col :span="12"><el-form-item label="床型"><el-input v-model="roomForm.bedType"/></el-form-item></el-col></el-row>
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="每晚价格"><el-input-number v-model="roomForm.price" :min="0" :precision="2"/></el-form-item></el-col><el-col :span="12"><el-form-item label="可售库存"><el-input-number v-model="roomForm.stock" :min="0"/></el-form-item></el-col></el-row>
        <el-row :gutter="16"><el-col :span="12"><el-form-item label="早餐"><el-switch v-model="roomForm.breakfast" :active-value="1" :inactive-value="0" active-text="含早餐"/></el-form-item></el-col><el-col :span="12"><el-form-item label="销售状态"><el-switch v-model="roomForm.status" :active-value="1" :inactive-value="0" active-text="在售"/></el-form-item></el-col></el-row>
        <el-form-item label="房型图片"><el-input v-model="roomForm.cover" placeholder="留空则使用酒店封面"/></el-form-item>
      </el-form>
      <span slot="footer"><el-button @click="roomDialog = false">取消</el-button><el-button type="primary" :loading="saving" @click="saveRoom">保存房型</el-button></span>
    </el-dialog>
  </div>
</template>

<script>
export default {
  data() {
    return {
      tab: 'hotel', loading: false, saving: false,
      hotels: [], rooms: [], orders: [], overview: {},
      orderStatus: '', page: 1, pageSize: 20, orderTotal: 0,
      hotelDialog: false, roomDialog: false, hotelForm: {}, roomForm: {},
      fallbackCover: '/img/places/1.jpg',
      statusList: [
        { value: 'pending', label: '待支付' }, { value: 'paid', label: '已支付待确认' },
        { value: 'confirmed', label: '已确认' }, { value: 'completed', label: '已完成' },
        { value: 'cancelled', label: '已取消' }
      ]
    }
  },
  computed: {
    currentHotel() { return this.hotels[0] || null },
    facilityList() { return (this.currentHotel?.facilities || '').split(/[,，]/).map(x => x.trim()).filter(Boolean) }
  },
  created() { this.load() },
  methods: {
    async load() {
      this.loading = true
      try {
        const [hotels, overview] = await Promise.all([this.$http.get('/merchant/hotels'), this.$http.get('/merchant/overview')])
        this.hotels = hotels.data || []
        this.overview = overview.data || {}
        await Promise.all([this.loadRooms(), this.loadOrders()])
      } finally { this.loading = false }
    },
    async loadRooms() {
      if (!this.currentHotel) { this.rooms = []; return }
      const res = await this.$http.get('/merchant/rooms', { params: { hotelId: this.currentHotel.id } })
      this.rooms = res.data || []
    },
    async loadOrders() {
      if (!this.currentHotel) { this.orders = []; this.orderTotal = 0; return }
      const params = { page: this.page, size: this.pageSize }
      if (this.orderStatus) params.status = this.orderStatus
      const res = await this.$http.get('/merchant/orders', { params })
      this.orders = res.data?.records || []
      this.orderTotal = Number(res.data?.total || 0)
    },
    handleTab(tab) { if (tab.name === 'room') this.loadRooms(); if (tab.name === 'order') this.loadOrders() },
    editHotel() { if (!this.currentHotel) return; this.hotelForm = { ...this.currentHotel }; this.hotelDialog = true },
    async saveHotel() {
      this.saving = true
      try { await this.$http.post('/merchant/hotel', this.hotelForm); this.$message.success('酒店资料已更新'); this.hotelDialog = false; await this.load() }
      finally { this.saving = false }
    },
    editRoom(room) {
      this.roomForm = room ? { ...room } : { hotelId: this.currentHotel.id, roomName: '', bedType: '', price: 0, stock: 1, breakfast: 0, status: 1, cover: '' }
      this.roomDialog = true
    },
    async saveRoom() {
      this.saving = true
      try { await this.$http.post('/merchant/room', this.roomForm); this.$message.success('房型和库存已保存'); this.roomDialog = false; await this.load() }
      finally { this.saving = false }
    },
    async deleteRoom(room) {
      try { await this.$confirm(`确认删除“${room.roomName}”吗？有进行中订单时系统会阻止删除。`, '删除房型', { type: 'warning' }); await this.$http.delete('/merchant/room/' + room.id); this.$message.success('房型已删除'); await this.load() }
      catch (error) { if (error !== 'cancel' && error !== 'close') await this.loadRooms() }
    },
    async saveOrder(row, status) {
      if (status === row.status) return
      try { await this.$http.put('/merchant/order', { id: row.id, status }); this.$message.success('订单状态已更新'); await this.load() }
      catch (error) { await this.loadOrders() }
    },
    async deleteOrder(row) {
      try { await this.$confirm('仅删除工作台记录，已完成的历史订单信息将不再显示。', '删除订单', { type: 'warning' }); await this.$http.delete('/merchant/order/' + row.id); this.$message.success('订单已删除'); await this.load() }
      catch (error) { if (error !== 'cancel' && error !== 'close') await this.loadOrders() }
    },
    changeOrderFilter() { this.page = 1; this.loadOrders() },
    changePage(page) { this.page = page; this.loadOrders() },
    nextStatuses(status) {
      if (status === 'pending') return ['cancelled']
      if (status === 'paid') return ['confirmed', 'cancelled']
      if (status === 'confirmed') return ['completed', 'cancelled']
      return []
    },
    statusLabel(status) { return ({ pending: '待支付', paid: '已支付待确认', confirmed: '已确认', completed: '已完成', cancelled: '已取消' })[status] || status },
    statusType(status) { return ({ pending: 'warning', paid: '', confirmed: 'success', completed: 'info', cancelled: 'danger' })[status] || 'info' },
    money(value) { return Number(value || 0).toLocaleString('zh-CN', { minimumFractionDigits: 0, maximumFractionDigits: 2 }) },
    maskPhone(phone) { return phone ? String(phone).replace(/^(\d{3})\d+(\d{4})$/, '$1****$2') : '未留电话' }
  }
}
</script>

<style scoped>
.merchant-page{max-width:1440px;margin:0 auto}.hero{display:flex;justify-content:space-between;align-items:center;padding:28px 32px;border-radius:18px;color:#fff;background:linear-gradient(125deg,#123f39,#217e67 62%,#45a77f);box-shadow:0 14px 30px rgba(25,107,87,.18)}.hero h1{font-size:27px;margin:4px 0 8px}.hero p{margin:0;color:rgba(255,255,255,.78)}.eyebrow{font-size:11px;letter-spacing:2px;color:#8ce0bd}.identity{display:flex;align-items:center;gap:10px;background:rgba(255,255,255,.12);padding:14px 18px;border-radius:12px}.identity strong{font-size:20px}.empty-alert{margin-top:16px}.metric-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:16px;margin:18px 0}.metric-card{display:flex;align-items:center;gap:14px;background:#fff;border-radius:14px;padding:20px;box-shadow:0 5px 20px rgba(30,62,55,.06)}.metric-card i{width:46px;height:46px;display:grid;place-items:center;border-radius:13px;font-size:22px}.metric-card i.blue{color:#3f77ec;background:#eef4ff}.metric-card i.green{color:#1ca876;background:#e9f9f3}.metric-card i.orange{color:#f59b35;background:#fff4e8}.metric-card i.purple{color:#8565df;background:#f3efff}.metric-card span,.metric-card small{display:block;color:#88928f}.metric-card strong{display:block;font-size:23px;color:#1e332e;margin:3px 0}.process-card,.workspace{border:0;border-radius:14px;margin-bottom:18px}.process-title{font-weight:700;margin-bottom:13px}.process-flow{display:flex;align-items:center;gap:18px;color:#4d5f5a}.process-flow span{display:flex;align-items:center;gap:8px}.process-flow b{display:grid;place-items:center;width:25px;height:25px;border-radius:50%;background:#e9f7f1;color:#178460}.workspace{overflow:hidden}.hotel-profile{display:grid;grid-template-columns:300px 1fr;gap:26px;padding:8px}.hotel-profile>img{width:100%;height:230px;object-fit:cover;border-radius:13px}.section-heading,.table-toolbar{display:flex;justify-content:space-between;align-items:center}.section-heading h2,.table-toolbar h3{margin:0 0 6px}.section-heading p,.table-toolbar p{margin:0;color:#909b98}.address{color:#66736f}.description{line-height:1.75;color:#53615d}.fact-list{display:flex;gap:28px;margin:18px 0}.fact-list span{color:#88928f}.fact-list b{color:#233a34;margin-left:5px}.facilities{display:flex;gap:7px;flex-wrap:wrap}.table-toolbar{margin:4px 0 18px}.room-name{display:flex;gap:11px;align-items:center}.room-name img{width:58px;height:42px;object-fit:cover;border-radius:7px}.room-name small,.subtext{display:block;color:#919b98;margin-top:5px}.price{color:#ef7e32}.danger{color:#f56c6c}.pager{text-align:right;margin-top:18px}
@media(max-width:1100px){.metric-grid{grid-template-columns:repeat(2,1fr)}.hotel-profile{grid-template-columns:230px 1fr}.process-flow{flex-wrap:wrap}.process-flow>i{display:none}}@media(max-width:720px){.metric-grid{grid-template-columns:1fr}.hero,.section-heading,.table-toolbar{align-items:flex-start;flex-direction:column;gap:14px}.hotel-profile{grid-template-columns:1fr}.fact-list{flex-direction:column;gap:8px}}
</style>
