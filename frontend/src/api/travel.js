import request from '@/utils/request'

/** 景点分页查询 */
export const pageAttractions = (params) => request.get('/attractions/page', { params })

/** 热门景点 */
export const hotAttractions = (limit = 8) => request.get('/attractions/hot', { params: { limit } })

/** 首页轮播大图（知名景点优先） */
export const bannerAttractions = (limit = 5) => request.get('/attractions/banner', { params: { limit } })

/** 景点详情 */
export const getAttraction = (id) => request.get(`/attractions/${id}`)

/** 酒店分页查询 */
export const pageHotels = (params) => request.get('/hotels/page', { params })

/** 酒店详情 */
export const getHotel = (id) => request.get(`/hotels/${id}`)

/** 景点附近的酒店（同城、按直线距离排序，含价格与星级） */
export const getNearbyHotels = (attractionId, limit = 6) =>
  request.get('/hotels/nearby', { params: { attractionId, limit } })

/** 餐饮分页查询 */
export const pageRestaurants = (params) => request.get('/restaurants/page', { params })

/** 餐厅详情 */
export const getRestaurant = (id) => request.get(`/restaurants/${id}`)

/** 景点附近的美食（同城、按直线距离排序，含人均与菜系） */
export const getNearbyRestaurants = (attractionId, limit = 6) =>
  request.get('/restaurants/nearby', { params: { attractionId, limit } })

/** 酒店附近的美食（同城、按直线距离排序） */
export const getNearbyRestaurantsByHotel = (hotelId, limit = 6) =>
  request.get('/restaurants/nearby-hotel', { params: { hotelId, limit } })

/** 资讯分页查询 */
export const pageNews = (params) => request.get('/news/page', { params })

/** 资讯详情 */
export const getNews = (id) => request.get(`/news/${id}`)

/** 路线分页查询（已发布） */
export const pageRoutes = (params) => request.get('/routes/page', { params })

/** 路线详情（含逐日行程） */
export const getRoute = (id) => request.get(`/routes/${id}`)

/** AI 一键生成路线（确定性落库，返回 { routeId, title, days }；生成较慢，超时放宽） */
export const aiGenerateRoute = (data) => request.post('/routes/ai-generate', null, { params: data, timeout: 60000 })

/** 景点实时天气（按经纬度，无坐标返回空） */
export const getAttractionWeather = (id) => request.get(`/attractions/${id}/weather`)

/** 景点详情统计：推荐次数 / 是否想去 / 想去人数 */
export const getAttractionStats = (id) => request.get(`/attractions/${id}/stats`)

/** 想去 / 取消想去 */
export const toggleWant = (id) => request.post(`/attractions/${id}/want`)

/** IP 定位（高德，市级） */
export const getLocationByIp = () => request.get('/location/ip')

/** 浏览器精确定位坐标 -> 省/市 */
export const regeoLocation = (lng, lat) => request.post('/location/regeo', { lng, lat })

/** 出行路线规划（当前位置→景点） */
export const planRoute = (params) => request.get('/route-plan', { params })

/** 攻略分页（智能搜索） */
export const pageNotes = (params) => request.get('/notes/page', { params })

/** 攻略详情 */
export const getNote = (id) => request.get(`/notes/${id}`)

/** 发布攻略 */
export const publishNote = (data) => request.post('/notes', data)

/** 攻略点赞 */
export const likeNote = (id) => request.post(`/notes/${id}/like`)

/** 目的地列表 */
export const listDestinations = () => request.get('/destinations/list')

/** 分类列表（type：attraction/hotel/restaurant） */
export const listCategories = (type) => request.get('/categories/list', { params: { type } })
