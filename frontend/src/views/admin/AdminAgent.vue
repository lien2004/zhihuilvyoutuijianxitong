<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="名称/标识/模型" clearable
                    @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px" @change="search">
            <el-option label="启用" :value="1" />
            <el-option label="停用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openEdit(null)"><el-icon><Plus /></el-icon>&nbsp;新增智能体</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="configId" label="ID" width="60" />
        <el-table-column label="智能体" min-width="170">
          <template #default="{ row }">
            <div class="agent-name">
              {{ row.name }}
              <el-tag v-if="row.isDefault === 1" size="small" type="success">默认</el-tag>
            </div>
            <span class="agent-key">{{ row.agentKey }}</span>
          </template>
        </el-table-column>
        <el-table-column label="协议" width="110">
          <template #default="{ row }">
            <el-tag :type="protocolTag(row.protocol)" effect="plain">{{ protocolName(row.protocol) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="model" label="模型" min-width="150" show-overflow-tooltip />
        <el-table-column prop="baseUrl" label="服务地址" min-width="180" show-overflow-tooltip />
        <el-table-column label="参数" width="160">
          <template #default="{ row }">
            <span class="param-line">T {{ row.temperature ?? '-' }} · P {{ row.topP ?? '-' }}</span>
            <span class="param-line">max {{ row.maxTokens ?? '-' }} tokens</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                       @change="(v) => changeStatus(row, v)" />
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="160" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button text type="success" size="small" :loading="testingId === row.configId"
                       @click="test(row)">测试</el-button>
            <el-button v-if="row.isDefault !== 1" text type="warning" size="small"
                       @click="setDefault(row)">设为默认</el-button>
            <el-button text type="danger" size="small" @click="remove(row, row.name)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>

    <!-- 编辑抽屉 -->
    <el-drawer v-model="drawer" :title="form.configId ? '编辑智能体' : '新增智能体'" size="560px" destroy-on-close>
      <el-form :model="form" label-width="100px" class="agent-form">
        <el-form-item label="智能体名称" required>
          <el-input v-model="form.name" placeholder="如：TravelGenius 主助手" />
        </el-form-item>
        <el-form-item label="标识 Key" required>
          <el-input v-model="form.agentKey" placeholder="英文唯一标识，如 travel-genius" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" placeholder="智能体用途描述（可选）" />
        </el-form-item>
        <el-form-item label="接入协议" required>
          <el-radio-group v-model="form.protocol" @change="onProtocolChange">
            <el-radio-button value="openai">OpenAI 兼容</el-radio-button>
            <el-radio-button value="ollama">Ollama</el-radio-button>
            <el-radio-button value="anthropic">Anthropic</el-radio-button>
          </el-radio-group>
          <div class="form-tip">{{ protocolTip }}</div>
        </el-form-item>
        <el-form-item label="服务地址">
          <el-input v-model="form.baseUrl" :placeholder="basePlaceholder" />
        </el-form-item>
        <el-form-item label="API Key">
          <el-input v-model="form.apiKey" type="password" show-password
                    :placeholder="form.configId ? '留空则保留原 Key' : 'sk-...（Ollama 本地服务可留空）'" />
        </el-form-item>
        <el-form-item label="模型名称" required>
          <el-input v-model="form.model" placeholder="如 gpt-4o-mini / qwen2.5:7b / claude-sonnet-4-5" />
        </el-form-item>
        <el-form-item label="温度 temperature">
          <el-slider v-model="form.temperature" :min="0" :max="2" :step="0.1" show-input
                     :show-input-controls="false" style="padding-right: 8px" />
        </el-form-item>
        <el-form-item label="核采样 top_p">
          <el-slider v-model="form.topP" :min="0" :max="1" :step="0.05" show-input
                     :show-input-controls="false" style="padding-right: 8px" />
        </el-form-item>
        <el-form-item label="最大 Tokens">
          <el-input-number v-model="form.maxTokens" :min="256" :max="32768" :step="256" />
        </el-form-item>
        <el-form-item label="系统提示词">
          <el-input v-model="form.systemPrompt" type="textarea" :rows="6"
                    placeholder="留空则使用平台内置 TravelGenius 提示词" />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
          <span class="form-tip" style="margin-left: 10px">默认智能体即 AI 助手实际调用的配置（全表唯一）</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="drawer = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { agentConfigAdmin } from '@/api/admin'
import { useAdminTable } from '@/composables/useAdminTable'

const { loading, list, total, query, load, search, remove } = useAdminTable(agentConfigAdmin, 'configId')

const drawer = ref(false)
const saving = ref(false)
const testingId = ref(null)

const emptyForm = () => ({
  configId: null,
  agentKey: '',
  name: '',
  description: '',
  protocol: 'openai',
  baseUrl: '',
  apiKey: '',
  model: '',
  temperature: 0.7,
  topP: 0.9,
  maxTokens: 2048,
  systemPrompt: '',
  isDefault: 0,
  status: 1,
})
const form = reactive(emptyForm())

const protocolName = (p) => ({ openai: 'OpenAI 兼容', ollama: 'Ollama', anthropic: 'Anthropic' }[p] || p)
const protocolTag = (p) => ({ openai: 'primary', ollama: 'success', anthropic: 'warning' }[p] || 'info')

const protocolTip = computed(() => ({
  openai: '兼容 OpenAI Chat Completions 协议，适用于 OpenAI / DeepSeek / 通义千问 / 智谱 GLM / Kimi 等，地址需含 /v1',
  ollama: '本地 Ollama 服务，默认地址 http://localhost:11434，无需 API Key',
  anthropic: 'Anthropic Claude 官方协议',
}[form.protocol] || ''))

const basePlaceholder = computed(() => ({
  openai: 'https://api.openai.com（或 https://api.deepseek.com）',
  ollama: 'http://localhost:11434',
  anthropic: 'https://api.anthropic.com',
}[form.protocol] || ''))

const onProtocolChange = () => {
  // 切协议时仅当地址为空或其他协议默认地址时替换为该协议默认地址
  const defaults = ['', 'https://api.openai.com', 'http://localhost:11434', 'https://api.anthropic.com']
  if (defaults.includes(form.baseUrl)) {
    form.baseUrl = basePlaceholder.value
  }
}

const openEdit = (row) => {
  Object.assign(form, emptyForm(), row ? {
    ...row,
    apiKey: '', // 不回显明文 Key，保存留空即保留原值
  } : {})
  drawer.value = true
}

const save = async () => {
  if (!form.name || !form.agentKey || !form.model) {
    ElMessage.warning('请填写智能体名称、标识与模型名称')
    return
  }
  saving.value = true
  try {
    await agentConfigAdmin.save(form)
    ElMessage.success('保存成功')
    drawer.value = false
    load()
  } finally {
    saving.value = false
  }
}

const changeStatus = async (row, val) => {
  await agentConfigAdmin.changeStatus(row.configId, val)
  row.status = val
  ElMessage.success(val === 1 ? '已启用' : '已停用')
}

const setDefault = (row) => {
  ElMessageBox.confirm(`确定将「${row.name}」设为默认智能体吗？AI 助手将按此配置调用。`, '设为默认', { type: 'warning' })
    .then(async () => {
      await agentConfigAdmin.setDefault(row.configId)
      ElMessage.success('已设为默认')
      load()
    })
    .catch(() => {})
}

const test = async (row) => {
  testingId.value = row.configId
  try {
    const res = await agentConfigAdmin.test(row.configId)
    const r = res.data || {}
    r.success ? ElMessage.success(r.message || '连接成功') : ElMessage.error(r.message || '连接失败')
  } finally {
    testingId.value = null
  }
}
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.agent-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
}
.agent-key {
  font-size: 12px;
  color: #909399;
}
.param-line {
  display: block;
  font-size: 12px;
  color: #606266;
  line-height: 1.6;
}
.form-tip {
  width: 100%;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 4px;
}
</style>
