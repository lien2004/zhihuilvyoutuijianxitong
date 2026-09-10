<template>
  <div v-loading="loading">
    <el-alert type="info" :closable="false" show-icon style="margin-bottom: 16px"
              title="系统运行参数配置，保存后立即生效（登录过期时间对新签发的 Token 生效）" />

    <el-row :gutter="16">
      <el-col :xs="24" :md="12" v-for="group in groups" :key="group.title">
        <el-card shadow="never" class="config-card">
          <template #header><b>{{ group.title }}</b></template>
          <el-form label-width="200px" label-position="left">
            <el-form-item v-for="item in group.items" :key="item.configKey" :label="item.description || item.configKey">
              <!-- 布尔开关 -->
              <el-switch v-if="item.control === 'switch'" v-model="item.configValue"
                         active-value="true" inactive-value="false"
                         active-text="开启" inactive-text="关闭" />
              <!-- 数字 -->
              <el-input-number v-else-if="item.control === 'number'" v-model="item.configValue"
                               :min="item.min" :step="item.step" />
              <!-- 普通文本 -->
              <el-input v-else v-model="item.configValue" :placeholder="item.placeholder" />
              <div class="config-key">{{ item.configKey }}</div>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <div class="save-bar">
      <el-button type="primary" :loading="saving" @click="save">保存全部配置</el-button>
      <el-button @click="load">重置</el-button>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { systemConfigAdmin } from '@/api/admin'

const loading = ref(false)
const saving = ref(false)
const items = ref([])

/** 已知配置项的控件类型（其余按文本渲染） */
const CONTROL = {
  login_expire_hours: { control: 'number', min: 1, step: 1 },
  order_expire_minutes: { control: 'number', min: 5, step: 5 },
  register_enabled: { control: 'switch' },
  llm_temperature: { control: 'number', min: 0, step: 0.1 },
  llm_max_tokens: { control: 'number', min: 256, step: 256 },
  recommend_top_k: { control: 'number', min: 1, step: 1 },
  agent_max_turns: { control: 'number', min: 1, step: 1 },
  cf_similarity_threshold: { control: 'number', min: 0, step: 0.05 },
}

/** 配置分组（按 configKey 前缀归类，未匹配的归入“其他参数”） */
const GROUPS = [
  { title: '🛡️ 系统基础', keys: ['site_name', 'login_expire_hours', 'register_enabled', 'order_expire_minutes'] },
  { title: '🤖 AI 与推荐', keys: ['llm_model', 'llm_provider', 'llm_api_url', 'llm_temperature', 'llm_max_tokens', 'agent_max_turns', 'recommend_top_k', 'cf_similarity_threshold'] },
]

const groups = ref([])

const buildGroups = () => {
  const assigned = new Set()
  const result = GROUPS.map((g) => {
    const matched = []
    g.keys.forEach((key) => {
      const item = items.value.find((i) => i.configKey === key)
      if (item) {
        matched.push(item)
        assigned.add(key)
      }
    })
    return { title: g.title, items: matched }
  })
  const rest = items.value.filter((i) => !assigned.has(i.configKey))
  if (rest.length) result.push({ title: '⚙️ 其他参数', items: rest })
  return result.filter((g) => g.items.length)
}

const load = async () => {
  loading.value = true
  try {
    const res = await systemConfigAdmin.list()
    items.value = (res.data || []).map((i) => {
      const meta = CONTROL[i.configKey] || {}
      const value = meta.control === 'number' ? Number(i.configValue) : i.configValue
      return { ...i, configValue: value, ...meta }
    })
    groups.value = buildGroups()
  } finally {
    loading.value = false
  }
}

const save = async () => {
  saving.value = true
  try {
    const data = {}
    items.value.forEach((i) => { data[i.configKey] = String(i.configValue) })
    await systemConfigAdmin.update(data)
    ElMessage.success('配置已保存，立即生效')
    load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.config-card {
  margin-bottom: 16px;
}
.config-key {
  width: 100%;
  font-size: 12px;
  color: #c0c4cc;
}
.save-bar {
  display: flex;
  gap: 12px;
  justify-content: center;
  margin-top: 8px;
}
</style>
