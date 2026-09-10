<template>
  <div class="page-container">
    <el-row :gutter="16">
      <!-- 左侧：会话列表 -->
      <el-col :xs="24" :md="6">
        <el-card shadow="never" class="session-card">
          <template #header>
            <div class="session-head">
              <span>对话历史</span>
              <el-button type="primary" size="small" @click="newChat"><el-icon><Plus /></el-icon>&nbsp;新对话</el-button>
            </div>
          </template>
          <div v-loading="sessionsLoading" class="session-list">
            <div v-for="s in sessions" :key="s.sessionId" class="session-item"
                 :class="{ active: s.sessionId === currentSessionId }" @click="openSession(s)">
              <el-icon><ChatDotRound /></el-icon>
              <span class="session-title">{{ s.title || '新对话' }}</span>
              <el-icon class="session-del" @click.stop="removeSession(s)"><Delete /></el-icon>
            </div>
            <el-empty v-if="!sessionsLoading && sessions.length === 0" description="暂无历史对话"
                      :image-size="60" style="padding: 20px 0" />
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：对话区 -->
      <el-col :xs="24" :md="18">
        <el-card shadow="never">
          <template #header>
            <div class="chat-header">
              <div>
                <h3 class="card-title" style="margin-bottom: 4px">🧭 TravelGenius · 智慧游 AI 智能体助手</h3>
                <span class="chat-sub">
                  智能体已接入平台全量数据（景点/路线/酒店/美食/攻略/资讯/目的地/天气/收藏/订单），可查询操作，并可一键将对话中的攻略保存到【旅游攻略】 ·
                  <template v-if="status.agent">
                    当前智能体：{{ status.agent }}<template v-if="status.model">（{{ status.model }}）</template>
                    <el-tag size="small" :type="status.llmAvailable ? 'success' : 'info'" effect="plain" style="margin-left: 4px">
                      {{ status.llmAvailable ? '模型在线' : '模型离线' }}
                    </el-tag>
                  </template>
                </span>
              </div>
            </div>
          </template>

          <div ref="chatBox" class="chat-box">
            <div v-for="(msg, i) in messages" :key="i"
                 class="chat-msg" :class="msg.role === 'user' ? 'from-user' : 'from-bot'">
              <div class="bubble">
                <!-- 用户消息纯文本；助手消息走 Markdown + 平台卡片渲染 -->
                <div v-if="msg.role === 'user'" class="bubble-text">{{ msg.content }}</div>
                <AgentMarkdown v-else :content="msg.content" />
                <div v-if="msg.toolsUsed && msg.toolsUsed.length" class="tool-tags">
                  <el-tag v-for="t in msg.toolsUsed" :key="t" size="small" type="warning" effect="plain">
                    🔧 {{ toolName[t] || t }}
                  </el-tag>
                </div>
              </div>
            </div>
            <div v-if="loading" class="chat-msg from-bot">
              <div class="bubble typing">
                智慧游ai旅游助手正在思考请稍等：<span class="dots"></span>
              </div>
            </div>
          </div>

          <!-- 快捷提问 -->
          <div class="quick-asks">
            <el-tag v-for="q in quickAsks" :key="q" class="quick-ask" effect="plain"
                    @click="quickSend(q)">{{ q }}</el-tag>
          </div>

          <div class="chat-input">
            <el-input v-model="input" placeholder="例如：帮我规划一份2天的成都行程，我喜欢熊猫和美食，预算2000"
                      :disabled="loading" @keyup.enter="send" clearable />
            <el-button type="primary" :loading="loading" @click="send">发送</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { agentChatStream, agentMessages, agentSessions, agentStatus, deleteSession } from '@/api/agent'
import AgentMarkdown from '@/components/AgentMarkdown.vue'

const toolName = {
  search_attractions: '景点检索',
  search_hotels: '酒店检索',
  search_routes: '路线检索',
  search_restaurants: '美食检索',
  search_destinations: '目的地检索',
  get_travel_guides: '攻略检索',
  get_travel_news: '资讯检索',
  get_weather: '实时天气',
  get_user_preference: '我的偏好',
  get_user_favorites: '我的收藏',
  get_my_orders: '我的订单',
  create_itinerary: '行程规划保存',
  save_travel_guide: '攻略保存',
}

const quickAsks = [
  '帮我写一份西安2日游攻略并保存到我的旅游攻略',
  '帮我规划一份2天的成都行程，我喜欢熊猫和美食',
  '查查北京今天的天气，适合去哪些景点玩？',
  '推荐几个北京的景点',
  '我收藏的酒店有哪些？',
]

const sessions = ref([])
const sessionsLoading = ref(false)
const currentSessionId = ref(null)
const messages = ref([{
  role: 'assistant',
  content: '👋 您好！我是智慧游平台 AI 智能体 **TravelGenius**。\n\n我已接入平台全量数据与实时能力，可以：\n- 🔍 查询 **景点 / 路线 / 酒店 / 美食 / 攻略 / 资讯 / 目的地** 的平台真实数据\n- 🌤️ 查询目的地 **实时天气**，给出穿衣与出行建议\n- ❤️ 读取 **我的偏好 / 我的收藏 / 我的订单**，做个性化推荐\n- 💾 **保存成果**：说“把这份行程保存到我的路线”，或“把这篇攻略保存到我的旅游攻略”，我会直接帮您入库\n\n请告诉我您的旅行想法：\n1. 🗺️ 想去哪里？\n2. 📅 几天？什么时间？\n3. 👥 和谁一起？\n4. 💰 大致预算？\n5. ❤️ 特别想体验什么？\n\n也可以直接说需求，我会逐步引导补充 😊',
}])
const input = ref('')
const loading = ref(false)
const chatBox = ref(null)
const status = ref({ llmAvailable: false, agent: '', model: '' })

const scrollBottom = () => nextTick(() => {
  if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
})

const loadSessions = async () => {
  sessionsLoading.value = true
  try {
    const res = await agentSessions()
    sessions.value = res.data
  } finally {
    sessionsLoading.value = false
  }
}

const openSession = async (s) => {
  if (loading.value) return
  currentSessionId.value = s.sessionId
  const res = await agentMessages(s.sessionId)
  messages.value = res.data.map((m) => ({
    role: m.role,
    content: m.content,
    toolsUsed: m.toolCalls ? JSON.parse(m.toolCalls) : null,
  }))
  scrollBottom()
}

const newChat = () => {
  if (loading.value) return
  currentSessionId.value = null
  messages.value = [{ role: 'assistant', content: '新对话开始啦！告诉我您的旅行想法（目的地/天数/预算/偏好），我来为您定制六方面完整方案 😊' }]
}

const removeSession = (s) => {
  ElMessageBox.confirm(`删除会话「${s.title || '新对话'}」及其全部消息？`, '提示', { type: 'warning' })
    .then(async () => {
      await deleteSession(s.sessionId)
      ElMessage.success('已删除')
      if (currentSessionId.value === s.sessionId) newChat()
      loadSessions()
    })
    .catch(() => {})
}

const doSend = async (text) => {
  messages.value.push({ role: 'user', content: text })
  input.value = ''
  loading.value = true
  // 占位的助手消息：随增量不断追加，形成打字机效果
  const botMsg = reactive({ role: 'assistant', content: '', toolsUsed: null })
  messages.value.push(botMsg)
  scrollBottom()
  try {
    const result = await agentChatStream({ sessionId: currentSessionId.value, message: text },
      (piece) => { botMsg.content += piece; scrollBottom() })
    currentSessionId.value = result.sessionId
    botMsg.toolsUsed = result.toolsUsed
    loadSessions()
  } catch {
    if (!botMsg.content) botMsg.content = '抱歉，我这边出了点问题，请稍后再试。'
  } finally {
    loading.value = false
    scrollBottom()
  }
}

const send = () => {
  const text = input.value.trim()
  if (!text || loading.value) return
  doSend(text)
}

const quickSend = (q) => {
  if (loading.value) return
  doSend(q)
}

onMounted(async () => {
  loadSessions()
  try {
    const res = await agentStatus()
    status.value = res.data || {}
  } catch { /* 未登录跳登录页 */ }
  scrollBottom()
})
</script>

<style scoped>
.session-card :deep(.el-card__header) {
  padding: 12px 16px;
}
.session-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
}
.session-list {
  max-height: 480px;
  overflow-y: auto;
}
.session-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  border-radius: 6px;
  cursor: pointer;
  color: #606266;
  font-size: 13px;
}
.session-item:hover {
  background: #f5f7fa;
}
.session-item.active {
  background: #ecf5ff;
  color: #409eff;
}
.session-title {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.session-del {
  opacity: 0;
  color: #c0c4cc;
}
.session-item:hover .session-del {
  opacity: 1;
}
.session-del:hover {
  color: #f56c6c;
}
.chat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.chat-sub {
  font-size: 12px;
  color: #909399;
}
.chat-box {
  height: 430px;
  overflow-y: auto;
  padding: 12px;
  background: #f5f7fa;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.chat-msg {
  display: flex;
}
.from-user {
  justify-content: flex-end;
}
.bubble {
  max-width: 88%;
  padding: 10px 14px;
  border-radius: 10px;
  line-height: 1.7;
  font-size: 14px;
}
.bubble-text {
  white-space: pre-wrap;
  word-break: break-word;
}
.from-user .bubble {
  background: #409eff;
  color: #fff;
  border-top-right-radius: 2px;
}
.from-bot .bubble {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-top-left-radius: 2px;
}
.tool-tags {
  margin-top: 8px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.typing {
  color: #909399;
}
.dots::after {
  content: '…';
  animation: blink 1.2s infinite;
}
@keyframes blink {
  50% { opacity: 0.2; }
}
.quick-asks {
  margin-top: 12px;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.quick-ask {
  cursor: pointer;
}
.chat-input {
  display: flex;
  gap: 12px;
  margin-top: 10px;
}
</style>
