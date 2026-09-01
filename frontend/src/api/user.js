import request from '@/utils/request'

// ==================== 收藏 ====================

/** 收藏 / 取消收藏（切换），返回 { favorited } */
export const toggleFavorite = (itemType, itemId) =>
  request.post(`/favorites/${itemType}/${itemId}/toggle`)

/** 查询是否已收藏 */
export const favoriteStatus = (itemType, itemId) =>
  request.get('/favorites/status', { params: { itemType, itemId } })

/** 我的收藏分页 */
export const myFavorites = (params) => request.get('/favorites/list', { params })

// ==================== 评价 ====================

/** 某对象的评价分页（公开） */
export const pageReviews = (params) => request.get('/reviews', { params })

/** 提交评价（需登录，进入待审核） */
export const submitReview = (data) => request.post('/reviews', data)
