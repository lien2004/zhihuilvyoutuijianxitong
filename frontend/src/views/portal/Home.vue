<template>
  <div class="home">
    <!-- ================= 主视觉：旅游景点轮播图 ================= -->
    <div class="hero-wrap" v-loading="loading">
      <el-carousel v-if="banners.length" ref="heroCarousel" height="560px" :interval="5000" arrow="hover"
                   trigger="click" class="hero-carousel" indicator-position="none" @change="onBannerChange">
        <el-carousel-item v-for="b in banners" :key="b.attractionId">
          <div class="hero-slide" @click="$router.push(`/attractions/${b.attractionId}`)">
            <!-- 景点大图，加载失败/无图时用品牌渐变兜底 -->
            <div class="hero-bg" :class="{ fallback: !b.imageUrl }"
                 :style="b.imageUrl ? { backgroundImage: `url(${b.imageUrl})` } : null">
              <div class="hero-mask"></div>
              <div class="hero-bottom-mask"></div>
            </div>
            <div class="hero-content page-container">
              <div class="hero-tags">
                <span class="hero-tag">热门景点</span>
                <span v-for="t in tagList(b.tags)" :key="t" class="hero-tag light">{{ t }}</span>
              </div>
              <h1 class="hero-title">{{ b.name }}</h1>
              <p class="hero-desc" v-if="b.description">{{ briefDesc(b.description) }}</p>
              <div class="hero-meta">
                <span v-if="b.address"><el-icon><Location /></el-icon>{{ b.address }}</span>
                <span v-if="b.rating"><el-icon><StarFilled /></el-icon>{{ b.rating }} 分</span>
                <span v-if="b.viewCount"><el-icon><View /></el-icon>{{ b.viewCount }} 人浏览</span>
              </div>
              <div class="hero-actions">
                <el-button type="primary" size="large" round class="hero-btn" @click.stop="$router.push(`/attractions/${b.attractionId}`)">
                  查看详情 <span class="btn-arrow">→</span>
                </el-button>
              </div>
            </div>
          </div>
        </el-carousel-item>
      </el-carousel>

      <!-- 数据未就绪/为空时的品牌兜底位 -->
      <div v-else-if="!loading" class="hero-slide hero-fallback-slide">
        <div class="hero-bg fallback">
          <div class="hero-mask"></div>
          <div class="hero-bottom-mask"></div>
        </div>
        <div class="hero-content page-container">
          <div class="hero-tags"><span class="hero-tag">智慧旅游推荐系统</span></div>
          <h1 class="hero-title">探索你的下一场旅行</h1>
          <p class="hero-desc">智能推荐 · 精选路线 · 全程服务保障</p>
        </div>
      </div>

      <!-- 自定义指示器 -->
      <div class="hero-dots" v-if="banners.length > 1">
        <span v-for="(b, i) in banners" :key="b.attractionId"
              class="hero-dot" :class="{ active: i === activeBanner }"
              @mouseenter="goBanner(i)"></span>
      </div>

      <!-- 搜索浮层：叠加在轮播底部 -->
      <div class="hero-search-wrap">
        <div class="hero-search glass-panel">
          <el-input v-model="keyword" size="large" placeholder="搜索目的地或景点，如：故宫、西湖、兵马俑、泰山"
                    @keyup.enter="goSearch" clearable>
            <template #prefix><el-icon><Search /></el-icon></template>
            <template #append>
              <el-button type="primary" @click="goSearch">搜 索</el-button>
            </template>
          </el-input>
          <div class="hero-hotwords">
            <span class="hotwords-label">热门目的地</span>
            <span v-for="w in ['故宫', '西湖', '兵马俑', '泰山', '长隆']" :key="w" class="hotword"
                  @click="keyword = w; goSearch()">{{ w }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="page-container home-body">
      <!-- ================= 服务承诺条（企业级信任背书） ================= -->
      <div class="promise glass-panel">
        <div v-for="p in promises" :key="p.title" class="promise-item">
          <div class="promise-icon" :style="{ background: p.bg }">{{ p.icon }}</div>
          <div>
            <div class="promise-title">{{ p.title }}</div>
            <div class="promise-sub">{{ p.sub }}</div>
          </div>
        </div>
      </div>

      <!-- ================= 精选推荐 ================= -->
      <div class="section-head">
        <div>
          <h2 class="section-title">{{ userStore.isLoggedIn ? '为你推荐' : '精选推荐' }}</h2>
          <p class="section-sub">
            {{ userStore.isLoggedIn ? '根据你的浏览与偏好，由智能推荐引擎精心挑选' : '平台甄选优质目的地，开启一段难忘旅程' }}
          </p>
        </div>
        <el-button text type="primary" class="more-btn" @click="$router.push('/attractions')">
          浏览全部景点 <span class="btn-arrow">→</span>
        </el-button>
      </div>
      <el-row :gutter="20">
        <el-col v-for="item in recommendList" :key="item.attractionId" :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="hover" class="spot-card" @click="goRecommend(item)">
            <div class="spot-img">
              <el-image :src="item.imageUrl" fit="cover" class="img">
                <template #error>
                  <div class="img-placeholder"><el-icon :size="28"><Picture /></el-icon></div>
                </template>
              </el-image>
              <span class="spot-tag" v-if="item.destinationName">{{ item.destinationName }}</span>
            </div>
            <div class="spot-info">
              <div class="spot-name" :title="item.name">{{ item.name }}</div>
              <div class="rec-reason" v-if="item.reason">{{ item.reason }}</div>
              <div class="spot-meta">
                <span class="price" v-if="item.ticketPrice > 0"><small>¥</small>{{ item.ticketPrice }}<small>起</small></span>
                <span class="price free" v-else>免费开放</span>
                <span class="rating"><el-icon><StarFilled /></el-icon>{{ item.rating }}</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      <el-empty v-if="!loading && recommendList.length === 0" description="暂无推荐内容" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { bannerAttractions, hotAttractions } from '@/api/travel'
import { clickRecommend, getRecommend } from '@/api/recommend'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const keyword = ref('')
const loading = ref(true)
const recommendList = ref([])
const banners = ref([])
const activeBanner = ref(0)
const heroCarousel = ref()

// 服务承诺：企业官网常见信任条
const promises = [
  { icon: '🎯', title: '智能行程推荐', sub: '千人千面的个性化引擎', bg: 'linear-gradient(135deg, #e8f0ff, #dbe9ff)' },
  { icon: '🏛️', title: '精选优质景区', sub: '全国官方收录景区数据', bg: 'linear-gradient(135deg, #e6fbf9, #d8f6f3)' },
  { icon: '💰', title: '价格公开透明', sub: '门票信息实时同步', bg: 'linear-gradient(135deg, #fff3ec, #ffe9de)' },
  { icon: '🛡️', title: '全程服务保障', sub: '行前行中一站式支持', bg: 'linear-gradient(135deg, #eef7e8, #e3f2dc)' },
]

const goSearch = () => {
  router.push({ path: '/attractions', query: { keyword: keyword.value || undefined } })
}

// 轮播切换时同步指示器高亮
const onBannerChange = (index) => {
  activeBanner.value = index
}

// 指示器悬停/点击时驱动轮播切到对应项
const goBanner = (index) => {
  heroCarousel.value && heroCarousel.value.setActiveItem(index)
}

const tagList = (tags) => {
  // tags 可能是 JSON 数组字符串（爬虫数据）或逗号分隔字符串
  let list = []
  try {
    list = JSON.parse(tags)
  } catch {
    list = (tags || '').split(/[,，、\s]+/)
  }
  return (Array.isArray(list) ? list : []).filter(Boolean).slice(0, 2)
}

const goRecommend = (item) => {
  // 点击回写，用于推荐效果统计
  if (item.recommendationId) {
    clickRecommend(item.recommendationId).catch(() => {})
  }
  router.push(`/attractions/${item.attractionId}`)
}

const briefDesc = (s) => (s || '').replace(/\s+/g, ' ').slice(0, 64)

onMounted(async () => {
  // 轮播主视觉：知名景点优先，失败/为空时回退热门榜；推荐区保留个性化能力
  const [ban, rec] = await Promise.all([
    bannerAttractions(5).catch(() => null),
    getRecommend(8).catch(() => null),
  ])
  banners.value = (ban?.data || []).filter((a) => a.imageUrl).slice(0, 5)
  if (!banners.value.length) {
    const hot = await hotAttractions(10).catch(() => null)
    banners.value = (hot?.data || []).filter((a) => a.imageUrl).slice(0, 5)
  }
  recommendList.value = rec?.data || []
  loading.value = false
})
</script>

<style scoped>
/* ========== 主视觉轮播 ========== */
.hero-wrap {
  position: relative;
}
.hero-carousel :deep(.el-carousel__arrow) {
  width: 46px;
  height: 46px;
  background: rgba(12, 24, 48, 0.35);
  backdrop-filter: blur(6px);
  border: 1px solid rgba(255, 255, 255, 0.25);
}
.hero-carousel :deep(.el-carousel__arrow:hover) {
  background: rgba(12, 24, 48, 0.6);
}
.hero-slide {
  height: 100%;
  position: relative;
  cursor: pointer;
  overflow: hidden;
  color: #fff;
}
/* 数据兜底位：不在轮播容器内，需要固定高度 */
.hero-fallback-slide {
  height: 560px;
}
.hero-bg {
  position: absolute;
  inset: 0;
  background-size: cover;
  background-position: center;
  /* 渐变底色兼作图片加载失败的兑底背景 */
  background-color: #101c3d;
  background-image: linear-gradient(118deg, #101c3d 0%, #1c3faa 55%, #00b2a9 130%);
  transform: scale(1.02);
  transition: transform 6s ease;
}
.hero-slide:hover .hero-bg {
  transform: scale(1.08);
}
/* 无图兜底：品牌深蓝渐变 */
.hero-bg.fallback {
  background: linear-gradient(118deg, #101c3d 0%, #1c3faa 55%, #00b2a9 130%);
}
.hero-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(to right, rgba(8, 18, 40, 0.78) 0%, rgba(8, 18, 40, 0.42) 46%, rgba(8, 18, 40, 0.08) 100%);
}
.hero-bottom-mask {
  position: absolute;
  inset: 0;
  background: linear-gradient(to top, rgba(8, 18, 40, 0.62) 0%, transparent 42%);
}
.hero-content {
  position: relative;
  z-index: 2;
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  max-width: 1200px;
  padding-top: 36px;
}
.hero-tags {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
}
.hero-tag {
  font-size: 12px;
  letter-spacing: 2px;
  padding: 5px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
  backdrop-filter: blur(6px);
  border: 1px solid rgba(255, 255, 255, 0.35);
  color: #fff;
}
.hero-tag.light {
  background: var(--brand-2);
  border-color: transparent;
}
.hero-title {
  font-size: 46px;
  font-weight: 800;
  letter-spacing: 4px;
  margin: 0 0 16px;
  text-shadow: 0 4px 30px rgba(0, 0, 0, 0.35);
  max-width: 640px;
}
.hero-desc {
  font-size: 15px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.85);
  letter-spacing: 1px;
  margin: 0 0 20px;
  max-width: 560px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 22px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.85);
  margin-bottom: 30px;
}
.hero-meta span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.hero-btn {
  padding: 0 30px;
  height: 46px;
  font-size: 15px;
  letter-spacing: 2px;
  font-weight: 600;
  background: linear-gradient(120deg, var(--brand-2), var(--brand-3));
  border: none;
  box-shadow: 0 10px 26px rgba(0, 122, 255, 0.35);
}
.hero-btn:hover {
  opacity: 0.92;
}
/* 自定义指示器 */
.hero-dots {
  position: absolute;
  left: 50%;
  transform: translateX(-50%);
  bottom: 96px;
  z-index: 6;
  display: flex;
  gap: 8px;
}
.hero-dot {
  width: 28px;
  height: 4px;
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.35);
  cursor: pointer;
  transition: all 0.3s;
}
.hero-dot.active {
  background: #fff;
  width: 44px;
}
/* 搜索浮层 */
.hero-search-wrap {
  max-width: 760px;
  margin: -52px auto 0;
  position: relative;
  z-index: 8;
  padding: 0 16px;
}
.hero-search {
  padding: 18px 20px 14px;
  border-radius: var(--radius-lg);
  box-shadow: 0 18px 50px rgba(23, 46, 110, 0.2);
}
.hero-hotwords {
  margin-top: 12px;
  font-size: 13px;
  color: #8ea3c4;
}
.hotwords-label {
  margin-right: 4px;
}
.hotword {
  cursor: pointer;
  margin-left: 10px;
  color: #2f6fe4;
  transition: color 0.2s;
}
.hotword:hover {
  color: var(--accent);
}

/* ========== 主体 ========== */
.home-body {
  padding-top: 34px;
  padding-bottom: 44px;
}
/* 服务承诺条 */
.promise {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 22px 28px;
  margin-bottom: 46px;
}
.promise-item {
  display: flex;
  align-items: center;
  gap: 14px;
}
.promise-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}
.promise-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--text-main);
}
.promise-sub {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 3px;
}
/* 区块标题 */
.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin: 0 0 22px;
}
.section-title {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: 1px;
  margin: 0;
  padding-left: 12px;
  border-left: 4px solid var(--brand-2);
  line-height: 1.2;
}
.section-sub {
  margin: 6px 0 0 16px;
  font-size: 13px;
  color: var(--text-sub);
}
.more-btn {
  font-size: 14px;
  letter-spacing: 1px;
}
.btn-arrow {
  display: inline-block;
  margin-left: 2px;
  transition: transform 0.25s;
}
.more-btn:hover .btn-arrow,
.hero-btn:hover .btn-arrow {
  transform: translateX(3px);
}

/* 推荐卡片 */
.spot-card {
  margin-bottom: 20px;
  cursor: pointer;
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: transform 0.3s, box-shadow 0.3s;
}
.spot-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 16px 36px rgba(31, 64, 161, 0.14);
}
.spot-card :deep(.el-card__body) {
  padding: 0;
}
.spot-img {
  position: relative;
  overflow: hidden;
}
.spot-img .img {
  width: 100%;
  height: 170px;
  display: block;
}
.img-placeholder {
  width: 100%;
  height: 170px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f6;
  color: #b0b6bf;
}
.spot-tag {
  position: absolute;
  left: 10px;
  top: 10px;
  background: rgba(8, 18, 40, 0.55);
  backdrop-filter: blur(6px);
  color: #fff;
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
}
.spot-info {
  padding: 14px 16px 16px;
}
.spot-name {
  font-weight: 700;
  font-size: 15px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rec-reason {
  color: var(--text-sub);
  font-size: 12px;
  line-height: 1.6;
  margin-top: 6px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 38px;
}
.spot-meta {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 14px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed #e8edf5;
}
.price {
  color: #f56c6c;
  font-weight: 700;
  font-size: 18px;
}
.price small {
  font-size: 12px;
  font-weight: 600;
  margin: 0 1px;
  color: #f0a0a0;
}
.price.free {
  color: #67c23a;
  font-size: 14px;
}
.rating {
  color: #e6a23c;
  font-size: 13px;
  display: inline-flex;
  align-items: center;
  gap: 3px;
}

/* 响应式 */
@media (max-width: 992px) {
  .hero-fallback-slide {
    height: 480px;
  }
  .hero-carousel,
  .hero-carousel :deep(.el-carousel__container) {
    height: 480px !important;
  }
  .hero-title {
    font-size: 34px;
  }
  .hero-dots {
    bottom: 88px;
  }
  .promise {
    grid-template-columns: repeat(2, 1fr);
    gap: 20px;
  }
}
@media (max-width: 576px) {
  .hero-fallback-slide {
    height: 420px;
  }
  .hero-carousel,
  .hero-carousel :deep(.el-carousel__container) {
    height: 420px !important;
  }
  .hero-title {
    font-size: 27px;
    letter-spacing: 2px;
  }
  .hero-desc {
    display: none;
  }
  .promise {
    grid-template-columns: 1fr;
  }
}
</style>
