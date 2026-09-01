<template>
  <div class="page-container" v-loading="loading">
    <el-breadcrumb style="margin-bottom: 14px">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/notes' }">旅游攻略</el-breadcrumb-item>
      <el-breadcrumb-item>攻略详情</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card shadow="never" v-if="note.noteId">
      <h1 class="n-title">{{ note.title }}</h1>
      <div class="n-meta">
        <span>✍️ 用户{{ note.userId }}</span>
        <span>📅 {{ (note.createTime || '').substring(0, 16) }}</span>
        <span>👁 {{ note.viewCount }} 浏览</span>
      </div>
      <el-divider />
      <div class="n-content" v-html="note.content"></div>
      <el-divider />
      <div class="n-foot">
        <el-button round :type="liked ? 'danger' : 'default'" size="large" @click="doLike">
          {{ liked ? '❤️' : '🤍' }} 点赞 {{ likeCount }}
        </el-button>
        <el-button round plain size="large" @click="share">分享</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getNote, likeNote } from '@/api/travel'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const note = ref({})
const liked = ref(false)
const likeCount = ref(0)

const doLike = async () => {
  if (!userStore.isLoggedIn) {
    router.push({ path: '/login', query: { redirect: route.fullPath } })
    return
  }
  const res = await likeNote(note.value.noteId)
  liked.value = res.data.liked
  likeCount.value = res.data.likeCount
}

const share = async () => {
  try {
    await navigator.clipboard.writeText(window.location.href)
    ElMessage.success('链接已复制')
  } catch { ElMessage.info(window.location.href) }
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await getNote(route.params.id)
    note.value = res.data
    likeCount.value = note.value.likeCount || 0
  } finally { loading.value = false }
})
</script>

<style scoped>
.n-title { margin: 6px 0 12px; font-size: 26px; }
.n-meta { display: flex; gap: 22px; color: #909399; font-size: 13px; }
.n-content { line-height: 2; font-size: 15px; color: var(--text-main); white-space: pre-wrap; word-break: break-word; }
.n-foot { display: flex; gap: 14px; justify-content: center; }
</style>
