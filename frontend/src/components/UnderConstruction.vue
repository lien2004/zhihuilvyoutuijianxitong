<template>
  <div class="uc">
    <el-empty :description="desc">
      <template #image>
        <el-icon :size="64" color="#c0c4cc"><Box /></el-icon>
      </template>
      <h3>{{ title }}</h3>
      <p class="uc-desc">{{ desc }}</p>
    </el-empty>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '功能开发中' },
  desc: { type: String, default: '该模块将在后续开发阶段实现' },
})
</script>

<style scoped>
.uc {
  padding: 60px 0;
  text-align: center;
}
.uc-desc {
  color: #909399;
  font-size: 14px;
}
</style>
