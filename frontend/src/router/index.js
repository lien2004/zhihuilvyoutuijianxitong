import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'
import UnderConstruction from '@/components/UnderConstruction.vue'

const routes = [
  { path: '/login', name: 'Login', component: () => import('@/views/auth/Login.vue') },
  { path: '/register', name: 'Register', component: () => import('@/views/auth/Register.vue') },

  // ==================== 数据大屏（全屏独立页，免登录） ====================
  { path: '/screen', name: 'Screen', component: () => import('@/views/portal/Screen.vue') },

  // ==================== 前台（门户） ====================
  {
    path: '/',
    component: () => import('@/layouts/PortalLayout.vue'),
    children: [
      { path: '', name: 'Home', component: () => import('@/views/portal/Home.vue') },
      { path: 'attractions', name: 'Attractions', component: () => import('@/views/portal/Attractions.vue') },
      { path: 'attractions/:id', name: 'AttractionDetail', component: () => import('@/views/portal/AttractionDetail.vue') },
      { path: 'routes', name: 'Routes', component: () => import('@/views/portal/Routes.vue') },
      { path: 'routes/:id', name: 'RouteDetail', component: () => import('@/views/portal/RouteDetail.vue') },
      { path: 'hotels', name: 'Hotels', component: () => import('@/views/portal/Hotels.vue') },
      { path: 'hotels/:id', name: 'HotelDetail', component: () => import('@/views/portal/HotelDetail.vue') },
      { path: 'restaurants', name: 'Restaurants', component: () => import('@/views/portal/Restaurants.vue') },
      { path: 'restaurants/:id', name: 'RestaurantDetail', component: () => import('@/views/portal/RestaurantDetail.vue') },
      { path: 'news', name: 'News', component: () => import('@/views/portal/News.vue') },
      { path: 'news/:id', name: 'NewsDetail', component: () => import('@/views/portal/NewsDetail.vue') },
      { path: 'notes', name: 'Notes', component: () => import('@/views/portal/Notes.vue') },
      { path: 'notes/create', name: 'NoteEdit', component: () => import('@/views/portal/NoteEdit.vue'), meta: { requiresAuth: true } },
      { path: 'notes/:id', name: 'NoteDetail', component: () => import('@/views/portal/NoteDetail.vue') },
      { path: 'agent', name: 'AgentChat', component: () => import('@/views/portal/AgentChat.vue'), meta: { requiresAuth: true } },
      {
        path: 'profile',
        component: () => import('@/views/portal/profile/ProfileLayout.vue'),
        meta: { requiresAuth: true },
        children: [
          { path: '', redirect: '/profile/info' },
          { path: 'info', name: 'ProfileInfo', component: () => import('@/views/portal/profile/ProfileInfo.vue'), meta: { requiresAuth: true } },
          { path: 'password', name: 'ProfilePassword', component: () => import('@/views/portal/profile/ProfilePassword.vue'), meta: { requiresAuth: true } },
          { path: 'tickets', name: 'ProfileTickets', component: () => import('@/views/portal/profile/Tickets.vue'), meta: { requiresAuth: true } },
          { path: 'orders', name: 'ProfileOrders', component: () => import('@/views/portal/profile/Orders.vue'), meta: { requiresAuth: true } },
          { path: 'bookings', name: 'ProfileBookings', component: () => import('@/views/portal/profile/Bookings.vue'), meta: { requiresAuth: true } },
          { path: 'favorites', name: 'ProfileFavorites', component: () => import('@/views/portal/profile/Favorites.vue'), meta: { requiresAuth: true } },
        ],
      },
    ],
  },

  // ==================== 后台（管理员） ====================
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/AdminDashboard.vue') },
      { path: 'users', name: 'AdminUsers', component: () => import('@/views/admin/AdminUsers.vue') },
      { path: 'attractions', name: 'AdminAttractions', component: () => import('@/views/admin/AdminAttractions.vue') },
      { path: 'destinations', name: 'AdminDestinations', component: () => import('@/views/admin/AdminDestinations.vue') },
      { path: 'orders', name: 'AdminOrders', component: () => import('@/views/admin/AdminOrders.vue') },
      { path: 'routes', name: 'AdminRoutes', component: () => import('@/views/admin/AdminRoutes.vue') },
      { path: 'news', name: 'AdminNews', component: () => import('@/views/admin/AdminNews.vue') },
      { path: 'bookings', name: 'AdminBookings', component: () => import('@/views/admin/AdminBookings.vue') },
      { path: 'hotels', name: 'AdminHotels', component: () => import('@/views/admin/AdminHotels.vue') },
      { path: 'restaurants', name: 'AdminRestaurants', component: () => import('@/views/admin/AdminRestaurants.vue') },
      { path: 'reviews', name: 'AdminReviews', component: () => import('@/views/admin/AdminReviews.vue') },
      { path: 'agent', name: 'AdminAgent', component: UnderConstruction, props: { title: 'Agent 配置', desc: '大模型地址/模型/温度参数配置（AI 模块阶段实现）' } },
      { path: 'system', name: 'AdminSystem', component: UnderConstruction, props: { title: '系统配置', desc: '系统参数配置（system_config 表）（管理模块阶段实现）' } },
      { path: 'logs', name: 'AdminLogs', component: UnderConstruction, props: { title: '操作日志', desc: '系统操作日志查询（管理模块阶段实现）' } },
      { path: 'profile', name: 'AdminProfile', component: UnderConstruction, props: { title: '我的信息', desc: '管理员个人信息维护（管理模块阶段实现）' } },
    ],
  },

  { path: '/:pathMatch(.*)*', redirect: '/' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 全局路由守卫：登录 / 权限校验
router.beforeEach((to) => {
  const userStore = useUserStore()
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.requiresAdmin && !userStore.isAdmin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
})

export default router
