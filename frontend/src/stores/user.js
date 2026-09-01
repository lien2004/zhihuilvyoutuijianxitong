import { defineStore } from 'pinia'

/**
 * 登录用户状态（token 持久化到 localStorage）
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    userId: localStorage.getItem('userId') || '',
    username: localStorage.getItem('username') || '',
    // 角色：user / admin / super
    role: localStorage.getItem('role') || '',
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdmin: (state) => state.role === 'admin' || state.role === 'super',
  },
  actions: {
    setLogin(loginVO) {
      this.token = loginVO.token
      this.userId = loginVO.userId
      this.username = loginVO.username
      this.role = loginVO.role
      localStorage.setItem('token', loginVO.token)
      localStorage.setItem('userId', loginVO.userId)
      localStorage.setItem('username', loginVO.username)
      localStorage.setItem('role', loginVO.role)
    },
    logout() {
      this.token = ''
      this.userId = ''
      this.username = ''
      this.role = ''
      localStorage.removeItem('token')
      localStorage.removeItem('userId')
      localStorage.removeItem('username')
      localStorage.removeItem('role')
    },
  },
})
