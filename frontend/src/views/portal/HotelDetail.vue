<template>
  <div class="page-container" v-loading="loading">
    <el-breadcrumb style="margin-bottom: 16px">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/hotels' }">酒店信息</el-breadcrumb-item>
      <el-breadcrumb-item>{{ detail.name }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card shadow="never" v-if="detail.hotelId">
      <div class="detail">
        <el-image :src="detail.imageUrl" fit="cover" class="detail-img">
          <template #error>
            <div class="img-placeholder"><el-icon :size="36"><OfficeBuilding /></el-icon></div>
          </template>
        </el-image>
        <div class="detail-info">
          <h2 style="margin: 0 0 12px">{{ detail.name }}</h2>
          <div class="info-row">
            <span class="rating">⭐ {{ detail.rating }} 分</span>
            <el-tag type="warning" effect="plain" size="small">{{ starName }}</el-tag>
            <el-tag v-if="nearSpot" type="success" effect="plain" size="small">📍 近{{ nearSpot }}</el-tag>
          </div>
          <div class="info-row"><el-icon><Location /></el-icon>{{ detail.address || '暂无地址' }}</div>
          <div class="info-row"><el-icon><Iphone /></el-icon>{{ detail.phone || '暂无电话' }}</div>
          <div class="info-row price-line">¥<span class="price">{{ detail.price }}</span><small> 起/晚</small></div>
          <div class="actions">
            <FavoriteButton item-type="hotel" :item-id="detail.hotelId" />
            <el-button type="primary" @click="book">立即预订</el-button>
          </div>
        </div>
      </div>

      <el-divider />
      <h3 class="card-title">酒店介绍</h3>
      <p class="desc">{{ detail.description || '暂无介绍' }}</p>
      <div class="detail-tags" v-if="tagList.length">
        <el-tag v-for="t in tagList" :key="t" effect="plain" round size="small">{{ t }}</el-tag>
      </div>

      <el-divider />

      <!-- 酒店附近特色美食 -->
      <template v-if="nearbyFoods.length">
        <h3 class="card-title">🍜 酒店附近特色美食</h3>
        <div class="food-list">
          <div v-for="f in nearbyFoods" :key="f.restaurantId" class="food-item"
               @click="$router.push(`/restaurants/${f.restaurantId}`)">
            <el-image :src="f.imageUrl" fit="cover" class="food-img">
              <template #error>
                <div class="img-placeholder food-placeholder"><el-icon :size="22"><Food /></el-icon></div>
              </template>
            </el-image>
            <div class="food-info">
              <div class="food-name">{{ f.name }}</div>
              <div class="food-meta">
                <el-tag size="small" type="success" effect="plain">{{ f.categoryName || '美食' }}</el-tag>
                <span v-if="f.rating">⭐ {{ f.rating }}</span>
                <span v-if="f.distance != null">距酒店 {{ f.distance }} km</span>
              </div>
              <div class="food-addr" :title="f.address">{{ f.address || '暂无地址' }}</div>
            </div>
            <div class="food-right">¥<span>{{ f.avgPrice }}</span><small>/人</small></div>
          </div>
        </div>
        <el-divider />
      </template>

      <ReviewsSection item-type="hotel" :item-id="detail.hotelId" />
    </el-card>

    <!-- 预订弹窗 -->
    <el-dialog v-model="bookVisible" title="预订酒店" width="480px">
      <el-form label-width="90px">
        <el-form-item label="酒店"><span>{{ detail.name }}</span></el-form-item>
        <el-form-item label="房型">
          <el-select v-model="bookForm.roomType" style="width: 100%">
            <el-option v-for="r in ['标准间', '大床房', '双床房', '家庭房', '海景房']" :key="r" :label="r" :value="r" />
          </el-select>
        </el-form-item>
        <el-form-item label="入住日期" required>
          <el-date-picker v-model="bookForm.checkinDate" type="date" value-format="YYYY-MM-DD"
                          :disabled-date="(d) => d.getTime() < Date.now() - 86400000" style="width: 100%" />
        </el-form-item>
        <el-form-item label="退房日期" required>
          <el-date-picker v-model="bookForm.checkoutDate" type="date" value-format="YYYY-MM-DD"
                          :disabled-date="(d) => bookForm.checkinDate && d.getTime() <= new Date(bookForm.checkinDate).getTime()"
                          style="width: 100%" />
        </el-form-item>
        <el-form-item label="房间数">
          <el-input-number v-model="bookForm.rooms" :min="1" :max="5" />
        </el-form-item>
        <el-form-item label="联系人"><el-input v-model="bookForm.contactName" placeholder="入住人姓名" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="bookForm.contactPhone" placeholder="联系电话" /></el-form-item>
        <el-form-item label="预估">
          <span class="price" style="font-size: 22px">¥{{ estimated }}</span>
          <span v-if="nights > 0" style="color:#909399;font-size:13px;margin-left:6px">
            （¥{{ detail.price }}/晚 × {{ nights }}晚 × {{ bookForm.rooms }}间）
          </span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bookVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitBooking">提交预订</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getHotel, listCategories, getNearbyRestaurantsByHotel } from '@/api/travel'
import { createBooking } from '@/api/order'
import { useUserStore } from '@/stores/user'
import { parseTags } from '@/utils/format'
import FavoriteButton from '@/components/FavoriteButton.vue'
import ReviewsSection from '@/components/ReviewsSection.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const detail = ref({})
const hotelCats = ref([])
const nearbyFoods = ref([])

const starName = computed(() =>
  hotelCats.value.find((c) => c.categoryId === detail.value.categoryId)?.name || '酒店')
const tagList = computed(() => parseTags(detail.value.tags))
const nearSpot = computed(() => {
  const t = tagList.value.find((tag) => tag.startsWith('近'))
  return t ? t.slice(1) : ''
})

const bookVisible = ref(false)
const submitting = ref(false)
const bookForm = reactive({
  roomType: '标准间',
  checkinDate: '',
  checkoutDate: '',
  rooms: 1,
  contactName: '',
  contactPhone: '',
})

const nights = computed(() => {
  if (!bookForm.checkinDate || !bookForm.checkoutDate) return 0
  return Math.round((new Date(bookForm.checkoutDate) - new Date(bookForm.checkinDate)) / 86400000)
})
const estimated = computed(() =>
  nights.value > 0 ? (detail.value.price * nights.value * bookForm.rooms).toFixed(2) : '--')

const book = () => {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  bookVisible.value = true
}

const submitBooking = async () => {
  if (!bookForm.checkinDate || !bookForm.checkoutDate) {
    ElMessage.warning('请选择入住和退房日期')
    return
  }
  submitting.value = true
  try {
    const res = await createBooking({
      hotelId: detail.value.hotelId,
      ...bookForm,
      checkinDate: bookForm.checkinDate,
      checkoutDate: bookForm.checkoutDate,
    })
    ElMessage.success(`预订成功！预订号 ${res.data.bookingNo}，共 ${res.data.nights} 晚，请在【我的预订】中支付`)
    bookVisible.value = false
    router.push('/profile/bookings')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getHotel(route.params.id)
    detail.value = res.data || {}
    getNearbyRestaurantsByHotel(route.params.id, 6)
      .then((r) => (nearbyFoods.value = r.data || []))
      .catch(() => {})
  } finally {
    loading.value = false
  }
  listCategories('hotel').then((r) => (hotelCats.value = r.data || []))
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
  margin-right: 12px;
}
.price-line {
  font-size: 16px;
  color: #f56c6c;
}
.price {
  font-size: 26px;
  font-weight: 700;
}
.price-line small {
  color: #909399;
  font-size: 12px;
}
.actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
}
.desc {
  color: #606266;
  line-height: 1.9;
  font-size: 14px;
  margin: 0;
}
.detail-tags {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.food-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.food-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px;
  border: 1px solid #edf0f5;
  border-radius: 10px;
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s;
}
.food-item:hover {
  border-color: rgba(103, 194, 58, 0.45);
  box-shadow: 0 6px 18px rgba(103, 194, 58, 0.1);
}
.food-img {
  width: 96px;
  height: 72px;
  border-radius: 8px;
  flex-shrink: 0;
}
.food-placeholder {
  height: 72px;
}
.food-info {
  flex: 1;
  min-width: 0;
}
.food-name {
  font-weight: 600;
  margin-bottom: 5px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.food-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: #909399;
  margin-bottom: 5px;
}
.food-addr {
  font-size: 12px;
  color: #a8abb2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.food-right {
  color: #f56c6c;
  font-size: 14px;
  flex-shrink: 0;
}
.food-right span {
  font-size: 20px;
  font-weight: 700;
}
.food-right small {
  color: #909399;
  font-size: 12px;
}
</style>
