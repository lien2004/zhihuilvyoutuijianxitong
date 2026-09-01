<template>
  <div class="page-container" style="max-width: 860px">
    <el-card shadow="never">
      <template #header>
        <b>✍️ {{ isAi ? '发布 AI 生成的攻略' : '写攻略' }}</b>
      </template>
      <el-form label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="攻略标题" />
        </el-form-item>
        <el-form-item label="关联目的地">
          <el-select v-model="form.destinationId" placeholder="可不关联" clearable filterable style="width: 240px">
            <el-option v-for="d in destinations" :key="d.destinationId" :label="d.name" :value="d.destinationId" />
          </el-select>
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="tagsInput" placeholder="多个用逗号分隔，如：成都,美食,三日游" />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input v-model="form.content" type="textarea" :rows="16" placeholder="分享你的旅行故事、行程安排和实用建议…" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="publishing" @click="publish">立即发布</el-button>
          <el-button size="large" @click="$router.push('/notes')">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listDestinations, publishNote } from '@/api/travel'
import { tagsToJson } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const destinations = ref([])
const publishing = ref(false)
const tagsInput = ref('')

// AI 生成入口：预填标题/内容
const isAi = computed(() => route.query.ai === '1')
const form = reactive({
  title: route.query.title || '',
  content: route.query.content || '',
  destinationId: null,
})

const publish = async () => {
  if (!form.title.trim() || !form.content.trim()) {
    ElMessage.warning('请填写标题和正文')
    return
  }
  publishing.value = true
  try {
    const res = await publishNote({ ...form, tags: tagsToJson(tagsInput.value), status: 1 })
    ElMessage.success('攻略发布成功！')
    router.push(`/notes/${res.data.noteId}`)
  } finally { publishing.value = false }
}

onMounted(async () => {
  const res = await listDestinations()
  destinations.value = res.data
  const dest = destinations.value.find((d) => d.name === route.query.dest)
  if (dest) form.destinationId = dest.destinationId
})
</script>
