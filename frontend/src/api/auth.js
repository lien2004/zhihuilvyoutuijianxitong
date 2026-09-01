import request from '@/utils/request'

/** 用户登录（userType：user/admin） */
export const login = (data) => request.post('/auth/login', data)

/** 用户注册 */
export const register = (data) => request.post('/auth/register', data)

/** 当前用户信息 */
export const getUserInfo = () => request.get('/user/info')

/** 修改个人信息 */
export const updateProfile = (data) => request.put('/user/profile', data)

/** 修改密码 */
export const changePassword = (data) => request.put('/user/password', data)

/** 查询偏好 */
export const getPreference = () => request.get('/user/preference')

/** 保存偏好 */
export const savePreference = (data) => request.put('/user/preference', data)
