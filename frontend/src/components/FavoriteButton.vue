<template>
  <el-button :type="favorited ? 'warning' : 'default'" round @click="toggle">
    <el-icon><StarFilled v-if="favorited" /><Star v-else /></el-icon>&nbsp;
    {{ favorited ? '已收藏' : '收藏' }}
  </el-button>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { favoriteStatus, toggleFavorite } from '@/api/user'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  itemType: { type: String, required: true },
  itemId: { type: [Number, String], required: true },
})

const router = useRouter()
const userStore = useUserStore()
const favorited = ref(false)

const loadStatus = async () => {
  try {
    const res = await favoriteStatus(props.itemType, props.itemId)
    favorited.value = res.data.favorited
  } catch { /* 忽略 */ }
}

// itemId 由父页面异步加载（初始为 undefined），等有值再请求，避免缺参报错。
// 注意：loadStatus 必须声明在本 watch 之前——immediate:true 会在 setup 阶段同步执行回调，
// 若声明在后会触发 TDZ ReferenceError（v-if 内挂载时 itemId 已就绪即复现）
watch(() => props.itemId, (id) => {
  if ((id !== undefined && id !== null && id !== '') && userStore.isLoggedIn) {
    loadStatus()
  }
}, { immediate: true })

const toggle = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
    return
  }
  const res = await toggleFavorite(props.itemType, props.itemId)
  favorited.value = res.data.favorited
  ElMessage.success(favorited.value ? '已加入我的收藏' : '已取消收藏')
}
</script>
