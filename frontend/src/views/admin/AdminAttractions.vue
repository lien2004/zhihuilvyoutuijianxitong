<template>
  <div>
    <el-card shadow="never">
      <!-- 筛选栏 -->
      <el-form inline>
        <el-form-item label="名称">
          <el-input v-model="query.keyword" placeholder="景点名称" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="目的地">
          <el-select v-model="query.destinationId" placeholder="全部" clearable style="width: 130px" @change="search">
            <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" placeholder="全部" clearable style="width: 130px" @change="search">
            <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.categoryId" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px" @change="search">
            <el-option label="上架" :value="1" />
            <el-option label="下架" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openDialog()">新增景点</el-button>
        </el-form-item>
      </el-form>

      <!-- 列表 -->
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="attractionId" label="ID" width="60" />
        <el-table-column prop="name" label="景点名称" min-width="150" />
        <el-table-column label="目的地" width="100">
          <template #default="{ row }">{{ destName(row.destinationId) }}</template>
        </el-table-column>
        <el-table-column label="分类" width="100">
          <template #default="{ row }">{{ catName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="门票" width="90">
          <template #default="{ row }">
            <span v-if="row.ticketPrice > 0">¥{{ row.ticketPrice }}</span>
            <el-tag v-else type="success" size="small">免费</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rating" label="评分" width="70" />
        <el-table-column prop="viewCount" label="浏览量" width="80" />
        <el-table-column label="标签" min-width="140">
          <template #default="{ row }">{{ tagsText(row.tags) }}</template>
        </el-table-column>
        <el-table-column label="上架" width="80">
          <template #default="{ row }">
            <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                       @change="(v) => toggleStatus(row, v)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button text type="danger" size="small" @click="remove(row, row.name)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>

    <!-- 新增/编辑弹窗 -->
    <el-dialog v-model="dialogVisible" :title="form.attractionId ? '编辑景点' : '新增景点'" width="640px">
      <el-form :model="form" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="名称" required><el-input v-model="form.name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="目的地" required>
              <el-select v-model="form.destinationId" style="width: 100%">
                <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" required>
              <el-select v-model="form.categoryId" style="width: 100%">
                <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.categoryId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="门票(元)"><el-input-number v-model="form.ticketPrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="评分"><el-input-number v-model="form.rating" :min="0" :max="5" :step="0.1" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开放时间"><el-input v-model="form.openTime" placeholder="如 08:30-17:00" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="图片URL"><el-input v-model="form.imageUrl" placeholder="阶段3实现图片上传，暂填外链" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="标签"><el-input v-model="tagsInput" placeholder="多个用逗号分隔，如：历史,亲子" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="介绍"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item></el-col>
        </el-row>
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
import { attractionAdmin } from '@/api/admin'
import { listCategories, listDestinations } from '@/api/travel'
import { useAdminTable } from '@/composables/useAdminTable'
import { tagsToJson, tagsText } from '@/utils/format'

const { loading, list, total, query, load, search, remove, toggleStatus } =
  useAdminTable(attractionAdmin, 'attractionId')

const destinations = ref([])
const categories = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const tagsInput = ref('')
const form = reactive({})

const destName = (id) => destinations.value.find((d) => d.destinationId === id)?.name || '-'
const catName = (id) => categories.value.find((c) => c.categoryId === id)?.name || '-'

const openDialog = (row) => {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row || { status: 1, ticketPrice: 0, rating: 4.5 })
  tagsInput.value = tagsText(form.tags).replaceAll(' / ', ',')
  dialogVisible.value = true
}

const save = async () => {
  if (!form.name || !form.destinationId || !form.categoryId) {
    ElMessage.warning('请填写名称、目的地和分类')
    return
  }
  saving.value = true
  try {
    await attractionAdmin.save({ ...form, tags: tagsToJson(tagsInput.value) })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [d, c] = await Promise.all([listDestinations(), listCategories('attraction')])
  destinations.value = d.data
  categories.value = c.data
})
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
