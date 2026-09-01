<template>
  <div>
    <h3 class="card-title">我的预订</h3>
    <el-tabs v-model="statusFilter" @tab-change="search">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="待支付" name="0" />
      <el-tab-pane label="已确认" name="1" />
      <el-tab-pane label="已完成" name="3" />
      <el-tab-pane label="已取消" name="2" />
    </el-tabs>

    <div v-loading="loading" style="min-height: 120px">
      <el-card v-for="b in list" :key="b.bookingId" shadow="never" class="order-card">
        <div class="order-head">
          <span class="order-no">预订号：{{ b.bookingNo }}</span>
          <el-tag size="small" :type="statusType[b.status]">{{ statusName[b.status] }}</el-tag>
        </div>
        <div class="booking-body">
          <div>
            <div class="hotel-line">🏨 {{ b.hotelName }}（{{ b.roomType }} × {{ b.rooms }}间）</div>
            <div class="date-line">
              {{ b.checkinDate }} 入住 → {{ b.checkoutDate }} 离店 · 共 {{ b.nights }} 晚
            </div>
            <div class="date-line">联系人：{{ b.contactName || '-' }} {{ b.contactPhone || '' }}</div>
          </div>
          <div class="ops">
            <div class="total">¥<span class="price">{{ b.totalAmount }}</span>
              <small>（¥{{ b.unitPrice }}/晚）</small></div>
            <template v-if="b.status === 0">
              <el-button type="primary" size="small" @click="pay(b)">立即支付</el-button>
              <el-button size="small" @click="cancel(b)">取消预订</el-button>
            </template>
            <el-button v-else-if="b.status === 1" size="small" @click="cancel(b)">取消预订</el-button>
          </div>
        </div>
      </el-card>
      <el-empty v-if="!loading && list.length === 0" description="暂无预订，去酒店详情页预订吧" />
    </div>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
                     :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cancelBooking, myBookings, payBooking } from '@/api/order'

const statusName = { 0: '待支付', 1: '已确认', 2: '已取消', 3: '已完成' }
const statusType = { 0: 'warning', 1: 'success', 2: 'info', 3: 'primary' }

const loading = ref(false)
const list = ref([])
const total = ref(0)
const statusFilter = ref('all')
const query = reactive({ page: 1, size: 10 })

const load = async () => {
  loading.value = true
  try {
    const params = { ...query }
    if (statusFilter.value !== 'all') params.status = Number(statusFilter.value)
    const res = await myBookings(params)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

const search = () => {
  query.page = 1
  load()
}

const pay = (b) => {
  ElMessageBox.confirm(`确认支付预订 ${b.bookingNo}（¥${b.totalAmount}）？本系统为模拟支付，不产生真实扣款。`,
    '模拟支付', { type: 'info', confirmButtonText: '确认支付' })
    .then(async () => {
      await payBooking(b.bookingId)
      ElMessage.success('支付成功，预订已确认')
      load()
    })
    .catch(() => {})
}

const cancel = (b) => {
  ElMessageBox.confirm('确定取消该预订吗？', '提示', { type: 'warning' })
    .then(async () => {
      await cancelBooking(b.bookingId)
      ElMessage.success('预订已取消')
      load()
    })
    .catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.order-card {
  margin-bottom: 14px;
}
.order-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.order-no {
  color: #909399;
  font-size: 13px;
}
.booking-body {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}
.hotel-line {
  font-weight: 600;
  margin-bottom: 6px;
}
.date-line {
  color: #909399;
  font-size: 13px;
  margin-top: 4px;
}
.ops {
  text-align: right;
  display: flex;
  align-items: center;
  gap: 12px;
}
.price {
  color: #f56c6c;
  font-weight: 700;
  font-size: 18px;
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 8px;
}
</style>
