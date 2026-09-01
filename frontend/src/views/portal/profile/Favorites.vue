<template>
  <div>
    <h3 class="card-title">我的收藏</h3>
    <el-tabs v-model="activeType" @tab-change="search">
      <el-tab-pane label="全部" name="" />
      <el-tab-pane label="景点" name="attraction" />
      <el-tab-pane label="酒店" name="hotel" />
      <el-tab-pane label="餐饮" name="restaurant" />
      <el-tab-pane label="路线" name="route" />
    </el-tabs>

    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column label="类型" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="typeTag[row.itemType]" effect="plain">{{ typeName[row.itemType] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="itemName" label="名称" min-width="220" />
      <el-table-column prop="createTime" label="收藏时间" width="170" />
      <el-table-column label="操作" width="150">
        <template #default="{ row }">
          <el-button text type="primary" size="small" @click="goDetail(row)">查看</el-button>
          <el-button text type="danger" size="small" @click="cancel(row)">取消收藏</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
                     :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { myFavorites, toggleFavorite } from '@/api/user'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const activeType = ref('')
const query = reactive({ page: 1, size: 10 })

const typeName = { attraction: '景点', hotel: '酒店', restaurant: '餐饮', route: '路线', note: '游记' }
const typeTag = { attraction: 'success', hotel: 'warning', restaurant: 'danger', route: 'primary', note: 'info' }

const detailPath = {
  attraction: (id) => `/attractions/${id}`,
  hotel: (id) => `/hotels/${id}`,
  restaurant: (id) => `/restaurants/${id}`,
  route: (id) => `/routes/${id}`,
}

const load = async () => {
  loading.value = true
  try {
    const res = await myFavorites({ ...query, itemType: activeType.value || undefined })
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

const goDetail = (row) => {
  const path = detailPath[row.itemType]
  if (path) router.push(path(row.itemId))
}

const cancel = async (row) => {
  await toggleFavorite(row.itemType, row.itemId)
  ElMessage.success('已取消收藏')
  load()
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
