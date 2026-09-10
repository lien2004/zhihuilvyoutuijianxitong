<template>
  <el-row :gutter="16" v-loading="loading">
    <!-- 基本信息 -->
    <el-col :xs="24" :md="14">
      <el-card shadow="never">
        <template #header><b>基本信息</b></template>
        <el-form :model="form" label-width="90px" class="profile-form">
          <el-form-item label="账号">
            <el-input :model-value="form.username" disabled />
          </el-form-item>
          <el-form-item label="角色">
            <el-tag :type="form.role === 'super' ? 'danger' : 'warning'">
              {{ form.role === 'super' ? '超级管理员' : '管理员' }}
            </el-tag>
          </el-form-item>
          <el-form-item label="昵称">
            <el-input v-model="form.nickname" placeholder="展示昵称" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" placeholder="admin@example.com" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" placeholder="11 位手机号" />
          </el-form-item>
          <el-form-item label="头像地址">
            <el-input v-model="form.avatar" placeholder="头像图片 URL（可选）" />
          </el-form-item>
          <el-form-item label="最后登录">
            <span class="last-login">{{ form.lastLoginTime || '-' }}</span>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-col>

    <!-- 修改密码 -->
    <el-col :xs="24" :md="10">
      <el-card shadow="never">
        <template #header><b>修改密码</b></template>
        <el-form :model="pwd" label-width="90px">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="当前登录密码" />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="6-32 位" />
          </el-form-item>
          <el-form-item label="确认新密码">
            <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
          </el-form-item>
          <el-form-item>
            <el-button type="warning" :loading="changingPwd" @click="changePwd">修改密码</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminInfoApi } from '@/api/admin'

const loading = ref(false)
const saving = ref(false)
const changingPwd = ref(false)

const form = reactive({
  username: '', role: '', nickname: '', email: '', phone: '', avatar: '', lastLoginTime: '',
})
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })

const load = async () => {
  loading.value = true
  try {
    const res = await adminInfoApi.info()
    Object.assign(form, res.data || {})
  } finally {
    loading.value = false
  }
}

const save = async () => {
  saving.value = true
  try {
    await adminInfoApi.update({
      nickname: form.nickname, email: form.email, phone: form.phone, avatar: form.avatar,
    })
    ElMessage.success('个人信息已更新')
  } finally {
    saving.value = false
  }
}

const changePwd = async () => {
  if (!pwd.oldPassword || !pwd.newPassword) {
    ElMessage.warning('请填写原密码与新密码')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  if (pwd.newPassword.length < 6 || pwd.newPassword.length > 32) {
    ElMessage.warning('新密码长度须为 6-32 位')
    return
  }
  changingPwd.value = true
  try {
    await adminInfoApi.changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
    ElMessage.success('密码修改成功，下次登录请使用新密码')
    pwd.oldPassword = pwd.newPassword = pwd.confirm = ''
  } finally {
    changingPwd.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.last-login {
  color: #909399;
  font-size: 13px;
}
</style>
