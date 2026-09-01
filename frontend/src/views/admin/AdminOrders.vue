<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="订单号">
          <el-input v-model="query.keyword" placeholder="订单号" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px" @change="search">
            <el-option label="待支付" :value="0" />
            <el-option label="已支付" :value="1" />
            <el-option label="已取消" :value="2" />
            <el-option label="已完成" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column label="门票明细" min-width="220">
          <template #default="{ row }">
            <div v-for="item in row.items" :key="item.detailId">
              🎫 {{ item.itemName }} × {{ item.quantity }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="金额" width="100">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType[row.status]">{{ statusName[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="160" />
        <el-table-column prop="payTime" label="支付时间" width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 1" text type="success" size="small" @click="complete(row)">完成</el-button>
            <el-button v-if="row.status === 0" text type="warning" size="small" @click="cancel(row)">取消</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminChangeOrderStatus, adminOrders } from '@/api/order'

const statusName = { 0: '待支付', 1: '已支付', 2: '已取消', 3: '已完成' }
const statusType = { 0: 'warning', 1: 'success', 2: 'info', 3: 'primary' }

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: null })

const load = async () => {
  loading.value = true
  try {
    const res = await adminOrders(query)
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

const changeStatus = (row, status, tip) => {
  ElMessageBox.confirm(tip, '提示', { type: 'warning' })
    .then(async () => {
      await adminChangeOrderStatus(row.orderId, status)
      ElMessage.success('操作成功')
      load()
    })
    .catch(() => {})
}

const complete = (row) => changeStatus(row, 3, `确认订单 ${row.orderNo} 已完成（核销/出行结束）？`)
const cancel = (row) => changeStatus(row, 2, `确定取消订单 ${row.orderNo} 吗？`)

onMounted(load)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
