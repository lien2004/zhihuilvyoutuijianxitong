<template>
  <div class="auth-page">
    <el-card class="auth-card" shadow="always">
      <h2 class="auth-title">智游天下</h2>
      <p class="auth-sub">智慧旅游推荐系统</p>

      <el-tabs v-model="activeTab">
        <el-tab-pane label="用户登录" name="user" />
        <el-tab-pane label="管理员登录" name="admin" />
      </el-tabs>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="用户名" :prefix-icon="User" clearable />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="form.password" type="password" placeholder="密码" :prefix-icon="Lock" show-password
                    @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" size="large" class="auth-btn" :loading="loading" @click="submit">
          登 录
        </el-button>
        <div class="auth-links">
          <span>还没有账号？<router-link to="/register" class="link">立即注册</router-link></span>
        </div>
      </el-form>

      <el-alert v-if="activeTab === 'admin'" type="info" :closable="false" show-icon
                title="演示管理员账号：admin / admin123" style="margin-top: 12px" />
      <el-alert v-else type="info" :closable="false" show-icon
                title="演示用户账号：test / 123456" style="margin-top: 12px" />
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { login } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('user')
const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

const submit = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      const res = await login({ ...form, userType: activeTab.value })
      userStore.setLogin(res.data)
      ElMessage.success('登录成功')
      const redirect = route.query.redirect
      if (redirect) {
        router.push(redirect)
      } else {
        router.push(activeTab.value === 'admin' ? '/admin/dashboard' : '/')
      }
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
/* 动态光晕 */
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
  left: -80px;
}
.auth-page::after {
  width: 520px;
  height: 520px;
  background: #ff7d5a;
  bottom: -180px;
  right: -120px;
  animation-delay: -6s;
}
@keyframes floatBlob {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(50px, 40px) scale(1.15); }
}
.auth-card {
  width: 400px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.82) !important;
  backdrop-filter: blur(18px) saturate(160%);
  position: relative;
  z-index: 2;
}
.auth-title {
  text-align: center;
  margin: 8px 0 4px;
  color: #303133;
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
