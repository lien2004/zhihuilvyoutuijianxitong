<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="标题">
          <el-input v-model="query.keyword" placeholder="资讯标题" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px" @change="search">
            <el-option label="已发布" :value="1" />
            <el-option label="已下架" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openDialog()">发布资讯</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="newsId" label="ID" width="60" />
        <el-table-column prop="title" label="标题" min-width="260" show-overflow-tooltip />
        <el-table-column label="标签" min-width="140">
          <template #default="{ row }">{{ tagsText(row.tags) }}</template>
        </el-table-column>
        <el-table-column prop="viewCount" label="浏览量" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '已发布' : '已下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="160" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openDialog(row)">编辑</el-button>
            <el-button text size="small" :type="row.status === 1 ? 'warning' : 'success'"
                       @click="toggleStatus(row, row.status === 1 ? 0 : 1)">
              {{ row.status === 1 ? '下架' : '发布' }}
            </el-button>
            <el-button text type="danger" size="small" @click="remove(row, row.title)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.newsId ? '编辑资讯' : '发布资讯'" width="720px" top="6vh">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="关联目的地">
          <el-select v-model="form.destinationId" placeholder="可不关联" clearable style="width: 220px">
            <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签"><el-input v-model="tagsInput" placeholder="多个用逗号分隔" /></el-form-item>
        <el-form-item label="摘要"><el-input v-model="form.summary" type="textarea" :rows="2" maxlength="300" show-word-limit /></el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="12"
                    placeholder="支持简单 HTML 标签（如 <br/>、<p>），阶段3可替换为富文本编辑器" />
        </el-form-item>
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
import { newsAdmin } from '@/api/admin'
import { listDestinations } from '@/api/travel'
import { useAdminTable } from '@/composables/useAdminTable'
import { tagsToJson, tagsText } from '@/utils/format'

const { loading, list, total, query, load, search, remove, toggleStatus } =
  useAdminTable(newsAdmin, 'newsId')

const destinations = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const tagsInput = ref('')
const form = reactive({})

const openDialog = (row) => {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row || { status: 1 })
  tagsInput.value = tagsText(form.tags).replaceAll(' / ', ',')
  dialogVisible.value = true
}

const save = async () => {
  if (!form.title || !form.content) {
    ElMessage.warning('请填写标题和正文')
    return
  }
  saving.value = true
  try {
    await newsAdmin.save({ ...form, tags: tagsToJson(tagsInput.value) })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const res = await listDestinations()
  destinations.value = res.data
})
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
