<template>
  <div class="fa-root">
    <!-- 对话小窗 -->
    <transition name="fa-pop">
      <div v-if="visible" class="fa-window">
        <!-- 标题栏 -->
        <div class="fa-header">
          <div class="fa-title">
            <span class="fa-title-icon">🧭</span>
            <div>
              <div class="fa-title-text">TravelGenius</div>
              <div class="fa-title-sub">{{ userStore.isLoggedIn ? 'AI 旅游助手 · 全程在线' : '未登录' }}</div>
            </div>
          </div>
          <div class="fa-header-btns">
            <el-tooltip content="新对话" placement="top">
              <button class="fa-icon-btn" @click="newChat"><el-icon><Plus /></el-icon></button>
            </el-tooltip>
            <el-tooltip content="收起" placement="top">
              <button class="fa-icon-btn" @click="visible = false"><el-icon><Minus /></el-icon></button>
            </el-tooltip>
          </div>
        </div>

        <!-- 会话切换 -->
        <div class="fa-session-bar" v-if="sessions.length">
          <el-select v-model="currentSessionId" size="small" placeholder="当前为新对话" clearable
                     class="fa-session-select" @change="onSessionChange">
            <el-option v-for="s in sessions" :key="s.sessionId" :label="s.title || '新对话'" :value="s.sessionId" />
          </el-select>
        </div>

        <!-- 消息区 -->
        <div ref="chatBox" class="fa-messages">
          <div v-for="(msg, i) in messages" :key="i" class="fa-msg" :class="msg.role === 'user' ? 'from-user' : 'from-bot'">
            <div class="fa-bubble">
              <div v-if="msg.role === 'user'" class="fa-bubble-text">{{ msg.content }}</div>
              <AgentMarkdown v-else :content="msg.content" />
              <div v-if="msg.toolsUsed && msg.toolsUsed.length" class="fa-tools">
                <el-tag v-for="t in msg.toolsUsed" :key="t" size="small" type="warning" effect="plain">
                  🔧 {{ toolName[t] || t }}
                </el-tag>
              </div>
            </div>
          </div>
          <div v-if="loading" class="fa-msg from-bot">
            <div class="fa-bubble typing">正在思考<span class="dots"></span></div>
          </div>
        </div>

        <!-- 快捷提问 + 输入 -->
        <div class="fa-quick">
          <span v-for="q in quickAsks" :key="q" class="fa-quick-item" @click="quickSend(q)">{{ q }}</span>
        </div>
        <div class="fa-input">
          <el-input v-model="input" placeholder="想去哪儿？说说你的旅行想法…"
                    :disabled="loading" @keyup.enter="send" clearable />
          <button class="fa-send" :disabled="loading || !input.trim()" @click="send">
            <el-icon><Promotion /></el-icon>
          </button>
        </div>
      </div>
    </transition>

    <!-- 悬浮球 -->
    <transition name="fa-pop">
      <button v-show="!visible" class="fa-ball" @click="open" title="AI 助手">
        <el-icon :size="26"><MagicStick /></el-icon>
      </button>
    </transition>
  </div>
</template>

<script setup>
import { nextTick, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { agentChatStream, agentMessages, agentSessions } from '@/api/agent'
import AgentMarkdown from '@/components/AgentMarkdown.vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const toolName = {
  search_attractions: '景点检索',
  search_hotels: '酒店检索',
  search_routes: '路线检索',
  search_restaurants: '美食检索',
  get_travel_guides: '攻略检索',
  get_travel_news: '资讯检索',
  create_itinerary: '行程规划',
}

const quickAsks = ['推荐几个北京的景点', '规划2天成都行程', '成都有什么好吃的？']

const WELCOME = '👋 我是 TravelGenius，随时帮你规划行程。告诉我目的地、天数和预算，马上出发～'

const visible = ref(false)
const sessions = ref([])
const currentSessionId = ref(null)
const messages = ref([{ role: 'assistant', content: WELCOME }])
const input = ref('')
const loading = ref(false)
const chatBox = ref(null)

const scrollBottom = () => nextTick(() => {
  if (chatBox.value) chatBox.value.scrollTop = chatBox.value.scrollHeight
})

const open = () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录后使用 AI 助手')
    router.push('/login')
    return
  }
  visible.value = true
  loadSessions()
  scrollBottom()
}

const loadSessions = async () => {
  try {
    const res = await agentSessions()
    sessions.value = res.data
  } catch { /* 未登录静默 */ }
}

const onSessionChange = async (sessionId) => {
  if (!sessionId) {
    newChat()
    return
  }
  if (loading.value) return
  const res = await agentMessages(sessionId)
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
  messages.value = [{ role: 'assistant', content: WELCOME }]
  scrollBottom()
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
</script>

<style scoped>
.fa-root {
  position: fixed;
  right: 26px;
  bottom: 30px;
  z-index: 2000;
}
/* ===== 悬浮球 ===== */
.fa-ball {
  width: 56px;
  height: 56px;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, var(--brand-1), var(--brand-2) 55%, var(--brand-3));
  box-shadow: 0 10px 28px rgba(31, 64, 161, 0.4);
  transition: transform 0.25s, box-shadow 0.25s;
}
.fa-ball:hover {
  transform: translateY(-4px) scale(1.05);
  box-shadow: 0 14px 34px rgba(31, 64, 161, 0.5);
}
/* ===== 对话小窗 ===== */
.fa-window {
  position: absolute;
  right: 0;
  bottom: 0;
  width: 384px;
  height: min(560px, calc(100vh - 120px));
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border-radius: 16px;
  background: #fff;
  border: 1px solid #e4e9f2;
  box-shadow: 0 24px 60px rgba(15, 33, 82, 0.28);
}
.fa-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background: linear-gradient(120deg, var(--brand-1), var(--brand-2) 60%, var(--brand-3));
  color: #fff;
}
.fa-title {
  display: flex;
  align-items: center;
  gap: 10px;
}
.fa-title-icon {
  font-size: 22px;
}
.fa-title-text {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.5px;
}
.fa-title-sub {
  font-size: 11px;
  opacity: 0.85;
  margin-top: 1px;
}
.fa-header-btns {
  display: flex;
  gap: 6px;
}
.fa-icon-btn {
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.18);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}
.fa-icon-btn:hover {
  background: rgba(255, 255, 255, 0.32);
}
/* 会话切换 */
.fa-session-bar {
  padding: 8px 12px 0;
}
.fa-session-select {
  width: 100%;
}
/* 消息区 */
.fa-messages {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  background: #f6f8fc;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.fa-msg {
  display: flex;
}
.fa-msg.from-user {
  justify-content: flex-end;
}
.fa-bubble {
  max-width: 88%;
  padding: 9px 13px;
  border-radius: 12px;
  line-height: 1.7;
  font-size: 13px;
}
.fa-bubble-text {
  white-space: pre-wrap;
  word-break: break-word;
}
.from-user .fa-bubble {
  background: linear-gradient(120deg, var(--brand-2), var(--brand-3));
  color: #fff;
  border-top-right-radius: 3px;
}
.from-bot .fa-bubble {
  background: #fff;
  border: 1px solid #e4e7ed;
  border-top-left-radius: 3px;
}
.fa-tools {
  margin-top: 6px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.typing {
  color: #909399;
}
.dots::after {
  content: '…';
  animation: fa-blink 1.2s infinite;
}
@keyframes fa-blink {
  50% { opacity: 0.2; }
}
/* 快捷提问 + 输入 */
.fa-quick {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
  padding: 8px 12px 0;
}
.fa-quick-item {
  font-size: 12px;
  color: var(--brand-2);
  background: rgba(47, 111, 228, 0.07);
  border: 1px solid rgba(47, 111, 228, 0.2);
  border-radius: 999px;
  padding: 3px 10px;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}
.fa-quick-item:hover {
  background: rgba(47, 111, 228, 0.14);
}
.fa-input {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 10px 12px 12px;
}
.fa-send {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  color: #fff;
  font-size: 17px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(120deg, var(--brand-2), var(--brand-3));
  transition: opacity 0.2s;
}
.fa-send:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
/* 弹出动画 */
.fa-pop-enter-active,
.fa-pop-leave-active {
  transition: opacity 0.25s, transform 0.25s;
}
.fa-pop-enter-from,
.fa-pop-leave-to {
  opacity: 0;
  transform: translateY(14px) scale(0.96);
}
/* 小屏适配 */
@media (max-width: 576px) {
  .fa-root {
    right: 14px;
    bottom: 18px;
  }
  .fa-window {
    width: calc(100vw - 28px);
    height: min(560px, calc(100vh - 96px));
  }
}
</style>
