import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

/**
 * 后台管理列表页通用逻辑：分页查询 / 删除 / 上下架切换
 * @param api    api/admin.js 中导出的 crud 接口
 * @param idKey  行数据主键字段名，如 attractionId
 * @param defaultQuery  额外查询参数默认值
 */
export function useAdminTable(api, idKey, defaultQuery = {}) {
  const loading = ref(false)
  const list = ref([])
  const total = ref(0)
  const query = reactive({ page: 1, size: 10, ...defaultQuery })

  const load = async () => {
    loading.value = true
    try {
      const res = await api.page(query)
      list.value = res.data.records
      total.value = Number(res.data.total)
    } finally {
      loading.value = false
    }
  }

  const search = () => {
    query.page = 1
    load()
  }

  const remove = (row, name) => {
    ElMessageBox.confirm(`确定删除「${name}」吗？删除后不可恢复。`, '删除确认', { type: 'warning' })
      .then(async () => {
        await api.remove(row[idKey])
        ElMessage.success('删除成功')
        load()
      })
      .catch(() => {})
  }

  const toggleStatus = async (row, val) => {
    await api.changeStatus(row[idKey], val)
    row.status = val
    ElMessage.success(val === 1 ? '已上架' : '已下架')
  }

  onMounted(load)
  return { loading, list, total, query, load, search, remove, toggleStatus }
}
