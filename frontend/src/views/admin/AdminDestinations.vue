<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="名称">
          <el-input v-model="query.keyword" placeholder="目的地名称" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openDialog()">新增目的地</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="destinationId" label="ID" width="70" />
        <el-table-column prop="name" label="名称" width="120" />
        <el-table-column prop="province" label="省份" width="110" />
        <el-table-column prop="city" label="城市" width="110" />
        <el-table-column prop="district" label="区/县" width="110" />
        <el-table-column label="标签" min-width="150">
          <template #default="{ row }">{{ tagsText(row.tags) }}</template>
        </el-table-column>
        <el-table-column prop="description" label="描述" min-width="220" show-overflow-tooltip />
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

    <el-dialog v-model="dialogVisible" :title="form.destinationId ? '编辑目的地' : '新增目的地'" width="560px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="名称" required><el-input v-model="form.name" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="省份"><el-input v-model="form.province" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="城市"><el-input v-model="form.city" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="区/县"><el-input v-model="form.district" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="标签"><el-input v-model="tagsInput" placeholder="多个用逗号分隔" /></el-form-item>
        <el-form-item label="图片URL"><el-input v-model="form.imageUrl" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { destinationAdmin } from '@/api/admin'
import { useAdminTable } from '@/composables/useAdminTable'
import { tagsToJson, tagsText } from '@/utils/format'

const { loading, list, total, query, load, search, remove } =
  useAdminTable(destinationAdmin, 'destinationId')

const dialogVisible = ref(false)
const saving = ref(false)
const tagsInput = ref('')
const form = reactive({})

const openDialog = (row) => {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row || {})
  tagsInput.value = tagsText(form.tags).replaceAll(' / ', ',')
  dialogVisible.value = true
}

const save = async () => {
  if (!form.name) {
    ElMessage.warning('请填写目的地名称')
    return
  }
  saving.value = true
  try {
    await destinationAdmin.save({ ...form, tags: tagsToJson(tagsInput.value) })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
