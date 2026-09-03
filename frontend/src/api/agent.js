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

/**
 * 流式对话（POST SSE 分帧）
 * @param onDelta 增量文本回调；返回 Promise<ChatResult>
 */
export function agentChatStream(data, onDelta) {
  return fetch('/api/agent/chat/stream', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${localStorage.getItem('token') || ''}` },
    body: JSON.stringify(data),
  }).then(async (resp) => {
    if (!resp.ok || !resp.body) throw new Error('HTTP ' + resp.status)
    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buf = ''
    let result = null
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buf += decoder.decode(value, { stream: true })
      const frames = buf.split('\n\n')
      buf = frames.pop()
      for (const frame of frames) {
        if (!frame.startsWith('data:')) continue
        const evt = JSON.parse(frame.slice(5).trim())
        if (evt.type === 'delta') {
          onDelta && onDelta(evt.content)
        } else if (evt.type === 'done') {
          result = { sessionId: evt.sessionId, reply: '', toolsUsed: evt.toolsUsed || [] }
        } else if (evt.type === 'error') {
          throw new Error(evt.message)
        }
      }
    }
    if (!result) throw new Error('流式响应中断')
    return result
  })
}
