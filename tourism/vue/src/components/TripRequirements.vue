<template>
  <el-dialog title="编辑出游需求" :visible="visible" @close="$emit('close')" width="min(720px, 94vw)" custom-class="trip-requirements-dialog">
    <div class="requirements-intro"><span>YOUR NEXT JOURNEY</span><h3>把期待告诉我们，出发更从容。</h3><p>快捷选择旅行偏好，为之后的路线规划做好准备。</p></div>
    <el-form label-position="top" class="requirements-form">
      <el-form-item label="行程名称" class="full"><el-input v-model="draft.title" maxlength="30" show-word-limit /></el-form-item>
      <el-form-item label="出发日期"><el-date-picker v-model="draft.startDate" type="date" value-format="yyyy-MM-dd" placeholder="选择日期" :clearable="false" :picker-options="dateOptions" /></el-form-item>
      <el-form-item label="旅行天数"><el-select v-model="draft.travelDays"><el-option v-for="n in 7" :key="n" :value="n" :label="n + ' 天'" /></el-select></el-form-item>
      <el-form-item label="同行人数"><el-select v-model="draft.people"><el-option v-for="n in 12" :key="n" :value="n" :label="n + ' 人'" /></el-select></el-form-item>
      <el-form-item label="同行类型"><el-select v-model="draft.companions"><el-option v-for="x in ['独自旅行','情侣出游','朋友结伴','亲子家庭','携长辈出行','同事团建']" :key="x" :value="x" /></el-select></el-form-item>
      <el-form-item label="人均预算"><el-select v-model="draft.budget"><el-option v-for="n in [500,1000,1500,2000,3000,5000,8000]" :key="n" :value="n" :label="'¥' + n + ' / 人'" /></el-select></el-form-item>
      <el-form-item label="主要交通方式"><el-select v-model="draft.transport"><el-option v-for="x in ['公共交通优先','自驾出游','网约车 / 出租车','包车出游','步行与骑行']" :key="x" :value="x" /></el-select></el-form-item>
      <el-form-item label="旅行节奏"><el-select v-model="draft.pace"><el-option v-for="x in ['轻松慢游 · 每天 2–3 站','适中充实 · 每天 3–4 站','尽兴探索 · 每天 4–5 站']" :key="x" :value="x" /></el-select></el-form-item>
      <el-form-item label="住宿偏好"><el-select v-model="draft.stay"><el-option v-for="x in ['市中心 · 出行方便','江景酒店 · 景观优先','特色民宿 · 在地体验','经济实惠 · 预算优先']" :key="x" :value="x" /></el-select></el-form-item>
      <el-form-item label="感兴趣的体验（多选）" class="full"><el-select v-model="draft.interests" multiple placeholder="选择你喜欢的旅行体验"><el-option v-for="x in ['山水风光','竹筏游船','地方美食','摄影打卡','人文古镇','户外徒步','亲子体验','夜景漫步']" :key="x" :value="x" /></el-select></el-form-item>
      <el-form-item label="需要照顾的事项（可选）" class="full"><el-select v-model="draft.needs" multiple placeholder="如少走路、避免早起"><el-option v-for="x in ['少走路','避免爬山','不安排早起','午间休息','适合儿童','轮椅通行','素食选择']" :key="x" :value="x" /></el-select></el-form-item>
    </el-form>
    <div class="requirements-note"><i class="el-icon-info" /> 保存后更新需求摘要；当前演示行程不会自动重排，后续由规划服务生成新方案。</div>
    <span slot="footer"><el-button @click="$emit('close')">取消</el-button><el-button type="primary" @click="save">保存出游需求</el-button></span>
  </el-dialog>
</template>
<script>
export default {
  props: { visible: Boolean, value: { type: Object, required: true } },
  data() { return { draft: {}, dateOptions: { disabledDate(date) { const today = new Date(); today.setHours(0,0,0,0); return date.getTime() < today.getTime() } } } },
  watch: { visible: { immediate: true, handler(value) { if (value) this.draft = JSON.parse(JSON.stringify(this.value)) } } },
  methods: { save() { const d = this.draft; const today = new Date(); today.setHours(0,0,0,0); if (!d.title || !d.title.trim() || !d.startDate || new Date(d.startDate + 'T00:00:00').getTime() < today.getTime() || !d.budget) { this.$message.warning('请填写行程名称、有效出发日期和预算'); return } this.$emit('save', { ...d, title: d.title.trim() }) } }
}
</script>
<style scoped>
.requirements-intro{padding:0 0 22px;border-bottom:1px solid #e8ede4;margin-bottom:22px}.requirements-intro span{font-size:10px;letter-spacing:2px;color:#b59b60}.requirements-intro h3{font-size:22px;color:#174f43;margin:9px 0}.requirements-intro p{font-size:12px;color:#8c9789}.requirements-form{display:grid;grid-template-columns:1fr 1fr;gap:0 22px}.requirements-form .full{grid-column:1/-1}.requirements-form .el-select,.requirements-form .el-date-editor{width:100%}.requirements-note{background:#f7f4e9;border-radius:6px;color:#8b805d;padding:13px;font-size:12px;line-height:1.8}@media(max-width:550px){.requirements-form{grid-template-columns:1fr}.requirements-intro h3{font-size:18px}}
</style>
<style>
.trip-requirements-dialog{border-radius:12px}.trip-requirements-dialog .el-dialog__body{padding-top:12px;max-height:70vh;overflow:auto}.trip-requirements-dialog .el-dialog__title{color:#174f43}.trip-requirements-dialog .el-button--primary{background:#174f43;border-color:#174f43}.trip-requirements-dialog .el-form-item__label{line-height:24px;padding-bottom:7px;color:#546654}
</style>
