<template>
  <div class="attraction-page">
    <div class="page-hero page-container">
      <div class="page-hero-icon">📝</div>
      <div>
        <h1 class="page-hero-title">旅游攻略</h1>
        <p class="page-hero-sub">看看别人怎么玩，也可以分享你的旅行故事</p>
      </div>
      <div class="hero-btns">
        <el-button size="large" class="ai-btn" :loading="aiLoading" @click="aiGenerate">✨ AI 生成攻略</el-button>
        <el-button type="primary" size="large" @click="$router.push('/notes/create')">✍️ 写攻略</el-button>
      </div>
    </div>

    <div class="page-container" style="padding-top: 0">
      <div class="search-card glass-panel">
        <div class="search-row">
          <el-input v-model="query.keyword" size="large" class="search-input" placeholder="搜索攻略标题、内容关键词…"
                    clearable @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button size="large" type="primary" @click="search">搜索</el-button>
          <el-button size="large" @click="() => { query.keyword = ''; search() }">重置</el-button>
        </div>
      </div>

      <el-row v-loading="loading" :gutter="16" style="margin-top: 20px; min-height: 200px">
        <el-col v-for="note in list" :key="note.noteId" :xs="24" :sm="12" :md="8">
          <el-card shadow="hover" class="note-card" @click="$router.push(`/notes/${note.noteId}`)">
            <div class="note-title">{{ note.title }}</div>
            <div class="note-brief" v-html="stripHtml(note.content)"></div>
            <div class="note-meta">
              <span>✍️ 用户{{ note.userId }}</span>
              <span>👁 {{ note.viewCount }} · 👍 {{ note.likeCount }}</span>
            </div>
          </el-card>
        </el-col>
        <el-col v-if="!loading && list.length === 0" :span="24"><el-empty description="还没有攻略，来写第一篇吧～" /></el-col>
      </el-row>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </div>

    <!-- AI 生成攻略 -->
    <el-dialog v-model="aiVisible" title="✨ AI 一键生成旅游攻略" width="500px">
      <el-form label-width="80px">
        <el-form-item label="目的地" required><el-input v-model="aiDest" placeholder="如：成都" /></el-form-item>
        <el-form-item label="天数"><el-input-number v-model="aiDays" :min="1" :max="7" /></el-form-item>
        <el-alert type="info" :closable="false" title="AI 将结合平台真实景点数据撰写攻略，生成后自动进入编辑页，确认后即可发布" />
      </el-form>
      <template #footer>
        <el-button @click="aiVisible = false">取消</el-button>
        <el-button type="primary" :loading="aiLoading" @click="doGenerate">{{ aiLoading ? 'AI 撰写中…' : '开始生成' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageNotes } from '@/api/travel'
import { agentChat } from '@/api/agent'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 9, keyword: '' })
const aiVisible = ref(false)
const aiLoading = ref(false)
const aiDest = ref('')
const aiDays = ref(3)

const stripHtml = (html) => (html || '').replace(/<[^>]+>/g, '').slice(0, 110)

const load = async () => {
  loading.value = true
  try {
    const res = await pageNotes(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally { loading.value = false }
}
const search = () => { query.page = 1; load() }

const aiGenerate = () => {
  if (!localStorage.getItem('token')) { router.push('/login'); return }
  aiVisible.value = true
}

const doGenerate = async () => {
  if (!aiDest.value.trim()) { ElMessage.warning('请填写目的地'); return }
  aiLoading.value = true
  try {
    const res = await agentChat({ message: `帮我写一篇${aiDays.value}天的${aiDest.value.trim()}旅游攻略，包含每天的景点安排和实用建议` })
    aiVisible.value = false
    router.push({ path: '/notes/create', query: { ai: 1, title: `${aiDest.value.trim()}${aiDays.value}日游攻略`, content: res.data.reply, dest: aiDest.value.trim() } })
  } catch { /* 拦截器已提示 */ }
  finally { aiLoading.value = false }
}

onMounted(load)
</script>

<style scoped>
.page-hero { display: flex; align-items: center; gap: 16px; padding-bottom: 18px; }
.page-hero-icon { width: 58px; height: 58px; border-radius: 16px; background: linear-gradient(135deg, #fff2ec, #ffe9f2); display: flex; align-items: center; justify-content: center; font-size: 30px; }
.page-hero-title { margin: 0 0 6px; font-size: 28px; font-weight: 800; }
.page-hero-sub { margin: 0; color: var(--text-sub); font-size: 14px; }
.hero-btns { margin-left: auto; display: flex; gap: 10px; }
.search-card { padding: 18px 22px; }
.search-row { display: flex; gap: 12px; flex-wrap: wrap; }
.search-input { flex: 1; min-width: 220px; }
.note-card { margin-bottom: 16px; cursor: pointer; }
.note-title { font-size: 16px; font-weight: 700; margin-bottom: 8px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.note-brief { color: var(--text-sub); font-size: 13px; line-height: 1.7; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; min-height: 66px; }
.note-meta { display: flex; justify-content: space-between; color: #c0c4cc; font-size: 12px; margin-top: 10px; }
.pager { display: flex; justify-content: center; margin: 10px 0 0; }
</style>
