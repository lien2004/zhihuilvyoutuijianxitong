<template>
  <div>
    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="用户名/邮箱/手机号" clearable
                    @keyup.enter="search" @clear="search" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px" @change="search">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="userId" label="ID" width="70" />
        <el-table-column prop="username" label="用户名" width="140" />
        <el-table-column prop="email" label="邮箱" min-width="160" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="性别" width="80">
          <template #default="{ row }">{{ ['', '男', '女', '保密'][row.gender + 1] || '保密' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch :model-value="row.status" :active-value="1" :inactive-value="0"
                       @change="(v) => changeStatus(row, v)" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="160" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button text type="warning" size="small" @click="resetPassword(row)">重置密码</el-button>
            <el-button text type="danger" size="small" @click="remove(row, row.username)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="prev, pager, next, total" :total="total"
                       :page-size="query.size" v-model:current-page="query.page" @current-change="load" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { userAdmin } from '@/api/admin'
import { useAdminTable } from '@/composables/useAdminTable'

const { loading, list, total, query, load, search, remove } = useAdminTable(userAdmin, 'userId')

const changeStatus = async (row, val) => {
  await userAdmin.changeStatus(row.userId, val)
  row.status = val
  ElMessage.success(val === 1 ? '已启用' : '已禁用')
}

const resetPassword = (row) => {
  ElMessageBox.confirm(`确定将用户「${row.username}」的密码重置为 123456 吗？`, '重置确认', { type: 'warning' })
    .then(async () => {
      await userAdmin.resetPassword(row.userId)
      ElMessage.success('密码已重置为 123456')
    })
    .catch(() => {})
}
</script>

<style scoped>
.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
