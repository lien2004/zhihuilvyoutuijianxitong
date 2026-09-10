<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="操作人">
          <el-input v-model="query.username" placeholder="用户名" clearable style="width: 130px"
                    @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="query.module" placeholder="全部" clearable filterable style="width: 140px" @change="search">
            <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
          </el-select>
        </el-form-item>
        <el-form-item label="结果">
          <el-select v-model="query.statusCode" placeholder="全部" clearable style="width: 100px" @change="search">
            <el-option label="成功" :value="1" />
            <el-option label="失败" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker v-model="range" type="datetimerange" range-separator="至"
                          start-placeholder="开始时间" end-placeholder="结束时间"
                          value-format="YYYY-MM-DD HH:mm:ss" style="width: 360px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="danger" plain @click="clearOld">清理历史日志</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="log-detail">
              <p><b>请求：</b>{{ row.method }} {{ row.uri }}</p>
              <p v-if="row.params"><b>参数：</b><code class="log-params">{{ row.params }}</code></p>
              <p v-if="row.errorMessage" style="color: #f56c6c"><b>错误：</b>{{ row.errorMessage }}</p>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="logId" label="ID" width="70" />
        <el-table-column prop="username" label="操作人" width="120">
          <template #default="{ row }">{{ row.username || '匿名' }}</template>
        </el-table-column>
        <el-table-column label="角色" width="80">
          <template #default="{ row }">
            <el-tag v-if="row.role" size="small" :type="row.role === 'user' ? 'info' : 'danger'">
              {{ { user: '用户', admin: '管理员', super: '超管' }[row.role] || row.role }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="module" label="模块" width="110" />
        <el-table-column prop="action" label="动作" width="80" />
        <el-table-column prop="operation" label="操作内容" min-width="170" show-overflow-tooltip />
        <el-table-column label="结果" width="70">
          <template #default="{ row }">
            <el-tag :type="row.statusCode === 1 ? 'success' : 'danger'" size="small" effect="plain">
              {{ row.statusCode === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90">
          <template #default="{ row }">{{ row.durationMs != null ? row.durationMs + ' ms' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="ip" label="IP" width="130" show-overflow-tooltip />
        <el-table-column prop="createTime" label="操作时间" width="165" />
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { logAdmin } from '@/api/admin'

const modules = ['认证管理', '用户管理', '景点管理', '酒店管理', '餐饮管理', '目的地管理', '门票订单', '酒店预订',
  '评价管理', '路线管理', '资讯管理', '旅游攻略', '收藏管理', '智能体配置', '系统配置', '操作日志', 'AI 智能体', '个人信息', '管理后台', '其他']

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 15, username: '', module: '', statusCode: null })
const range = ref(null)

const load = async () => {
  loading.value = true
  try {
    const params = { ...query }
    if (params.statusCode === null || params.statusCode === '') delete params.statusCode
    if (!params.username) delete params.username
    if (!params.module) delete params.module
    if (range.value?.length === 2) {
      params.startTime = range.value[0]
      params.endTime = range.value[1]
    }
    const res = await logAdmin.page(params)
    list.value = res.data.records
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

const search = () => {
  query.page = 1
  load()
}

const clearOld = () => {
  ElMessageBox.prompt('将清理 N 天之前的行为日志，请输入天数（如 90）', '清理历史日志', {
    type: 'warning',
    inputValue: '90',
    inputPattern: /^\d+$/,
    inputErrorMessage: '请输入正整数',
  })
    .then(async ({ value }) => {
      const res = await logAdmin.clear(Number(value))
      ElMessage.success(`已清理 ${res.data?.cleared ?? 0} 条日志`)
      load()
    })
    .catch(() => {})
}

onMounted(load)
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
.log-detail {
  padding: 4px 12px;
  font-size: 13px;
  line-height: 1.8;
}
.log-params {
  display: block;
  white-space: pre-wrap;
  word-break: break-all;
  background: #f5f7fa;
  padding: 8px;
  border-radius: 4px;
  max-height: 200px;
  overflow-y: auto;
}
</style>
