<template>
  <div class="page-container">
    <h2 class="card-title">📰 旅游资讯</h2>
    <div v-loading="loading">
      <el-card v-for="news in list" :key="news.newsId" shadow="hover" class="news-item"
               @click="$router.push(`/news/${news.newsId}`)">
        <h3 class="news-title">{{ news.title }}</h3>
        <p class="news-summary">{{ news.summary }}</p>
        <div class="news-meta">
          <span>{{ (news.createTime || '').substring(0, 10) }}</span>
          <span>{{ news.viewCount }} 次浏览</span>
        </div>
      </el-card>
      <el-empty v-if="!loading && list.length === 0" description="暂无资讯" />
    </div>
    <div class="pager">
      <el-pagination background layout="prev, pager, next, total" :total="total"
                     :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { pageNews } from '@/api/travel'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10 })

const load = async () => {
  loading.value = true
  try {
    const res = await pageNews(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.news-item {
  margin-bottom: 14px;
  cursor: pointer;
}
.news-title {
  margin: 0 0 8px;
}
.news-summary {
  color: #909399;
  font-size: 13px;
  margin: 0 0 10px;
}
.news-meta {
  display: flex;
  justify-content: space-between;
  color: #c0c4cc;
  font-size: 12px;
}
.pager {
  display: flex;
  justify-content: center;
  margin: 8px 0 20px;
}
</style>
