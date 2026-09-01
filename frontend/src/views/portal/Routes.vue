<template>
  <div class="attraction-page">
    <div class="page-hero page-container">
      <div class="page-hero-icon">🗺️</div>
      <div>
        <h1 class="page-hero-title">旅游路线</h1>
        <p class="page-hero-sub">精选多日行程，一键查看从你所在城市出发的完整规划</p>
      </div>
      <el-button type="primary" size="large" class="ai-btn" @click="aiVisible = true">
        ✨ AI 一键生成路线
      </el-button>
    </div>

    <div class="page-container" style="padding-top: 0">
      <div class="search-card glass-panel">
        <div class="search-row">
          <el-input v-model="query.keyword" size="large" class="search-input" placeholder="搜索路线标题、目的地…"
                    clearable @keyup.enter="search" @clear="search">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button size="large" type="primary" @click="search">搜索</el-button>
          <el-button size="large" @click="() => { query.keyword = ''; search() }">重置</el-button>
        </div>
      </div>

      <el-row v-loading="loading" :gutter="16" style="margin-top: 20px; min-height: 200px">
        <el-col v-for="item in list" :key="item.routeId" :xs="24" :lg="12">
          <el-card shadow="hover" class="route-card" @click="$router.push(`/routes/${item.routeId}`)">
            <div class="route-title">
              {{ item.title }}
              <el-tag size="small" :type="['', 'success', 'warning', 'danger'][item.difficulty]" effect="plain">
                {{ ['', '轻松', '适中', '挑战'][item.difficulty] }}
              </el-tag>
            </div>
            <p class="route-desc">{{ item.description }}</p>
            <div class="route-meta">
              <span><el-icon><Calendar /></el-icon> {{ item.days }} 天</span>
              <span><el-icon><Wallet /></el-icon> ¥{{ item.totalCost }}</span>
              <span class="link">查看行程与出行规划 →</span>
            </div>
          </el-card>
        </el-col>
        <el-col v-if="!loading && list.length === 0" :span="24"><el-empty description="暂无路线" /></el-col>
      </el-row>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </div>

    <!-- AI 生成路线 -->
    <el-dialog v-model="aiVisible" title="✨ AI 一键生成旅游路线" width="460px">
      <el-form label-width="80px">
        <el-form-item label="目的地" required><el-input v-model="aiForm.destination" placeholder="如：成都、西安" /></el-form-item>
        <el-form-item label="天数"><el-input-number v-model="aiForm.days" :min="1" :max="7" /></el-form-item>
        <el-form-item label="偏好"><el-input v-model="aiForm.preference" placeholder="如：熊猫和美食 / 历史古迹（选填）" /></el-form-item>
        <el-alert type="info" :closable="false" title="由 AI 助手调用平台真实景点数据规划，生成约需 1-3 分钟，完成后自动保存并可在列表查看" />
      </el-form>
      <template #footer>
        <el-button @click="aiVisible = false">取消</el-button>
        <el-button type="primary" :loading="aiLoading" @click="generate">{{ aiLoading ? 'AI 规划中…' : '开始生成' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { pageRoutes } from '@/api/travel'
import { agentChat } from '@/api/agent'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 10, keyword: '' })

const aiVisible = ref(false)
const aiLoading = ref(false)
const aiForm = reactive({ destination: '', days: 2, preference: '' })

const load = async () => {
  loading.value = true
  try {
    const res = await pageRoutes(query)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}
const search = () => { query.page = 1; load() }

const generate = async () => {
  if (!aiForm.destination.trim()) { ElMessage.warning('请填写目的地'); return }
  aiLoading.value = true
  try {
    const pref = aiForm.preference.trim() ? `，偏好${aiForm.preference.trim()}` : ''
    const res = await agentChat({ message: `帮我规划一份${aiForm.days}天的${aiForm.destination.trim()}行程${pref}` })
    const rid = res.data.reply.match(/(\d+)"\s*:\s*true/) ? null : null
    ElMessage.success('AI 行程已生成并保存到路线列表！')
    aiVisible.value = false
    search()
  } catch { /* 拦截器已提示 */ }
  finally { aiLoading.value = false }
}

onMounted(load)
</script>

<style scoped>
.page-hero { display: flex; align-items: center; gap: 16px; padding-bottom: 18px; }
.page-hero-icon { width: 58px; height: 58px; border-radius: 16px; background: linear-gradient(135deg, #e8f1ff, #d8f5f2); display: flex; align-items: center; justify-content: center; font-size: 30px; }
.page-hero-title { margin: 0 0 6px; font-size: 28px; font-weight: 800; }
.page-hero-sub { margin: 0; color: var(--text-sub); font-size: 14px; }
.ai-btn { margin-left: auto; }
.search-card { padding: 18px 22px; }
.search-row { display: flex; gap: 12px; flex-wrap: wrap; }
.search-input { flex: 1; min-width: 220px; }
.route-card { margin-bottom: 16px; cursor: pointer; }
.route-title { font-size: 16px; font-weight: 700; display: flex; align-items: center; gap: 10px; }
.route-desc { color: var(--text-sub); font-size: 13px; margin: 10px 0 12px; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.route-meta { display: flex; align-items: center; gap: 20px; color: #606266; font-size: 13px; }
.route-meta span { display: flex; align-items: center; gap: 4px; }
.route-meta .link { margin-left: auto; color: #2f6fe4; }
.pager { display: flex; justify-content: center; margin: 10px 0 0; }
</style>
