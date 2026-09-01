<template>
  <div>
    <h3 class="card-title">我的订单</h3>
    <el-tabs v-model="statusFilter" @tab-change="search">
      <el-tab-pane label="全部" name="all" />
      <el-tab-pane label="待支付" name="0" />
      <el-tab-pane label="已支付" name="1" />
      <el-tab-pane label="已完成" name="3" />
      <el-tab-pane label="已取消" name="2" />
    </el-tabs>

    <div v-loading="loading" style="min-height: 120px">
      <el-card v-for="order in list" :key="order.orderId" shadow="never" class="order-card">
        <div class="order-head">
          <span class="order-no">订单号：{{ order.orderNo }}</span>
          <el-tag size="small" :type="statusType[order.status]">{{ statusName[order.status] }}</el-tag>
        </div>
        <div v-for="item in order.items" :key="item.detailId" class="order-item">
          <span>🎫 {{ item.itemName }} × {{ item.quantity }}</span>
          <span class="price">¥{{ item.subtotal }}</span>
        </div>
        <div class="order-foot">
          <div class="order-time">
            <span>下单时间：{{ order.createTime }}</span>
            <span v-if="order.status === 0" class="expire">支付截止：{{ order.expireTime }}（超时自动取消）</span>
            <span v-if="order.payTime">支付时间：{{ order.payTime }}</span>
          </div>
          <div class="order-ops">
            <span class="total">合计：<span class="price">¥{{ order.totalAmount }}</span></span>
            <template v-if="order.status === 0">
              <el-button type="primary" size="small" @click="pay(order)">立即支付</el-button>
              <el-button size="small" @click="cancel(order)">取消订单</el-button>
            </template>
          </div>
        </div>
      </el-card>
      <el-empty v-if="!loading && list.length === 0" description="暂无订单，去【门票订购】下一单吧" />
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
import { cancelOrder, myOrders, payOrder } from '@/api/order'

const statusName = { 0: '待支付', 1: '已支付', 2: '已取消', 3: '已完成' }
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
    const res = await myOrders(params)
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

const pay = (order) => {
  ElMessageBox.confirm(`确认支付订单 ${order.orderNo}（¥${order.totalAmount}）？本系统为模拟支付，不产生真实扣款。`,
    '模拟支付', { type: 'info', confirmButtonText: '确认支付' })
    .then(async () => {
      await payOrder(order.orderId)
      ElMessage.success('支付成功')
      load()
    })
    .catch(() => {})
}

const cancel = (order) => {
  ElMessageBox.confirm('确定取消该订单吗？', '提示', { type: 'warning' })
    .then(async () => {
      await cancelOrder(order.orderId)
      ElMessage.success('订单已取消')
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
.order-item {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
  font-size: 14px;
}
.order-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
  flex-wrap: wrap;
  gap: 8px;
}
.order-time {
  display: flex;
  gap: 16px;
  color: #c0c4cc;
  font-size: 12px;
  flex-wrap: wrap;
}
.expire {
  color: #e6a23c;
}
.order-ops {
  display: flex;
  align-items: center;
  gap: 12px;
}
.total {
  font-size: 13px;
}
.price {
  color: #f56c6c;
  font-weight: 700;
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 8px;
}
</style>
