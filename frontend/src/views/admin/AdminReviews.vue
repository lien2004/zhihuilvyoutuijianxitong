<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="对象类型">
          <el-select v-model="query.itemType" placeholder="全部" clearable style="width: 130px" @change="search">
            <el-option label="景点" value="attraction" />
            <el-option label="酒店" value="hotel" />
            <el-option label="餐饮" value="restaurant" />
            <el-option label="路线" value="route" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 130px" @change="search">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已拒绝" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="reviewId" label="ID" width="70" />
        <el-table-column prop="username" label="用户" width="120" />
        <el-table-column label="对象" width="110">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ typeName[row.itemType] }} #{{ row.itemId }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="评分" width="140">
          <template #default="{ row }">
            <el-rate :model-value="Number(row.rating)" disabled allow-half size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="220" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType[row.status]">{{ statusName[row.status] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status !== 1" text type="success" size="small" @click="audit(row, 1)">通过</el-button>
            <el-button v-if="row.status !== 2" text type="warning" size="small" @click="audit(row, 2)">拒绝</el-button>
            <el-button text type="danger" size="small" @click="remove(row)">删除</el-button>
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
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'

const typeName = { attraction: '景点', hotel: '酒店', restaurant: '餐饮', route: '路线' }
const statusName = { 0: '待审核', 1: '已通过', 2: '已拒绝' }
const statusType = { 0: 'warning', 1: 'success', 2: 'danger' }

// 评价接口结构特殊，这里手工实现分页/审核
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, itemType: null, status: null })

const load = async () => {
  loading.value = true
  try {
    const res = await request.get('/admin/reviews/page', { params: query })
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

const audit = async (row, status) => {
  await request.put(`/admin/reviews/${row.reviewId}/status/${status}`)
  ElMessage.success(status === 1 ? '已通过' : '已拒绝')
  load()
}

const remove = (row) => {
  ElMessageBox.confirm('确定删除该评价吗？', '提示', { type: 'warning' })
    .then(async () => {
      await request.delete(`/admin/reviews/${row.reviewId}`)
      ElMessage.success('已删除')
      load()
    })
    .catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
