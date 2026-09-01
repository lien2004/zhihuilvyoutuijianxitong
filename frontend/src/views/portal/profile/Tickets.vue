<template>
  <div>
    <h3 class="card-title">门票订购</h3>
    <el-alert type="info" :closable="false" show-icon title="选择景点下单，订单保留 30 分钟，请尽快在【我的订单】中支付"
              style="margin-bottom: 14px" />

    <el-row v-loading="loading" :gutter="14">
      <el-col v-for="item in list" :key="item.attractionId" :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="ticket-card">
          <div class="ticket-name">{{ item.name }}</div>
          <div class="ticket-meta">
            <span class="price" v-if="item.ticketPrice > 0">¥{{ item.ticketPrice }} / 张</span>
            <el-tag v-else type="success" size="small">免费景点</el-tag>
            <span class="rating">⭐ {{ item.rating }}</span>
          </div>
          <el-button type="primary" size="small" style="width: 100%; margin-top: 12px"
                     :disabled="!item.ticketPrice || item.ticketPrice <= 0" @click="openOrder(item)">
            {{ item.ticketPrice > 0 ? '立即订票' : '免费无需订票' }}
          </el-button>
        </el-card>
      </el-col>
    </el-row>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
                     :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>

    <!-- 下单弹窗 -->
    <el-dialog v-model="dialogVisible" title="确认订票" width="420px">
      <el-form label-width="90px">
        <el-form-item label="景点"><span>{{ current.name }}</span></el-form-item>
        <el-form-item label="单价"><span class="price">¥{{ current.ticketPrice }}</span></el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="quantity" :min="1" :max="10" />
        </el-form-item>
        <el-form-item label="合计">
          <span class="price" style="font-size: 22px">¥{{ (current.ticketPrice * quantity).toFixed(2) }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageAttractions } from '@/api/travel'
import { createTicketOrder } from '@/api/order'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 9 })

const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref({})
const quantity = ref(1)

const load = async () => {
  loading.value = true
  try {
    const res = await pageAttractions({ ...query, sort: 'hot' })
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

const openOrder = (item) => {
  current.value = item
  quantity.value = 1
  dialogVisible.value = true
}

const submit = async () => {
  submitting.value = true
  try {
    const res = await createTicketOrder({ attractionId: current.value.attractionId, quantity: quantity.value })
    ElMessage.success(`下单成功！订单号 ${res.data.orderNo}，请在 30 分钟内支付`)
    dialogVisible.value = false
    router.push('/profile/orders')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.ticket-card {
  margin-bottom: 14px;
}
.ticket-name {
  font-weight: 600;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ticket-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.price {
  color: #f56c6c;
  font-weight: 700;
}
.rating {
  color: #e6a23c;
  font-size: 13px;
}
.pager {
  display: flex;
  justify-content: center;
  margin-top: 8px;
}
</style>
