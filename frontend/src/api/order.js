import request from '@/utils/request'

// ==================== 门票订单（用户端） ====================

/** 创建门票订单，返回 { orderId, orderNo, amount, expireTime } */
export const createTicketOrder = (data) => request.post('/orders', data)

/** 我的订单分页 */
export const myOrders = (params) => request.get('/orders/my', { params })

/** 模拟支付 */
export const payOrder = (id) => request.post(`/orders/${id}/pay`)

/** 取消订单 */
export const cancelOrder = (id) => request.post(`/orders/${id}/cancel`)

// ==================== 酒店预订（用户端） ====================

/** 创建预订，返回 { bookingId, bookingNo, nights, totalAmount } */
export const createBooking = (data) => request.post('/bookings', data)

/** 我的预订分页 */
export const myBookings = (params) => request.get('/bookings/my', { params })

/** 模拟支付（支付后变为已确认） */
export const payBooking = (id) => request.post(`/bookings/${id}/pay`)

/** 取消预订 */
export const cancelBooking = (id) => request.post(`/bookings/${id}/cancel`)

// ==================== 管理端 ====================

/** 管理端订单分页 */
export const adminOrders = (params) => request.get('/admin/orders/page', { params })

/** 管理端订单状态变更：0->2 取消 / 1->3 完成 */
export const adminChangeOrderStatus = (id, status) =>
  request.put(`/admin/orders/${id}/status/${status}`)

/** 管理端预订分页 */
export const adminBookings = (params) => request.get('/admin/bookings/page', { params })

/** 管理端预订状态变更：0->1 确认 / 1->3 完成 / 0、1->2 取消 */
export const adminChangeBookingStatus = (id, status) =>
  request.put(`/admin/bookings/${id}/status/${status}`)
