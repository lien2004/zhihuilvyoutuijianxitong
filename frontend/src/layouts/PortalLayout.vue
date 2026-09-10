<template>
  <el-container class="portal">
    <el-header class="portal-header">
      <div class="header-inner">
        <div class="logo" @click="$router.push('/')">
          <el-icon :size="26" color="#409eff"><Guide /></el-icon>
          <span class="logo-text">智慧游</span>
        </div>

        <el-menu mode="horizontal" :default-active="activeMenu" router class="nav-menu" :ellipsis="false">
          <el-menu-item index="/">首页</el-menu-item>
          <el-menu-item index="/attractions">旅游景点</el-menu-item>
          <el-menu-item index="/routes">旅游路线</el-menu-item>
          <el-menu-item index="/hotels">酒店信息</el-menu-item>
          <el-menu-item index="/restaurants">餐饮美食</el-menu-item>
          <el-menu-item index="/news">旅游资讯</el-menu-item>
          <el-menu-item index="/notes">旅游攻略</el-menu-item>
        </el-menu>

        <div class="header-right">
          <el-tooltip v-if="userStore.isLoggedIn" content="全国旅游景点数据大屏" placement="bottom">
            <button class="screen-btn" @click="$router.push('/screen')">
              <el-icon><DataAnalysis /></el-icon>&nbsp;数据大屏
            </button>
          </el-tooltip>
          <div v-if="userStore.isLoggedIn && locationText" class="loc-chip" :title="locationDetail">
            <el-icon><Location /></el-icon>&nbsp;{{ locationText }}
          </div>
          <template v-if="userStore.isLoggedIn">
            <el-dropdown>
              <span class="user-name">
                <el-avatar :size="30">{{ userStore.username.charAt(0).toUpperCase() }}</el-avatar>
                {{ userStore.username }}
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item divided @click="$router.push('/profile/info')">个人中心</el-dropdown-item>
                  <el-dropdown-item v-if="userStore.isAdmin" divided @click="$router.push('/admin/dashboard')">进入后台</el-dropdown-item>
                  <el-dropdown-item divided @click="logout">退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <el-button text @click="$router.push('/login')">登录</el-button>
            <el-button type="primary" @click="$router.push('/register')">注册</el-button>
          </template>
        </div>
      </div>
    </el-header>

    <el-main class="portal-main">
      <router-view />
    </el-main>

    <el-footer class="portal-footer">
      智慧旅游推荐系统
    </el-footer>

    <!-- 全局 AI 助手悬浮球（所有页面可用） -->
    <FloatingAgent />
  </el-container>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getLocationByIp, regeoLocation } from '@/api/travel'
import { useLocationStore } from '@/stores/location'
import FloatingAgent from '@/components/FloatingAgent.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const locationStore = useLocationStore()

const activeMenu = computed(() => '/' + (route.path.split('/')[1] || ''))
const locationText = ref('')
const locationDetail = ref('')

// 高德对无法识别的字段会返回 []，过滤掉这类异常值
const pickLoc = (loc) => ['city', 'province'].map((k) => (loc ? loc[k] : '')).find((v) => v && v !== '[]') || ''

// 定位：先 IP 粗定位立即显示，浏览器授权后用 GPS 坐标逆地理精确覆盖
const locate = async () => {
  if (!userStore.isLoggedIn) return
  try {
    const res = await getLocationByIp()
    const loc = res.data
    if (loc && (loc.city || loc.province)) {
      locationText.value = pickLoc(loc)
      locationDetail.value = `IP定位：${loc.province || ''} ${loc.city || ''}`
      locationStore.setLocation({ city: loc.city, province: loc.province, source: 'ip' })
    }
  } catch { /* 定位失败静默 */ }

  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        try {
          const res = await regeoLocation(pos.coords.longitude, pos.coords.latitude)
          const loc = res.data
          if (loc && (loc.city || loc.province)) {
            locationText.value = pickLoc(loc)
            locationDetail.value = `GPS定位：${loc.province || ''} ${loc.city || ''}`
            locationStore.setLocation({ lng: pos.coords.longitude, lat: pos.coords.latitude,
              city: loc.city, province: loc.province, source: 'gps' })
          }
        } catch { /* 逆地理失败保留 IP 结果 */ }
      },
      () => { /* 用户拒绝授权，保留 IP 定位结果 */ },
      { timeout: 8000 }
    )
  }
}

const logout = () => {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/')
}

onMounted(locate)
</script>

<style scoped>
.portal {
  min-height: 100vh;
}
.portal-header {
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(16px) saturate(160%);
  -webkit-backdrop-filter: blur(16px) saturate(160%);
  border-bottom: 1px solid rgba(255, 255, 255, 0.7);
  box-shadow: 0 4px 24px rgba(31, 64, 161, 0.08);
  padding: 0;
  position: sticky;
  top: 0;
  z-index: 100;
}
.header-inner {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  height: 64px;
  gap: 24px;
}
.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}
.logo-text {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: 1px;
  background: linear-gradient(120deg, #1c3faa, #00b2a9);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}
.nav-menu {
  flex: 1;
  border-bottom: none;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
/* 数据大屏入口（位于定位芯片左侧） */
.screen-btn {
  display: inline-flex;
  align-items: center;
  font-size: 13px;
  color: var(--brand-2);
  background: rgba(47, 111, 228, 0.08);
  border: 1px solid rgba(47, 111, 228, 0.2);
  border-radius: 999px;
  padding: 5px 14px;
  white-space: nowrap;
  cursor: pointer;
  transition: background 0.2s, color 0.2s;
}
.screen-btn:hover {
  background: rgba(47, 111, 228, 0.16);
}
.loc-chip {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #2f6fe4;
  background: rgba(47, 111, 228, 0.08);
  border: 1px solid rgba(47, 111, 228, 0.2);
  border-radius: 999px;
  padding: 5px 14px;
  white-space: nowrap;
}
.user-name {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  font-size: 14px;
  color: #303133;
  outline: none;
}
.portal-main {
  padding: 0;
}
.portal-footer {
  text-align: center;
  color: #8ea3c4;
  font-size: 13px;
  background: rgba(255, 255, 255, 0.6);
  backdrop-filter: blur(12px);
  border-top: 1px solid rgba(255, 255, 255, 0.7);
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
