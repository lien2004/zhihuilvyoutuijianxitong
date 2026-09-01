import request from '@/utils/request'

/** 首页"为你推荐"（登录个性化，未登录热门兜底） */
export const getRecommend = (limit = 8) => request.get('/recommend/hot', { params: { limit } })

/** 详情页"看了又看" */
export const getSimilar = (attractionId, limit = 4) =>
  request.get(`/recommend/similar/${attractionId}`, { params: { limit } })

/** 点击推荐位回写（用于点击率统计） */
export const clickRecommend = (recommendationId) =>
  request.post(`/recommend/${recommendationId}/click`)
