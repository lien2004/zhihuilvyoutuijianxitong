<template>
  <div>
    <!-- 轮播图 -->
    <el-carousel height="320px" :interval="4500" arrow="hover" class="banner-carousel">
      <el-carousel-item v-for="b in banners" :key="b.title">
        <div class="banner" :style="{ background: b.bg }" @click="b.to && $router.push(b.to)">
          <div class="banner-inner">
            <div class="banner-tag">{{ b.tag }}</div>
            <h2 class="banner-title">{{ b.title }}</h2>
            <p class="banner-desc">{{ b.desc }}</p>
            <span class="banner-link">立即探索 →</span>
          </div>
          <div class="banner-deco">🏔️</div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <!-- 搜索浮层（叠加在轮播图上） -->
    <div class="hero-search-wrap">
      <div class="hero-search glass-panel">
        <div class="hero-slogan">探索你的下一场旅行</div>
        <el-input v-model="keyword" size="large" placeholder="搜索景点，如：故宫、西湖、兵马俑、泰山"
                  @keyup.enter="goSearch" clearable>
          <template #append>
            <el-button type="primary" @click="goSearch">搜索</el-button>
          </template>
        </el-input>
        <div class="hero-hotwords">
          热门：
          <span v-for="w in ['故宫', '西湖', '兵马俑', '泰山', '长隆']" :key="w" class="hotword"
                @click="keyword = w; goSearch()">{{ w }}</span>
        </div>
      </div>
    </div>

    <div class="page-container">
      <!-- 为你推荐（登录用户个性化，未登录为热门兜底） -->
      <h2 class="card-title">
        🎯 {{ userStore.isLoggedIn ? '为你推荐' : '热门榜单' }}
        <el-tag v-if="userStore.isLoggedIn" size="small" type="danger" effect="plain" style="margin-left: 8px">
          混合推荐算法
        </el-tag>
      </h2>
      <el-row :gutter="16">
        <el-col v-for="item in recommendList" :key="item.attractionId" :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="hover" class="spot-card" @click="goRecommend(item)">
            <div class="rec-head">
              <span class="rec-score">{{ item.score }} 分</span>
              <el-tag size="small" effect="plain">{{ item.algorithm }}</el-tag>
            </div>
            <div class="spot-name" style="margin-top: 6px">{{ item.name }}</div>
            <div class="rec-reason">{{ item.reason }}</div>
            <div class="spot-meta" style="margin-top: 8px">
              <span class="price" v-if="item.ticketPrice > 0">¥{{ item.ticketPrice }}</span>
              <span class="price free" v-else>免费</span>
              <span class="rating">⭐ {{ item.rating }}</span>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 热门景点 -->
      <h2 class="card-title" style="margin-top: 28px">🔥 热门景点</h2>
      <el-row :gutter="16">
        <el-col v-for="item in hotList" :key="item.attractionId" :xs="24" :sm="12" :md="8" :lg="6">
          <el-card shadow="hover" class="spot-card" @click="$router.push(`/attractions/${item.attractionId}`)">
            <div class="spot-img">
              <el-image :src="item.imageUrl" fit="cover" class="img">
                <template #error>
                  <div class="img-placeholder"><el-icon :size="28"><Picture /></el-icon></div>
                </template>
              </el-image>
              <span class="spot-tag">🔥 热度 {{ item.viewCount }}</span>
            </div>
            <div class="spot-info">
              <div class="spot-name">{{ item.name }}</div>
              <div class="spot-meta">
                <span class="price" v-if="item.ticketPrice > 0">¥{{ item.ticketPrice }}</span>
                <span class="price free" v-else>免费</span>
                <span class="rating">⭐ {{ item.rating }}</span>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!-- 最新资讯 -->
      <h2 class="card-title" style="margin-top: 28px">📰 最新资讯</h2>
      <el-row :gutter="16">
        <el-col v-for="news in newsList" :key="news.newsId" :xs="24" :md="12">
          <el-card shadow="hover" class="news-card" @click="$router.push(`/news/${news.newsId}`)">
            <h4 class="news-title">{{ news.title }}</h4>
            <p class="news-summary">{{ news.summary }}</p>
            <div class="news-meta">
              <span>{{ formatDate(news.createTime) }}</span>
              <span>{{ news.viewCount }} 次浏览</span>
            </div>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { hotAttractions, pageNews } from '@/api/travel'
import { clickRecommend, getRecommend } from '@/api/recommend'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const keyword = ref('')
const hotList = ref([])
const newsList = ref([])
const recommendList = ref([])

const banners = [
  {
    tag: 'AI 智能推荐',
    title: '让 AI 为你定制专属旅程',
    desc: '基于大语言模型与混合推荐算法，理解你的旅行偏好，一键生成多日行程',
    bg: 'linear-gradient(120deg, #1c3faa 0%, #2f6fe4 55%, #00b2a9 100%)',
    to: '/agent',
  },
  {
    tag: '全国景点数据',
    title: '收录全国 5A 级景区',
    desc: '数据大屏实时呈现全国各省景点分布，鼠标悬浮即可查看省份详情',
    bg: 'linear-gradient(120deg, #3a1c71 0%, #7a3ba8 55%, #d76d77 100%)',
    to: '/screen',
  },
  {
    tag: '周边精选',
    title: '热点景区 · 惊喜价格',
    desc: '故宫、西湖、兵马俑……热门景点门票一站订购，超时自动保护',
    bg: 'linear-gradient(120deg, #0f2027 0%, #2c5364 60%, #38ef7d 130%)',
    to: '/attractions',
  },
  {
    tag: '旅行灵感',
    title: '出游前先看看行业资讯',
    desc: '双节出行预测、博物馆研学、免税购物季——最新旅游资讯持续更新',
    bg: 'linear-gradient(120deg, #42275a 0%, #734b6d 60%, #f5af19 130%)',
    to: '/news',
  },
]

const goSearch = () => {
  router.push({ path: '/attractions', query: { keyword: keyword.value || undefined } })
}

const goRecommend = (item) => {
  // 点击回写，用于推荐效果统计
  if (item.recommendationId) {
    clickRecommend(item.recommendationId).catch(() => {})
  }
  router.push(`/attractions/${item.attractionId}`)
}

const formatDate = (s) => (s || '').substring(0, 10)

onMounted(async () => {
  const jobs = [hotAttractions(8), pageNews({ page: 1, size: 4 }), getRecommend(8)]
  const [hot, news, rec] = await Promise.all(jobs)
  hotList.value = hot.data.records
  newsList.value = news.data.records
  recommendList.value = rec.data
})
</script>

<style scoped>
.banner-carousel :deep(.el-carousel__indicators--horizontal) {
  bottom: 12px;
}
.banner {
  height: 100%;
  position: relative;
  cursor: pointer;
  overflow: hidden;
  display: flex;
  align-items: center;
}
.banner-inner {
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
  padding: 0 48px;
  color: #fff;
}
.banner-tag {
  display: inline-block;
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 20px;
  padding: 3px 14px;
  font-size: 13px;
  letter-spacing: 2px;
  margin-bottom: 16px;
}
.banner-title {
  font-size: 34px;
  margin: 0 0 12px;
  letter-spacing: 2px;
}
.banner-desc {
  font-size: 15px;
  opacity: 0.85;
  margin: 0 0 18px;
}
.banner-link {
  font-size: 14px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.7);
  padding-bottom: 2px;
}
.banner-deco {
  position: absolute;
  right: 8%;
  font-size: 120px;
  opacity: 0.25;
  transform: rotate(-12deg);
  user-select: none;
}
.hero-search-wrap {
  max-width: 760px;
  margin: -52px auto 0;
  position: relative;
  z-index: 5;
  padding: 0 16px;
}
.hero-search {
  padding: 22px 26px 18px;
}
.hero-slogan {
  font-size: 19px;
  font-weight: 800;
  margin-bottom: 14px;
  background: linear-gradient(120deg, #1c3faa, #00b2a9);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.hero-hotwords {
  margin-top: 12px;
  font-size: 13px;
  color: #8ea3c4;
}
.hotword {
  cursor: pointer;
  margin-left: 8px;
  color: #2f6fe4;
}
.hotword:hover {
  color: #ff7d5a;
}
.spot-card {
  margin-bottom: 16px;
  cursor: pointer;
}
.rec-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.rec-score {
  color: #f56c6c;
  font-weight: 700;
  font-size: 15px;
}
.rec-reason {
  color: #909399;
  font-size: 12px;
  margin-top: 4px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 34px;
}
.spot-img {
  position: relative;
}
.spot-img .img {
  width: 100%;
  height: 140px;
  border-radius: 6px;
  display: block;
}
.img-placeholder {
  width: 100%;
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #eef1f6;
  border-radius: 6px;
  color: #b0b6bf;
}
.spot-tag {
  position: absolute;
  right: 8px;
  bottom: 8px;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  font-size: 12px;
  padding: 2px 8px;
  border-radius: 10px;
}
.spot-name {
  font-weight: 600;
  margin: 10px 0 6px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.spot-meta {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
}
.price {
  color: #f56c6c;
  font-weight: 600;
}
.price.free {
  color: #67c23a;
}
.rating {
  color: #e6a23c;
}
.news-card {
  margin-bottom: 16px;
  cursor: pointer;
}
.news-title {
  margin: 0 0 8px;
  font-size: 15px;
}
.news-summary {
  color: #909399;
  font-size: 13px;
  margin: 0 0 10px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.news-meta {
  display: flex;
  justify-content: space-between;
  color: #c0c4cc;
  font-size: 12px;
}
</style>
