<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="预订号/联系人" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px" @change="search">
            <el-option label="待支付" :value="0" />
            <el-option label="已确认" :value="1" />
            <el-option label="已取消" :value="2" />
            <el-option label="已完成" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="bookingNo" label="预订号" width="190" />
        <el-table-column prop="username" label="用户" width="100" />
        <el-table-column prop="hotelName" label="酒店" min-width="160" show-overflow-tooltip />
        <el-table-column label="房型/间数" width="120">
          <template #default="{ row }">{{ row.roomType }} × {{ row.rooms }}</template>
        </el-table-column>
        <el-table-column label="入住 → 离店" width="200">
          <template #default="{ row }">{{ row.checkinDate }} → {{ row.checkoutDate }}（{{ row.nights }}晚）</template>
        </el-table-column>
        <el-table-column prop="contactName" label="联系人" width="90" />
        <el-table-column label="金额" width="100">
          <template #default="{ row }">¥{{ row.totalAmount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType[row.status]">{{ statusName[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" text type="success" size="small" @click="confirmB(row)">确认</el-button>
            <el-button v-if="row.status === 1" text type="primary" size="small" @click="finish(row)">完成</el-button>
            <el-button v-if="row.status === 0 || row.status === 1" text type="warning" size="small" @click="cancelB(row)">取消</el-button>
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
import { adminBookings, adminChangeBookingStatus } from '@/api/order'

const statusName = { 0: '待支付', 1: '已确认', 2: '已取消', 3: '已完成' }
const statusType = { 0: 'warning', 1: 'success', 2: 'info', 3: 'primary' }

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '', status: null })

const load = async () => {
  loading.value = true
  try {
    const res = await adminBookings(query)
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
      await adminChangeBookingStatus(row.bookingId, status)
      ElMessage.success('操作成功')
      load()
    })
    .catch(() => {})
}

const confirmB = (row) => changeStatus(row, 1, `确认为用户 ${row.username} 安排房间？`)
const finish = (row) => changeStatus(row, 3, `确认预订 ${row.bookingNo} 已完成（退房结束）？`)
const cancelB = (row) => changeStatus(row, 2, `确定取消预订 ${row.bookingNo} 吗？`)

onMounted(load)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
