import request from '@/utils/request'

/** 与旅游助手对话（大模型生成较慢，超时放宽到 5 分钟） */
export const agentChat = (data) => request.post('/agent/chat', data, { timeout: 300000 })

/** Agent 状态（大模型是否在线） */
export const agentStatus = () => request.get('/agent/status')

/** 我的会话列表 */
export const agentSessions = () => request.get('/agent/sessions')

/** 某会话的历史消息 */
export const agentMessages = (sessionId) => request.get(`/agent/sessions/${sessionId}/messages`)

/** 删除会话 */
export const deleteSession = (sessionId) => request.delete(`/agent/sessions/${sessionId}`)
