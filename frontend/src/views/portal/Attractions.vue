<template>
  <div class="attraction-page">
    <!-- 页面标题区 -->
    <div class="page-hero page-container">
      <div class="page-hero-icon">🏞️</div>
      <div>
        <h1 class="page-hero-title">探索精彩景点</h1>
        <p class="page-hero-sub">发现世界各地的美丽风光和文化遗产，共收录 {{ total }} 家景点</p>
      </div>
    </div>

    <div class="page-container" style="padding-top: 0">
      <!-- 智能搜索卡片 -->
      <div class="search-card glass-panel">
        <div class="search-title"><el-icon><Search /></el-icon> 智能搜索</div>
        <div class="search-row">
          <el-input v-model="query.keyword" size="large" class="search-input"
                    placeholder="搜索景点名称、地区或描述…" clearable @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Aim /></el-icon></template>
          </el-input>
          <el-select v-model="query.destinationId" size="large" class="dest-select"
                     placeholder="地区筛选" clearable filterable @change="search">
            <el-option v-for="dest in destinations" :key="dest.destinationId" :label="dest.name"
                       :value="dest.destinationId" />
          </el-select>
          <el-button size="large" type="primary" class="btn-search" @click="search">
            <el-icon><Search /></el-icon>&nbsp;搜索
          </el-button>
          <el-button size="large" @click="reset"><el-icon><Refresh /></el-icon>&nbsp;重置</el-button>
        </div>

        <!-- 景点分类 chips -->
        <div class="cat-row">
          <span class="cat-label"><el-icon><Grid /></el-icon> 景点分类</span>
          <span class="chip" :class="{ active: !query.categoryId }" @click="pickCategory(null)">全部</span>
          <span v-for="c in categories" :key="c.categoryId" class="chip"
                :class="{ active: query.categoryId === c.categoryId }"
                @click="pickCategory(c.categoryId)">{{ c.name }}</span>
        </div>
      </div>

      <!-- 景点卡片网格 -->
      <el-row v-loading="loading" :gutter="18" style="margin-top: 22px; min-height: 240px">
        <el-col v-for="item in list" :key="item.attractionId" :xs="24" :sm="12" :md="8">
          <el-card shadow="hover" class="spot-card" @click="$router.push(`/attractions/${item.attractionId}`)">
            <div class="spot-cover">
              <el-image :src="item.imageUrl" fit="cover" class="cover-img">
                <template #error>
                  <div class="cover-fallback" :style="{ background: gradientFor(item) }">
                    <span class="fallback-name">{{ item.name }}</span>
                  </div>
                </template>
              </el-image>
              <span class="badge badge-cat">{{ catName(item.categoryId) }}</span>
              <span class="badge badge-price" v-if="item.ticketPrice > 0">¥{{ item.ticketPrice }}</span>
              <span class="badge badge-price free" v-else>免费</span>
              <span class="badge badge-want">❤️ {{ item.wantCount }} 人想去</span>
            </div>
            <div class="spot-body">
              <div class="spot-title">{{ item.name }}</div>
              <div class="spot-meta">
                <span class="rating" v-if="item.rating">⭐ {{ item.rating }}</span>
                <span class="rating none" v-else>暂无评分</span>
                <span class="views">👀 {{ item.viewCount }}</span>
              </div>
              <div class="spot-desc">{{ item.description || '暂无介绍' }}</div>
            </div>
          </el-card>
        </el-col>
        <el-col v-if="!loading && list.length === 0" :span="24">
          <el-empty description="没有找到符合条件的景点，换个关键词试试～" />
        </el-col>
      </el-row>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listCategories, listDestinations, pageAttractions } from '@/api/travel'

const route = useRoute()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const destinations = ref([])
const categories = ref([])

const query = reactive({
  page: 1,
  size: 12,
  keyword: route.query.keyword || '',
  destinationId: null,
  categoryId: null,
  sort: 'hot',
})

const GRADIENTS = [
  'linear-gradient(135deg, #1c3faa, #2f6fe4)',
  'linear-gradient(135deg, #3a1c71, #d76d77)',
  'linear-gradient(135deg, #0f2027, #2c5364)',
  'linear-gradient(135deg, #134e5e, #71b280)',
  'linear-gradient(135deg, #42275a, #734b6d)',
]
const gradientFor = (item) => GRADIENTS[item.attractionId % GRADIENTS.length]

const catName = (id) => categories.value.find((c) => c.categoryId === id)?.name || '景点'

const load = async () => {
  loading.value = true
  try {
    const res = await pageAttractions(query)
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

const pickCategory = (id) => {
  query.categoryId = id
  search()
}

const reset = () => {
  query.keyword = ''
  query.destinationId = null
  query.categoryId = null
  query.page = 1
  load()
}

onMounted(async () => {
  load()
  const [d, c] = await Promise.all([listDestinations(), listCategories('attraction')])
  destinations.value = d.data
  categories.value = c.data
})
</script>

<style scoped>
.page-hero {
  display: flex;
  align-items: center;
  gap: 16px;
  padding-bottom: 18px;
}
.page-hero-icon {
  width: 58px;
  height: 58px;
  border-radius: 16px;
  background: linear-gradient(135deg, #e8f1ff, #d8f5f2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
}
.page-hero-title {
  margin: 0 0 6px;
  font-size: 28px;
  font-weight: 800;
}
.page-hero-sub {
  margin: 0;
  color: var(--text-sub);
  font-size: 14px;
}
.search-card {
  padding: 20px 24px 18px;
}
.search-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-main);
  margin-bottom: 14px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.search-row {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}
.search-input {
  flex: 1;
  min-width: 220px;
}
.dest-select {
  width: 190px;
}
.btn-search {
  background: linear-gradient(120deg, #5b4ce0, #7b5cf0);
  border: none;
}
.cat-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  flex-wrap: wrap;
}
.cat-label {
  font-size: 13px;
  color: var(--text-sub);
  display: flex;
  align-items: center;
  gap: 4px;
  margin-right: 4px;
}
.chip {
  padding: 6px 18px;
  border-radius: 999px;
  background: rgba(91, 76, 224, 0.06);
  border: 1px solid rgba(91, 76, 224, 0.18);
  color: #5b4ce0;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s;
  user-select: none;
}
.chip:hover {
  background: rgba(91, 76, 224, 0.12);
}
.chip.active {
  background: linear-gradient(120deg, #5b4ce0, #7b5cf0);
  border-color: transparent;
  color: #fff;
}
.spot-card {
  margin-bottom: 18px;
  cursor: pointer;
  overflow: hidden;
  padding: 0;
}
.spot-card :deep(.el-card__body) {
  padding: 0;
}
.spot-cover {
  position: relative;
  height: 170px;
  overflow: hidden;
}
.cover-img {
  width: 100%;
  height: 100%;
  display: block;
}
.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: rgba(255, 255, 255, 0.85);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 2px;
  text-shadow: 0 2px 10px rgba(0, 0, 0, 0.3);
}
.badge {
  position: absolute;
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 12px;
  color: #fff;
  backdrop-filter: blur(6px);
}
.badge-cat {
  left: 10px;
  top: 10px;
  background: linear-gradient(120deg, #5b4ce0cc, #7b5cf0cc);
}
.badge-price {
  right: 10px;
  top: 10px;
  background: rgba(245, 108, 108, 0.85);
  font-weight: 700;
}
.badge-price.free {
  background: rgba(52, 185, 138, 0.85);
}
.badge-want {
  left: 10px;
  bottom: 10px;
  background: rgba(0, 0, 0, 0.45);
}
.spot-body {
  padding: 14px 16px 16px;
}
.spot-title {
  font-size: 16px;
  font-weight: 700;
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.spot-meta {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 8px;
}
.views {
  color: var(--text-sub);
}
.rating.none {
  color: #c0c4cc;
}
.spot-desc {
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.6;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.pager {
  display: flex;
  justify-content: center;
  margin: 12px 0 0;
}
</style>
