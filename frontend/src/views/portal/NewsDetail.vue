<template>
  <div class="page-container" v-loading="loading">
    <el-breadcrumb style="margin-bottom: 16px">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/news' }">旅游资讯</el-breadcrumb-item>
      <el-breadcrumb-item>资讯详情</el-breadcrumb-item>
    </el-breadcrumb>
    <el-card shadow="never" v-if="detail.newsId">
      <h1 class="title">{{ detail.title }}</h1>
      <div class="meta">
        <span>发布时间：{{ (detail.createTime || '').substring(0, 16) }}</span>
        <span>{{ detail.viewCount }} 次浏览</span>
      </div>
      <el-divider />
      <div class="content" v-html="detail.content"></div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getNews } from '@/api/travel'

const route = useRoute()
const loading = ref(false)
const detail = ref({})

onMounted(async () => {
  loading.value = true
  try {
    const res = await getNews(route.params.id)
    detail.value = res.data
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.title {
  margin: 4px 0 12px;
}
.meta {
  display: flex;
  gap: 24px;
  color: #909399;
  font-size: 13px;
}
.content {
  line-height: 1.9;
  color: #303133;
  font-size: 15px;
}
</style>
