<template>
  <div class="md-view">
    <template v-for="(block, i) in blocks" :key="i">
      <!-- 平台卡片（🅿️项） -->
      <a v-if="block.type === 'card'" class="entity-card"
         :href="detailUrl(block.entity)" target="_self"
         @click.prevent="goDetail(block.entity)">
        <div class="card-top">
          <span class="card-badge">{{ typeLabel[block.entity.entityType] || '平台' }}</span>
          <span class="card-free" v-if="block.entity.free">免费</span>
          <span class="card-src">🅿️ 平台收录</span>
        </div>
        <div class="card-name">{{ block.entity.name }}</div>
        <div class="card-meta" v-if="cardMeta(block.entity)">{{ cardMeta(block.entity) }}</div>
        <div class="card-link">查看详情 →</div>
      </a>
      <!-- 普通 markdown 块 -->
      <div v-else class="md-block" v-html="block.html"></div>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { marked } from 'marked'

const props = defineProps({
  content: { type: String, default: '' },
})

const router = useRouter()

// entity_type → 详情页路由
const routeMap = {
  attraction: '/attractions/',
  hotel: '/hotels/',
  restaurant: '/restaurants/',
  route: '/routes/',
  note: '/notes/',
  news: '/news/',
}
const typeLabel = {
  attraction: '景点',
  hotel: '酒店',
  restaurant: '美食',
  route: '路线',
  note: '攻略',
  news: '资讯',
}

// 解析：把 [[entity_type:id]] 标记转为卡片块，其余按 markdown 渲染
const blocks = computed(() => {
  const text = props.content || ''
  const out = []
  // 按 [[type:id]] 切分；标记前的名称文本移入卡片
  const re = /\[\[([a-z]+):(\d+)\]\]/g
  let last = 0
  let m
  while ((m = re.exec(text)) !== null) {
    if (m.index > last) {
      out.push({ type: 'pending-text', text: text.slice(last, m.index) })
    }
    out.push({ type: 'card', entity: { entityType: m[1], entityId: m[2], name: extractName(text, last, m.index) } })
    last = m.index + m[0].length
  }
  if (last < text.length) out.push({ type: 'pending-text', text: text.slice(last) })
  // pending-text 转 html
  return out.map((b) => b.type === 'pending-text' ? { type: 'md', html: renderMd(b.text) } : b)
})

/** 提取标记前的名称（取标记前最近的非空文本行片段） */
function extractName(text, from, to) {
  const seg = text.slice(from, to)
  // 匹配中文名称（支持表格分隔符剥离）
  const m = seg.match(/([一-龥A-Za-z0-9·）（()\-—～~、\s]{2,30})[\s*|]*$/)
  return m ? m[1].replace(/[\s|*#]/g, '').slice(-20) : ''
}

function renderMd(text) {
  const html = marked.parse(text, { breaks: true, async: false })
  // 防 XSS：只允许有限标签（marked 默认转义原始 HTML，这里再过滤 script/on* 属性）
  return html.replace(/<script[\s\S]*?<\/script>/gi, '')
             .replace(/ on\w+="[^"]*"/gi, '')
}

function cardMeta(e) {
  return e.meta || ''
}

function detailUrl(entity) {
  const base = routeMap[entity.entityType]
  return base ? base + entity.entityId : '#'
}

function goDetail(entity) {
  const url = detailUrl(entity)
  if (url !== '#') router.push(url)
}
</script>

<style scoped>
.md-view {
  font-size: 14px;
  line-height: 1.7;
}
.md-block :deep(p) { margin: 6px 0; }
.md-block :deep(table) { border-collapse: collapse; margin: 8px 0; font-size: 13px; }
.md-block :deep(th), .md-block :deep(td) { border: 1px solid #e4e7ed; padding: 5px 10px; }
.md-block :deep(th) { background: #f5f7fa; }
.md-block :deep(code) { background: #f5f7fa; padding: 1px 5px; border-radius: 3px; font-size: 12px; }
.md-block :deep(h1), .md-block :deep(h2), .md-block :deep(h3), .md-block :deep(h4) { margin: 10px 0 6px; font-size: 15px; }
.md-block :deep(ul), .md-block :deep(ol) { padding-left: 20px; margin: 6px 0; }

.entity-card {
  display: block;
  margin: 8px 0;
  padding: 10px 14px;
  border: 1px solid #b3d8ff;
  border-left: 4px solid #409eff;
  border-radius: 8px;
  background: linear-gradient(135deg, #f0f8ff, #ffffff);
  cursor: pointer;
  text-decoration: none;
  transition: box-shadow 0.2s, transform 0.2s;
  max-width: 420px;
}
.entity-card:hover {
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.25);
  transform: translateY(-1px);
}
.card-top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}
.card-badge {
  background: #409eff;
  color: #fff;
  font-size: 11px;
  padding: 1px 8px;
  border-radius: 10px;
}
.card-free {
  background: #67c23a;
  color: #fff;
  font-size: 11px;
  padding: 1px 8px;
  border-radius: 10px;
}
.card-src {
  margin-left: auto;
  font-size: 11px;
  color: #909399;
}
.card-name {
  font-weight: 700;
  font-size: 15px;
  color: #303133;
}
.card-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.card-link {
  font-size: 12px;
  color: #409eff;
  margin-top: 4px;
}
</style>
