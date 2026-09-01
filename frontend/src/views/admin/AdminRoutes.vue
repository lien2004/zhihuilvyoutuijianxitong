<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="标题">
          <el-input v-model="query.keyword" placeholder="路线标题" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openDialog()">新增路线</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="routeId" label="ID" width="60" />
        <el-table-column prop="title" label="路线标题" min-width="220" show-overflow-tooltip />
        <el-table-column label="目的地" width="90">
          <template #default="{ row }">{{ destName(row.destinationId) }}</template>
        </el-table-column>
        <el-table-column prop="days" label="天数" width="70" />
        <el-table-column label="预估费用" width="100">
          <template #default="{ row }">¥{{ row.totalCost }}</template>
        </el-table-column>
        <el-table-column label="难度" width="80">
          <template #default="{ row }">
            <el-tag :type="['', 'success', 'warning', 'danger'][row.difficulty]" size="small">
              {{ ['', '轻松', '适中', '挑战'][row.difficulty] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updateTime" label="更新时间" width="160" />
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row, row.title)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.routeId ? '编辑路线' : '新增路线'" width="860px" top="5vh">
      <el-form :model="form" label-width="80px">
        <el-row :gutter="12">
          <el-col :span="14"><el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item></el-col>
          <el-col :span="10">
            <el-form-item label="目的地" required>
              <el-select v-model="form.destinationId" style="width: 100%">
                <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="天数"><el-input-number v-model="form.days" :min="1" :max="15" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="预估费用"><el-input-number v-model="form.totalCost" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="难度">
              <el-radio-group v-model="form.difficulty">
                <el-radio :value="1">轻松</el-radio>
                <el-radio :value="2">适中</el-radio>
                <el-radio :value="3">挑战</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="0">草稿</el-radio>
                <el-radio :value="1">发布</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item></el-col>
        </el-row>

        <el-divider content-position="left">每日行程安排（保存后按"第几天+行顺序"自动生成游览顺序）</el-divider>
        <el-table :data="items" size="small" border>
          <el-table-column label="第几天" width="130">
            <template #default="{ row }">
              <el-input-number v-model="row.dayNumber" :min="1" :max="form.days || 15" size="small" controls-position="right" />
            </template>
          </el-table-column>
          <el-table-column label="景点">
            <template #default="{ row }">
              <el-select v-model="row.attractionId" size="small" filterable placeholder="选择景点" style="width: 100%">
                <el-option v-for="a in attractions" :key="a.attractionId" :label="a.name" :value="a.attractionId" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="停留(小时)" width="150">
            <template #default="{ row }">
              <el-input-number v-model="row.duration" :min="0.5" :step="0.5" :precision="1" size="small" controls-position="right" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ $index }">
              <el-button text type="danger" size="small" @click="items.splice($index, 1)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-button type="primary" plain size="small" style="margin-top: 10px" @click="addItem">+ 添加行程</el-button>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { routeAdmin } from '@/api/admin'
import { listDestinations, pageAttractions } from '@/api/travel'
import { useAdminTable } from '@/composables/useAdminTable'

const { loading, list, total, query, load, search, remove } = useAdminTable(routeAdmin, 'routeId')

const destinations = ref([])
const attractions = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const items = ref([])
const form = reactive({})

const destName = (id) => destinations.value.find((d) => d.destinationId === id)?.name || '-'

const addItem = () => {
  items.value.push({ attractionId: null, dayNumber: form.days || 1, duration: 2 })
}

const openDialog = async (row) => {
  Object.keys(form).forEach((k) => delete form[k])
  if (row) {
    const res = await routeAdmin.detail(row.routeId)
    Object.assign(form, res.data.route)
    items.value = res.data.items.map((i) => ({
      attractionId: i.attractionId,
      dayNumber: i.dayNumber,
      duration: Number(i.duration),
    }))
  } else {
    Object.assign(form, { status: 1, days: 1, difficulty: 1, totalCost: 0, version: 1 })
    items.value = []
  }
  dialogVisible.value = true
}

const save = async () => {
  if (!form.title || !form.destinationId) {
    ElMessage.warning('请填写标题并选择目的地')
    return
  }
  if (items.value.some((i) => !i.attractionId)) {
    ElMessage.warning('行程中存在未选择景点的安排')
    return
  }
  // 按天分组，行顺序即游览顺序
  const counters = {}
  const saveItems = items.value.map((i) => {
    counters[i.dayNumber] = (counters[i.dayNumber] || 0) + 1
    return { ...i, visitOrder: counters[i.dayNumber] }
  })
  saving.value = true
  try {
    await routeAdmin.save({ route: form, items: saveItems })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [d, a] = await Promise.all([listDestinations(), pageAttractions({ page: 1, size: 100 })])
  destinations.value = d.data
  attractions.value = a.data.records
})
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
