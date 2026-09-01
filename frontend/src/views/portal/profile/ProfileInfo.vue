<template>
  <div v-loading="loading">
    <h3 class="card-title">个人资料</h3>
    <el-form :model="form" label-width="80px" style="max-width: 460px">
      <el-form-item label="用户名">
        <el-input :model-value="userStore.username" disabled />
      </el-form-item>
      <el-form-item label="邮箱">
        <el-input v-model="form.email" placeholder="请输入邮箱" />
      </el-form-item>
      <el-form-item label="手机号">
        <el-input v-model="form.phone" placeholder="请输入手机号" />
      </el-form-item>
      <el-form-item label="性别">
        <el-radio-group v-model="form.gender">
          <el-radio :value="0">女</el-radio>
          <el-radio :value="1">男</el-radio>
          <el-radio :value="2">保密</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
      </el-form-item>
    </el-form>

    <el-divider />
    <h3 class="card-title">旅游偏好（推荐依据）</h3>
    <el-form :model="pref" label-width="80px" style="max-width: 460px">
      <el-form-item label="偏好类型">
        <el-select v-model="pref.preferredType" multiple placeholder="可选择多个" style="width: 100%">
          <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.name" />
        </el-select>
      </el-form-item>
      <el-form-item label="消费水平">
        <el-radio-group v-model="pref.budgetLevel">
          <el-radio :value="1">经济</el-radio>
          <el-radio :value="2">适中</el-radio>
          <el-radio :value="3">品质</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="出行方式">
        <el-select v-model="pref.travelStyle" placeholder="请选择" clearable style="width: 100%">
          <el-option label="自由行" value="自由行" />
          <el-option label="跟团游" value="跟团游" />
          <el-option label="自驾游" value="自驾游" />
        </el-select>
      </el-form-item>
      <el-form-item label="偏好季节">
        <el-select v-model="pref.preferredSeason" placeholder="请选择" clearable style="width: 100%">
          <el-option v-for="s in ['春', '夏', '秋', '冬']" :key="s" :label="s" :value="s" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="savingPref" @click="submitPreference">保存偏好</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPreference, getUserInfo, savePreference, updateProfile } from '@/api/auth'
import { listCategories } from '@/api/travel'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const loading = ref(false)
const saving = ref(false)
const savingPref = ref(false)
const categories = ref([])

const form = reactive({ email: '', phone: '', gender: 2 })
const pref = reactive({ preferredType: [], budgetLevel: 2, travelStyle: '', preferredSeason: '' })

onMounted(async () => {
  loading.value = true
  try {
    const [info, p, c] = await Promise.all([getUserInfo(), getPreference(), listCategories('attraction')])
    Object.assign(form, { email: info.data.email, phone: info.data.phone, gender: info.data.gender ?? 2 })
    pref.preferredType = p.data.preferredType ? p.data.preferredType.split(',') : []
    pref.budgetLevel = p.data.budgetLevel ?? 2
    pref.travelStyle = p.data.travelStyle || ''
    pref.preferredSeason = p.data.preferredSeason || ''
    categories.value = c.data
  } finally {
    loading.value = false
  }
})

const save = () => {
  saving.value = true
  updateProfile(form).then(() => ElMessage.success('资料已更新')).finally(() => (saving.value = false))
}

const submitPreference = () => {
  savingPref.value = true
  savePreference({ ...pref, preferredType: pref.preferredType.join(',') })
    .then(() => ElMessage.success('偏好已保存，推荐将更精准'))
    .finally(() => (savingPref.value = false))
}
</script>
