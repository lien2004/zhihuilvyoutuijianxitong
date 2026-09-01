<template>
  <div class="reviews">
    <div class="reviews-head">
      <h3 class="card-title" style="margin: 0">评价（{{ total }}）</h3>
      <el-rate v-model="form.rating" allow-half />
    </div>

    <!-- 发表评价 -->
    <template v-if="userStore.isLoggedIn">
      <el-input v-model="form.content" type="textarea" :rows="3" maxlength="500"
                placeholder="分享你的真实体验…（提交后需管理员审核通过才会展示）" />
      <div style="margin-top: 10px; text-align: right">
        <el-button type="primary" :loading="submitting" @click="submit">提交评价</el-button>
      </div>
    </template>
    <el-alert v-else type="info" :closable="false"
              title="登录后即可发表评价" style="margin-bottom: 16px" />

    <!-- 评价列表 -->
    <div v-loading="loading" style="min-height: 60px">
      <div v-for="item in list" :key="item.reviewId" class="review-item">
        <el-avatar :size="36" style="background:#409eff; flex-shrink:0">
          {{ String(item.username || '匿').charAt(0).toUpperCase() }}
        </el-avatar>
        <div class="review-body">
          <div class="review-meta">
            <span class="review-user">{{ item.username }}</span>
            <el-rate :model-value="Number(item.rating)" disabled allow-half size="small" />
            <span class="review-time">{{ (item.createTime || '').substring(0, 16) }}</span>
          </div>
          <p class="review-content">{{ item.content || '该用户没有填写评价内容' }}</p>
        </div>
      </div>
      <el-empty v-if="!loading && list.length === 0" description="暂无评价，快来抢沙发" :image-size="70" />
    </div>

    <div v-if="total > query.size" class="pager">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="query.size"
                     v-model:current-page="query.page" @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { pageReviews, submitReview } from '@/api/user'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  itemType: { type: String, required: true },
  itemId: { type: [Number, String], required: true },
})

const emit = defineEmits(['loaded'])

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ page: 1, size: 5 })
const form = reactive({ rating: 5, content: '' })

const load = async () => {
  loading.value = true
  try {
    const res = await pageReviews({ ...query, itemType: props.itemType, itemId: props.itemId })
    list.value = res.data.records
    total.value = Number(res.data.total)
    emit('loaded', total.value)
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  if (!form.content.trim()) {
    ElMessage.warning('请填写评价内容')
    return
  }
  submitting.value = true
  try {
    await submitReview({ itemType: props.itemType, itemId: Number(props.itemId), rating: form.rating, content: form.content })
    ElMessage.success('提交成功，待管理员审核通过后展示')
    form.content = ''
  } finally {
    submitting.value = false
  }
}

// itemId 由父页面异步加载（初始为 undefined），等有值再请求，避免缺参报错
watch(() => props.itemId, (id) => {
  if (id !== undefined && id !== null && id !== '') {
    query.page = 1
    load()
  }
}, { immediate: true })
</script>

<style scoped>
.reviews-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.review-item {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid #f0f0f0;
}
.review-meta {
  display: flex;
  align-items: center;
  gap: 10px;
}
.review-user {
  font-weight: 600;
  font-size: 14px;
}
.review-time {
  color: #c0c4cc;
  font-size: 12px;
}
.review-content {
  margin: 6px 0 0;
  color: #606266;
  font-size: 14px;
  line-height: 1.7;
}
</style>
