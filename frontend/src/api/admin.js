import request from '@/utils/request'

/** 通用 CRUD 接口生成器（后端统一的 /page、POST、/{id}/status/{status}、DELETE 规范） */
const crud = (base) => ({
  page: (params) => request.get(`${base}/page`, { params }),
  save: (data) => request.post(base, data),
  changeStatus: (id, status) => request.put(`${base}/${id}/status/${status}`),
  remove: (id) => request.delete(`${base}/${id}`),
})

export const attractionAdmin = crud('/admin/attractions')
export const hotelAdmin = crud('/admin/hotels')
export const restaurantAdmin = crud('/admin/restaurants')
export const newsAdmin = crud('/admin/news')
export const destinationAdmin = crud('/admin/destinations')

/** 路线（含行程明细，接口不通用） */
export const routeAdmin = {
  page: (params) => request.get('/admin/routes/page', { params }),
  detail: (id) => request.get(`/admin/routes/${id}`),
  save: (data) => request.post('/admin/routes', data),
  remove: (id) => request.delete(`/admin/routes/${id}`),
}

/** 用户管理 */
export const userAdmin = {
  page: (params) => request.get('/admin/users/page', { params }),
  changeStatus: (id, status) => request.put(`/admin/users/${id}/status/${status}`),
  resetPassword: (id) => request.put(`/admin/users/${id}/password/reset`),
  remove: (id) => request.delete(`/admin/users/${id}`),
}

/** AI 智能体配置（多协议供应商 + 模型参数） */
export const agentConfigAdmin = {
  page: (params) => request.get('/admin/agents/page', { params }),
  save: (data) => request.post('/admin/agents', data),
  changeStatus: (id, status) => request.put(`/admin/agents/${id}/status/${status}`),
  setDefault: (id) => request.put(`/admin/agents/${id}/default`),
  remove: (id) => request.delete(`/admin/agents/${id}`),
  test: (id) => request.post(`/admin/agents/${id}/test`),
}

/** 行为日志 */
export const logAdmin = {
  page: (params) => request.get('/admin/logs/page', { params }),
  clear: (days) => request.delete('/admin/logs', { params: { days } }),
}

/** 管理员个人信息 */
export const adminInfoApi = {
  info: () => request.get('/admin/info'),
  update: (data) => request.put('/admin/info', data),
  changePassword: (data) => request.put('/admin/password', data),
}

/** 系统配置（登录过期时间、注册开关等，保存后立即生效） */
export const systemConfigAdmin = {
  list: () => request.get('/admin/configs'),
  update: (data) => request.put('/admin/configs', data),
}
