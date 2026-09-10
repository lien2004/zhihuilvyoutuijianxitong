<template>
  <div class="detail-page" v-loading="loading">
    <!-- 顶部大图 Hero -->
    <div class="hero" :style="heroBg">
      <div class="hero-mask"></div>
      <div class="hero-content page-container">
        <el-breadcrumb separator="/" class="crumbs">
          <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item :to="{ path: '/attractions' }">景点列表</el-breadcrumb-item>
          <el-breadcrumb-item>{{ detail.name }}</el-breadcrumb-item>
        </el-breadcrumb>
        <h1 class="hero-title">{{ detail.name }}</h1>
        <div class="hero-meta">
          <span v-if="detail.address">📍 {{ detail.address }}</span>
          <span v-if="destName">🏘️ {{ destName }}</span>
          <span v-if="catName">🔖 {{ catName }}</span>
          <span class="hero-rating">
            <template v-if="detail.rating">⭐ {{ detail.rating }}</template>
            <template v-else>暂无评分</template>
            （{{ totalReviews }} 条评价）
          </span>
        </div>
        <div class="hero-actions">
          <el-button round type="primary" @click="submitWant">
            <el-icon><StarFilled v-if="stats.wanted" /><Star v-else /></el-icon>&nbsp;
            {{ stats.wanted ? '已想去' : '想去' }} · {{ stats.wantCount }}
          </el-button>
          <el-button round class="fav-btn"><FavoriteButton item-type="attraction" :item-id="detail.attractionId" /></el-button>
          <el-button round plain class="share-btn" @click="share">
            <el-icon><Share /></el-icon>&nbsp;分享
          </el-button>
        </div>
      </div>
    </div>

    <div class="page-container detail-body">
      <el-row :gutter="18">
        <!-- 左列 -->
        <el-col :xs="24" :md="17">
          <el-card shadow="never" class="block-card">
            <template #header><b>📖 景点介绍</b></template>
            <p class="desc">{{ detail.description || '暂无介绍' }}</p>
            <div class="tags" v-if="tags.length">
              <el-tag v-for="t in tags" :key="t" effect="plain" round>{{ t }}</el-tag>
            </div>
          </el-card>

          <!-- 天气信息 -->
          <el-card shadow="never" class="block-card" v-if="weather">
            <template #header><b>🌤️ 天气信息</b></template>
            <div class="weather">
              <div class="weather-main">
                <div class="temp">{{ weather.temperature }}°C</div>
                <div class="weather-text">{{ weather.weatherIcon }} {{ weather.weatherText }}</div>
                <div class="weather-area" v-if="weather.city">{{ weather.province }} {{ weather.city }}</div>
              </div>
              <div class="weather-grid">
                <div class="w-item"><span class="w-label">湿度</span><b>{{ weather.humidity }}%</b></div>
                <div class="w-item"><span class="w-label">风向</span><b>{{ weather.windDirection }}</b></div>
                <div class="w-item"><span class="w-label">风力</span><b>{{ weather.windPower }} 级</b></div>
                <div class="w-item"><span class="w-label">数据来源</span><b>高德地图</b></div>
              </div>
              <div class="weather-update">更新时间：{{ weather.updateTime }}</div>
            </div>
          </el-card>
          <el-card shadow="never" class="block-card" v-else-if="weatherLoaded">
            <template #header><b>🌤️ 天气信息</b></template>
            <el-empty :image-size="60" description="该景点暂无坐标信息，无法查询天气" />
          </el-card>

          <!-- 附近酒店 -->
          <el-card shadow="never" class="block-card" v-if="nearbyHotels.length">
            <template #header>
              <div class="nearby-header">
                <b>🏨 附近酒店推荐</b>
                <el-button text type="primary" @click="$router.push('/hotels')">
                  更多酒店 <el-icon><ArrowRight /></el-icon>
                </el-button>
              </div>
            </template>
            <div class="nearby-list">
              <div v-for="h in nearbyHotels" :key="h.hotelId" class="nearby-hotel"
                   @click="$router.push(`/hotels/${h.hotelId}`)">
                <el-image :src="h.imageUrl" fit="cover" class="nearby-img">
                  <template #error>
                    <div class="nearby-img-fallback"><el-icon :size="24"><OfficeBuilding /></el-icon></div>
                  </template>
                </el-image>
                <div class="nearby-info">
                  <div class="nearby-name" :title="h.name">{{ h.name }}</div>
                  <div class="nearby-meta">
                    <el-tag size="small" type="warning" effect="plain">{{ h.categoryName || '酒店' }}</el-tag>
                    <span class="nearby-rating" v-if="h.rating">⭐ {{ h.rating }}</span>
                    <span class="nearby-dist" v-if="h.distance != null">距景点 {{ h.distance }} km</span>
                  </div>
                  <div class="nearby-addr" :title="h.address">{{ h.address || destName }}</div>
                </div>
                <div class="nearby-right">
                  <div class="nearby-price">¥<span>{{ h.price }}</span><small>/晚起</small></div>
                  <el-button type="primary" size="small" round @click.stop="$router.push(`/hotels/${h.hotelId}`)">
                    立即预订
                  </el-button>
                </div>
              </div>
            </div>
          </el-card>

          <!-- 附近特色美食 -->
          <el-card shadow="never" class="block-card" v-if="nearbyFoods.length">
            <template #header>
              <div class="nearby-header">
                <b>🍜 附近特色美食</b>
                <el-button text type="primary" @click="$router.push('/restaurants')">
                  更多美食 <el-icon><ArrowRight /></el-icon>
                </el-button>
              </div>
            </template>
            <div class="nearby-list">
              <div v-for="f in nearbyFoods" :key="f.restaurantId" class="nearby-hotel"
                   @click="$router.push(`/restaurants/${f.restaurantId}`)">
                <el-image :src="f.imageUrl" fit="cover" class="nearby-img">
                  <template #error>
                    <div class="nearby-img-fallback"><el-icon :size="24"><Food /></el-icon></div>
                  </template>
                </el-image>
                <div class="nearby-info">
                  <div class="nearby-name" :title="f.name">{{ f.name }}</div>
                  <div class="nearby-meta">
                    <el-tag size="small" type="success" effect="plain">{{ f.categoryName || '美食' }}</el-tag>
                    <span class="nearby-rating" v-if="f.rating">⭐ {{ f.rating }}</span>
                    <span class="nearby-dist" v-if="f.distance != null">距景点 {{ f.distance }} km</span>
                  </div>
                  <div class="nearby-addr" :title="f.address">{{ f.address || destName }}</div>
                </div>
                <div class="nearby-right">
                  <div class="nearby-price">¥<span>{{ f.avgPrice }}</span><small>/人</small></div>
                  <el-button type="primary" size="small" plain round
                             @click.stop="$router.push(`/restaurants/${f.restaurantId}`)">去吃吃看
                  </el-button>
                </div>
              </div>
            </div>
          </el-card>

          <!-- 评价 -->
          <el-card shadow="never" class="block-card">
            <template #header><b>💬 景点评价（{{ totalReviews }}）</b></template>
            <ReviewsSection ref="reviewSection" item-type="attraction" :item-id="detail.attractionId"
                            @loaded="totalReviews = $event" />
          </el-card>

          <!-- 看了又看 -->
          <el-card shadow="never" class="block-card" v-if="similar.length">
            <template #header><b>👀 看了又看</b></template>
            <el-row :gutter="14">
              <el-col v-for="item in similar" :key="item.attractionId" :xs="12" :md="6">
                <el-card shadow="hover" class="similar-card" @click="reload(item.attractionId)">
                  <div class="similar-name">{{ item.name }}</div>
                  <div class="similar-reason">{{ item.reason }}</div>
                  <div class="similar-meta">
                    <span class="price" v-if="item.ticketPrice > 0">¥{{ item.ticketPrice }}</span>
                    <span class="price free" v-else-if="item.ticketPrice === 0">免费</span>
                    <span v-else class="none">—</span>
                    <span class="rating" v-if="item.rating">⭐ {{ item.rating }}</span>
                  </div>
                </el-card>
              </el-col>
            </el-row>
          </el-card>
        </el-col>

        <!-- 右列：基本信息 -->
        <el-col :xs="24" :md="7">
          <el-card shadow="never" class="block-card info-card">
            <template #header><b>ℹ️ 基本信息</b></template>
            <div class="info-item">
              <span class="info-label">🎫 门票价格</span>
              <b class="info-value">
                <template v-if="detail.ticketPrice === null || detail.ticketPrice === undefined">
                  <span class="none">暂无票价信息</span>
                </template>
                <template v-else-if="detail.ticketPrice > 0">
                  <span class="price" style="font-size: 20px">¥{{ detail.ticketPrice }}</span>
                </template>
                <template v-else><span class="price free" style="font-size: 18px">免费开放</span></template>
              </b>
            </div>
            <div class="info-item">
              <span class="info-label">🕗 开放时间</span>
              <b class="info-value">{{ detail.openTime || '暂未公布' }}</b>
            </div>
            <div class="info-item">
              <span class="info-label">📍 详细地址</span>
              <b class="info-value">{{ detail.address || '暂无地址' }}</b>
            </div>
            <div class="info-item" v-if="detail.longitude && detail.latitude">
              <span class="info-label">🧭 地理坐标</span>
              <b class="info-value coord" @click="copyCoord" title="点击复制">
                {{ detail.longitude }}, {{ detail.latitude }} <el-icon><CopyDocument /></el-icon>
              </b>
            </div>
            <el-divider style="margin: 12px 0" />
            <div class="stat-row">
              <div class="stat">
                <div class="stat-num">{{ formatNum(detail.viewCount) }}</div>
                <div class="stat-label">浏览量</div>
              </div>
              <div class="stat">
                <div class="stat-num" style="color:#ff7d5a">{{ formatNum(stats.wantCount) }}</div>
                <div class="stat-label">想去人数</div>
              </div>
              <div class="stat">
                <div class="stat-num" style="color:#00b2a9">{{ formatNum(stats.recommendCount) }}</div>
                <div class="stat-label">推荐次数</div>
              </div>
            </div>
            <el-button type="primary" size="large" style="width: 100%; margin-top: 14px" @click="orderTicket">
              立即订票
            </el-button>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAttraction, getAttractionStats, getAttractionWeather, toggleWant, getNearbyHotels, getNearbyRestaurants } from '@/api/travel'
import { getSimilar } from '@/api/recommend'
import { listDestinations, listCategories } from '@/api/travel'
import { parseTags } from '@/utils/format'
import { useUserStore } from '@/stores/user'
import FavoriteButton from '@/components/FavoriteButton.vue'
import ReviewsSection from '@/components/ReviewsSection.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const detail = ref({})
const similar = ref([])
const nearbyHotels = ref([])
const nearbyFoods = ref([])
const weather = ref(null)
const weatherLoaded = ref(false)
const stats = ref({ recommendCount: 0, wanted: false, wantCount: 0 })
const totalReviews = ref(0)
const destinations = ref([])
const categories = ref([])
const reviewSection = ref(null)

const destName = computed(() => destinations.value.find((d) => d.destinationId === detail.value.destinationId)?.name || '')
const catName = computed(() => categories.value.find((c) => c.categoryId === detail.value.categoryId)?.name || '')
const tags = computed(() => parseTags(detail.value.tags))

const heroBg = computed(() => {
  if (detail.value.imageUrl) {
    return { backgroundImage: `url(${detail.value.imageUrl})` }
  }
  const gradients = [
    'linear-gradient(120deg, #1c3faa, #2f6fe4 55%, #00b2a9)',
    'linear-gradient(120deg, #3a1c71, #7a3ba8 55%, #d76d77)',
    'linear-gradient(120deg, #0f2027, #2c5364)',
  ]
  return { background: gradients[(detail.value.attractionId || 0) % gradients.length] }
})

const formatNum = (n) => (n === null || n === undefined) ? '0' : Number(n).toLocaleString()

const loadStats = async () => {
  try {
    const res = await getAttractionStats(route.params.id)
    stats.value = res.data
  } catch { /* 未登录 wanted=false 也返回 */ }
}

const loadWeather = async () => {
  weatherLoaded.value = false
  try {
    const res = await getAttractionWeather(route.params.id)
    weather.value = res.data
  } finally {
    weatherLoaded.value = true
  }
}

const submitWant = async () => {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const res = await toggleWant(detail.value.attractionId)
  stats.value.wanted = res.data.wanted
  stats.value.wantCount = res.data.wantCount
  ElMessage.success(res.data.wanted ? '已加入想去清单 ❤️' : '已取消想去')
}

const share = async () => {
  try {
    await navigator.clipboard.writeText(window.location.href)
    ElMessage.success('链接已复制，快去分享给朋友吧！')
  } catch {
    ElMessage.info('分享链接：' + window.location.href)
  }
}

const copyCoord = async () => {
  try {
    await navigator.clipboard.writeText(`${detail.value.longitude}, ${detail.value.latitude}`)
    ElMessage.success('坐标已复制')
  } catch { /* 忽略 */ }
}

const orderTicket = () => {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  router.push('/profile/tickets')
}

const reload = (id) => router.push(`/attractions/${id}`)

const loadDetail = async (id) => {
  loading.value = true
  try {
    const res = await getAttraction(id)
    detail.value = res.data || {}
    loadStats()
    loadWeather()
    getSimilar(id, 4).then((r) => (similar.value = r.data)).catch(() => {})
    getNearbyHotels(id, 6).then((r) => (nearbyHotels.value = r.data || [])).catch(() => {})
    getNearbyRestaurants(id, 6).then((r) => (nearbyFoods.value = r.data || [])).catch(() => {})
    window.scrollTo({ top: 0 })
  } finally {
    loading.value = false
  }
}

watch(() => route.params.id, (id) => id && loadDetail(id))
onMounted(async () => {
  loadDetail(route.params.id)
  const [d, c] = await Promise.all([listDestinations(), listCategories('attraction')])
  destinations.value = d.data
  categories.value = c.data
})
</script>

<style scoped>
.detail-page {
  margin-top: -64px;
}
.hero {
  position: relative;
  height: 380px;
  background-size: cover;
  background-position: center;
  display: flex;
  align-items: center;
  justify-content: center;
}
.hero-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(rgba(6, 18, 44, 0.25), rgba(6, 18, 44, 0.55));
}
.hero-content {
  position: relative;
  z-index: 2;
  width: 100%;
  text-align: center;
  color: #fff;
  padding-top: 64px;
}
.crumbs {
  position: absolute;
  left: 16px;
  top: 84px;
}
.crumbs :deep(.el-breadcrumb__inner),
.crumbs :deep(.el-breadcrumb__inner a) {
  color: rgba(255, 255, 255, 0.85) !important;
}
.hero-title {
  font-size: 42px;
  letter-spacing: 6px;
  margin: 0 0 16px;
  text-shadow: 0 4px 20px rgba(0, 0, 0, 0.4);
}
.hero-meta {
  display: flex;
  gap: 18px;
  justify-content: center;
  flex-wrap: wrap;
  font-size: 14px;
  opacity: 0.95;
}
.hero-rating {
  color: #ffd28a;
}
.hero-actions {
  margin-top: 20px;
  display: flex;
  gap: 12px;
  justify-content: center;
}
.share-btn {
  color: #fff;
  border-color: rgba(255, 255, 255, 0.6);
  background: rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(6px);
}
.fav-btn {
  padding: 0;
  border-color: rgba(255, 255, 255, 0.6);
  background: rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(6px);
}
.fav-btn :deep(.el-button) {
  background: transparent;
  border: none;
  color: #fff;
}
.detail-body {
  margin-top: 18px;
}
.block-card {
  margin-bottom: 18px;
}
.desc {
  line-height: 2;
  color: var(--text-main);
  margin: 0 0 12px;
}
.tags {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.weather {
  display: flex;
  gap: 28px;
  align-items: center;
  flex-wrap: wrap;
}
.weather-main {
  text-align: center;
  min-width: 120px;
}
.temp {
  font-size: 46px;
  font-weight: 800;
  background: linear-gradient(120deg, #2f6fe4, #00b2a9);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.weather-text {
  font-size: 15px;
  color: var(--text-sub);
}
.weather-area {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 2px;
}
.weather-grid {
  flex: 1;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(110px, 1fr));
  gap: 12px;
}
.w-item {
  background: rgba(47, 111, 228, 0.05);
  border-radius: 10px;
  padding: 12px;
  text-align: center;
}
.w-label {
  display: block;
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 4px;
}
.weather-update {
  width: 100%;
  font-size: 12px;
  color: #c0c4cc;
}
.info-card {
  position: sticky;
  top: 80px;
}
.info-item {
  margin-bottom: 14px;
}
.info-label {
  display: block;
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 4px;
}
.info-value {
  font-size: 14px;
  line-height: 1.6;
}
.none {
  color: #c0c4cc;
  font-weight: 400;
}
.coord {
  color: #2f6fe4;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  word-break: break-all;
}
.coord:hover {
  text-decoration: underline;
}
.stat-row {
  display: flex;
  text-align: center;
}
.stat {
  flex: 1;
}
.stat-num {
  font-size: 20px;
  font-weight: 800;
  color: var(--text-main);
}
.stat-label {
  font-size: 12px;
  color: var(--text-sub);
}
.similar-card {
  cursor: pointer;
  margin-bottom: 12px;
}
.similar-name {
  font-weight: 600;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.similar-reason {
  color: var(--text-sub);
  font-size: 12px;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.similar-meta {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}
.nearby-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.nearby-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.nearby-hotel {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px;
  border: 1px solid #edf0f5;
  border-radius: 12px;
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.2s;
}
.nearby-hotel:hover {
  border-color: rgba(47, 111, 228, 0.35);
  box-shadow: 0 6px 18px rgba(28, 63, 170, 0.1);
  transform: translateY(-2px);
}
.nearby-img {
  width: 108px;
  height: 82px;
  border-radius: 8px;
  flex-shrink: 0;
}
.nearby-img-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(120deg, #eef2fb, #e6f7f6);
  color: #b0b6bf;
  border-radius: 8px;
}
.nearby-info {
  flex: 1;
  min-width: 0;
}
.nearby-name {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.nearby-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 6px;
}
.nearby-dist {
  color: #00a29a;
  background: rgba(0, 178, 169, 0.08);
  border-radius: 10px;
  padding: 1px 8px;
}
.nearby-addr {
  font-size: 12px;
  color: #a8abb2;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.nearby-right {
  text-align: right;
  flex-shrink: 0;
}
.nearby-price {
  color: #ff7d5a;
  margin-bottom: 8px;
}
.nearby-price span {
  font-size: 22px;
  font-weight: 800;
}
.nearby-price small {
  color: #a8abb2;
  font-size: 12px;
}
</style>
