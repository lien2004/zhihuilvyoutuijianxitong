<template>
  <div class="page-container">
    <el-card shadow="never" class="filter-card">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="餐厅名称" clearable @keyup.enter="load" @clear="load" />
        </el-form-item>
        <el-form-item label="目的地">
          <el-select v-model="query.destinationId" placeholder="全部" clearable style="width: 140px" @change="load">
            <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜系">
          <el-select v-model="query.categoryId" placeholder="全部" clearable style="width: 130px" @change="load">
            <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.categoryId" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-select v-model="query.sort" style="width: 150px" @change="load">
            <el-option label="按评分" value="rating" />
            <el-option label="人均从低到高" value="priceAsc" />
            <el-option label="人均从高到低" value="priceDesc" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row v-loading="loading" :gutter="16" style="margin-top: 16px; min-height: 200px">
      <el-col v-for="item in list" :key="item.restaurantId" :xs="24" :sm="12" :lg="8">
        <el-card shadow="hover" class="hotel-card" @click="$router.push(`/restaurants/${item.restaurantId}`)">
          <div class="hotel-body">
            <el-image :src="item.imageUrl" fit="cover" class="hotel-img">
              <template #error>
                <div class="img-placeholder"><el-icon :size="26"><Food /></el-icon></div>
              </template>
            </el-image>
            <div class="hotel-info">
              <div class="hotel-name">{{ item.name }}</div>
              <el-tag size="small" type="success" effect="plain">{{ catName(item.categoryId) }}</el-tag>
              <div class="hotel-addr">{{ item.address }}</div>
              <div class="hotel-meta">
                <span class="price">¥{{ item.avgPrice }}<small> /人</small></span>
                <span class="rating">⭐ {{ item.rating }}</span>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col v-if="!loading && list.length === 0" :span="24">
        <el-empty description="没有找到符合条件的餐厅" />
      </el-col>
    </el-row>

    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
                     :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { listCategories, listDestinations, pageRestaurants } from '@/api/travel'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const destinations = ref([])
const categories = ref([])

const query = reactive({ page: 1, size: 9, keyword: '', destinationId: null, categoryId: null, sort: 'rating' })

const catName = (id) => categories.value.find((c) => c.categoryId === id)?.name || '餐厅'

const load = async () => {
  loading.value = true
  try {
    const res = await pageRestaurants(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  load()
  const [d, c] = await Promise.all([listDestinations(), listCategories('restaurant')])
  destinations.value = d.data
  categories.value = c.data
})
</script>

<style scoped>
.filter-card :deep(.el-form-item) {
  margin-bottom: 0;
}
.hotel-card {
  margin-bottom: 16px;
  cursor: pointer;
}
.hotel-body {
  display: flex;
  gap: 14px;
}
.hotel-img {
  width: 120px;
  height: 100px;
  border-radius: 6px;
  flex-shrink: 0;
}
.img-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f6;
  color: #b0b6bf;
  border-radius: 6px;
}
.hotel-info {
  flex: 1;
  min-width: 0;
}
.hotel-name {
  font-weight: 600;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.hotel-addr {
  color: #909399;
  font-size: 12px;
  margin: 6px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.hotel-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.price {
  color: #f56c6c;
  font-weight: 700;
  font-size: 17px;
}
.price small {
  font-size: 12px;
  font-weight: 400;
  color: #909399;
}
.rating {
  color: #e6a23c;
}
.pager {
  display: flex;
  justify-content: center;
  margin: 8px 0 20px;
}
</style>
