<template>
  <div class="auth-page">
    <el-card class="auth-card" shadow="always">
      <h2 class="auth-title">注册账号</h2>
      <p class="auth-sub">加入智慧游，开启个性化旅行</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名（4-20位字母/数字/下划线）" :prefix-icon="User" clearable />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码（6-32位）" :prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码" :prefix-icon="Lock" show-password />
        </el-form-item>
        <el-form-item prop="email">
          <el-input v-model="form.email" placeholder="邮箱（选填）" :prefix-icon="Message" clearable />
        </el-form-item>
        <el-form-item prop="phone">
          <el-input v-model="form.phone" placeholder="手机号（选填）" :prefix-icon="Iphone" clearable />
        </el-form-item>

        <el-divider style="margin: 14px 0">旅游偏好（选填，让推荐更懂你）</el-divider>
        <el-form-item prop="preferredType">
          <el-select v-model="pref.preferredType" multiple placeholder="感兴趣的景点类型（可多选）" style="width: 100%" size="default">
            <el-option v-for="c in categories" :key="c.categoryId" :label="c.name" :value="c.name" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-radio-group v-model="pref.budgetLevel" size="default">
            <el-radio-button :value="1">💰 经济</el-radio-button>
            <el-radio-button :value="2">⚖️ 适中</el-radio-button>
            <el-radio-button :value="3">✨ 品质</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-radio-group v-model="pref.travelStyle" size="default">
            <el-radio-button value="自由行">🚄 自由行</el-radio-button>
            <el-radio-button value="跟团游">🚌 跟团游</el-radio-button>
            <el-radio-button value="自驾游">🚗 自驾游</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
 注 册
        </el-button>
        <div class="auth-links">
          <span>已有账号？<router-link to="/login" class="link">去登录</router-link></span>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Message, Iphone } from '@element-plus/icons-vue'
import { register } from '@/api/auth'
import { listCategories } from '@/api/travel'

const router = useRouter()
const formRef = ref(null)
const loading = ref(false)
const categories = ref([])
const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: '',
})
// 旅游偏好：注册即采集，作为个性化推荐的画像初值
const pref = reactive({ preferredType: [], budgetLevel: 2, travelStyle: '自由行' })

onMounted(async () => {
  try {
    const c = await listCategories('attraction')
    categories.value = c.data || []
  } catch { /* 分类加载失败不阻塞注册 */ }
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '用户名须为4-20位字母、数字或下划线', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '密码长度须为6-32位', trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_, value, callback) =>
        value === form.password ? callback() : callback(new Error('两次输入的密码不一致')),
      trigger: 'blur',
    },
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
}

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await register({
        username: form.username,
        password: form.password,
        email: form.email,
        phone: form.phone,
        preferredType: pref.preferredType.join(','),
        budgetLevel: pref.budgetLevel,
        travelStyle: pref.travelStyle,
      })
      ElMessage.success('注册成功，请登录')
      router.push('/login')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
  background: linear-gradient(135deg, #1c3faa 0%, #2f6fe4 55%, #00b2a9 130%);
}
.auth-page::before,
.auth-page::after {
  content: '';
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  opacity: 0.5;
  animation: floatBlob 12s ease-in-out infinite alternate;
}
.auth-page::before {
  width: 420px;
  height: 420px;
  background: #00e0ff;
  top: -120px;
  right: -80px;
}
.auth-page::after {
  width: 520px;
  height: 520px;
  background: #ff7d5a;
  bottom: -180px;
  left: -120px;
  animation-delay: -6s;
}
@keyframes floatBlob {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(-50px, 40px) scale(1.15); }
}
.auth-card {
  width: 460px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.82) !important;
  backdrop-filter: blur(18px) saturate(160%);
  position: relative;
  z-index: 2;
}
.auth-title {
  text-align: center;
  margin: 8px 0 4px;
}
.auth-sub {
  text-align: center;
  color: #909399;
  font-size: 13px;
  margin: 0 0 12px;
}
.auth-btn {
  width: 100%;
  margin-top: 4px;
}
.auth-links {
  margin-top: 14px;
  text-align: center;
  font-size: 13px;
  color: #909399;
}
.link {
  color: #409eff;
}
</style>
