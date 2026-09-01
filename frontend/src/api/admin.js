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
