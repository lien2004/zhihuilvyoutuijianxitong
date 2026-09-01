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
                <h3 class="card-title" style="margin-bottom: 4px">🧭 智游 AI 助手</h3>
                <span class="chat-sub">
                  模式：{{ status.llmAvailable ? `大语言模型（${modeLabel}）` : '离线规则模式' }}
                  · 可查景点/酒店、规划行程并保存
                </span>
              </div>
            </div>
          </template>

          <div ref="chatBox" class="chat-box">
            <div v-for="(msg, i) in messages" :key="i"
                 class="chat-msg" :class="msg.role === 'user' ? 'from-user' : 'from-bot'">
              <div class="bubble">
                <div class="bubble-text">{{ msg.content }}</div>
                <div v-if="msg.toolsUsed && msg.toolsUsed.length" class="tool-tags">
                  <el-tag v-for="t in msg.toolsUsed" :key="t" size="small" type="warning" effect="plain">
                    🔧 {{ toolName[t] || t }}
                  </el-tag>
                </div>
              </div>
            </div>
            <div v-if="loading" class="chat-msg from-bot">
              <div class="bubble typing">
                正在思考并调用平台数据，大模型回答约需 1-2 分钟，请稍候<span class="dots"></span>
              </div>
            </div>
          </div>

          <!-- 快捷提问 -->
          <div class="quick-asks">
            <el-tag v-for="q in quickAsks" :key="q" class="quick-ask" effect="plain"
                    @click="quickSend(q)">{{ q }}</el-tag>
          </div>

          <div class="chat-input">
            <el-input v-model="input" placeholder="例如：帮我规划一份2天的成都行程，我喜欢熊猫和美食"
                      :disabled="loading" @keyup.enter="send" clearable />
            <el-button type="primary" :loading="loading" @click="send">发送</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { agentChat, agentMessages, agentSessions, agentStatus, deleteSession } from '@/api/agent'

const toolName = {
  search_attractions: '景点检索',
  search_hotels: '酒店检索',
  create_itinerary: '行程规划',
}

const quickAsks = ['推荐几个北京的景点', '帮我找一家三亚的酒店', '规划一份2天的成都行程，我喜欢熊猫']

const sessions = ref([])
const sessionsLoading = ref(false)
const currentSessionId = ref(null)
const messages = ref([{
  role: 'assistant',
  content: '您好，我是智游 AI 助手 🧭\n我可以查询平台真实的景点/酒店数据，还能为您定制多日行程并保存到【旅游路线】。\n试试下面的快捷提问，或直接输入您的问题～',
}])
const input = ref('')
const loading = ref(false)
const chatBox = ref(null)
const status = ref({ llmAvailable: false })

const modeLabel = ref('GLM')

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
  messages.value = [{ role: 'assistant', content: '新对话开始啦，请问有什么可以帮您？' }]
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
  scrollBottom()
  try {
    const res = await agentChat({ sessionId: currentSessionId.value, message: text })
    currentSessionId.value = res.data.sessionId
    messages.value.push({ role: 'assistant', content: res.data.reply, toolsUsed: res.data.toolsUsed })
    loadSessions()
  } catch {
    messages.value.push({ role: 'assistant', content: '抱歉，我这边出了点问题，请稍后再试。' })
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
    modeLabel.value = 'GLM-4.7'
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
  max-width: 78%;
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
