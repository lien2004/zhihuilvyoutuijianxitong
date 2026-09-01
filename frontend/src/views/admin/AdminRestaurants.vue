<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="名称">
          <el-input v-model="query.keyword" placeholder="餐厅名称" clearable @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="目的地">
          <el-select v-model="query.destinationId" placeholder="全部" clearable style="width: 130px" @change="search">
            <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
          </el-select>
        </el-form-item>
        <el-form-item label="菜系">
          <el-select v-model="query.categoryId" placeholder="全部" clearable style="width: 120px" @change="search">
            <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.categoryId" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button type="success" @click="openDialog()">新增餐厅</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="restaurantId" label="ID" width="60" />
        <el-table-column prop="name" label="餐厅名称" min-width="170" />
        <el-table-column label="目的地" width="90">
          <template #default="{ row }">{{ destName(row.destinationId) }}</template>
        </el-table-column>
        <el-table-column label="菜系" width="90">
          <template #default="{ row }">{{ catName(row.categoryId) }}</template>
        </el-table-column>
        <el-table-column label="人均" width="90">
          <template #default="{ row }">¥{{ row.avgPrice }}</template>
        </el-table-column>
        <el-table-column prop="rating" label="评分" width="70" />
        <el-table-column prop="phone" label="电话" width="130" />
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

    <el-dialog v-model="dialogVisible" :title="form.restaurantId ? '编辑餐厅' : '新增餐厅'" width="640px">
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
            <el-form-item label="菜系" required>
              <el-select v-model="form.categoryId" style="width: 100%">
                <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.categoryId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="人均消费"><el-input-number v-model="form.avgPrice" :min="0" :precision="2" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="评分"><el-input-number v-model="form.rating" :min="0" :max="5" :step="0.1" :precision="1" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="地址"><el-input v-model="form.address" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="图片URL"><el-input v-model="form.imageUrl" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="标签"><el-input v-model="tagsInput" placeholder="多个用逗号分隔" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item></el-col>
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
import { restaurantAdmin } from '@/api/admin'
import { listCategories, listDestinations } from '@/api/travel'
import { useAdminTable } from '@/composables/useAdminTable'
import { tagsToJson, tagsText } from '@/utils/format'

const { loading, list, total, query, load, search, remove, toggleStatus } =
  useAdminTable(restaurantAdmin, 'restaurantId')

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
  Object.assign(form, row || { status: 1, avgPrice: 50, rating: 4.5 })
  tagsInput.value = tagsText(form.tags).replaceAll(' / ', ',')
  dialogVisible.value = true
}

const save = async () => {
  if (!form.name || !form.destinationId || !form.categoryId) {
    ElMessage.warning('请填写名称、目的地和菜系')
    return
  }
  saving.value = true
  try {
    await restaurantAdmin.save({ ...form, tags: tagsToJson(tagsInput.value) })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [d, c] = await Promise.all([listDestinations(), listCategories('restaurant')])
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
