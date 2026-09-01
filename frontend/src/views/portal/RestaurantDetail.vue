<template>
  <div class="page-container" v-loading="loading">
    <el-breadcrumb style="margin-bottom: 16px">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/restaurants' }">餐饮美食</el-breadcrumb-item>
      <el-breadcrumb-item>{{ detail.name }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card shadow="never" v-if="detail.restaurantId">
      <div class="detail">
        <el-image :src="detail.imageUrl" fit="cover" class="detail-img">
          <template #error>
            <div class="img-placeholder"><el-icon :size="36"><Food /></el-icon></div>
          </template>
        </el-image>
        <div class="detail-info">
          <h2 style="margin: 0 0 12px">{{ detail.name }}</h2>
          <div class="info-row"><span class="rating">⭐ {{ detail.rating }} 分</span></div>
          <div class="info-row"><el-icon><Location /></el-icon>{{ detail.address || '暂无地址' }}</div>
          <div class="info-row"><el-icon><Iphone /></el-icon>{{ detail.phone || '暂无电话' }}</div>
          <div class="info-row price-line">人均 ¥<span class="price">{{ detail.avgPrice }}</span></div>
          <div class="actions">
            <FavoriteButton item-type="restaurant" :item-id="detail.restaurantId" />
          </div>
        </div>
      </div>

      <el-divider />
      <h3 class="card-title">餐厅介绍</h3>
      <p class="desc">{{ detail.description || '暂无介绍' }}</p>

      <el-divider />
      <ReviewsSection item-type="restaurant" :item-id="detail.restaurantId" />
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getRestaurant } from '@/api/travel'
import FavoriteButton from '@/components/FavoriteButton.vue'
import ReviewsSection from '@/components/ReviewsSection.vue'

const route = useRoute()
const loading = ref(false)
const detail = ref({})

onMounted(async () => {
  loading.value = true
  try {
    const res = await getRestaurant(route.params.id)
    detail.value = res.data || {}
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.detail {
  display: flex;
  gap: 24px;
  flex-wrap: wrap;
}
.detail-img {
  width: 420px;
  max-width: 100%;
  height: 280px;
  border-radius: 8px;
}
.img-placeholder {
  width: 100%;
  height: 280px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f6;
  border-radius: 8px;
  color: #b0b6bf;
}
.detail-info {
  flex: 1;
  min-width: 260px;
}
.info-row {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #606266;
  font-size: 14px;
  margin-bottom: 10px;
}
.rating {
  color: #e6a23c;
  font-weight: 600;
}
.price-line {
  font-size: 16px;
  color: #f56c6c;
}
.price {
  font-size: 26px;
  font-weight: 700;
}
.actions {
  margin-top: 16px;
}
.desc {
  color: #606266;
  line-height: 1.9;
  font-size: 14px;
  margin: 0;
}
</style>
