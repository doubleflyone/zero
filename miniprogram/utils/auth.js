// token 和用户信息的本地存储管理
const TOKEN_KEY = 'inspection_token'
const USER_KEY = 'inspection_user'

const saveToken = (token) => {
  wx.setStorageSync(TOKEN_KEY, token)
}

const getToken = () => {
  return wx.getStorageSync(TOKEN_KEY)
}

const clearToken = () => {
  wx.removeStorageSync(TOKEN_KEY)
}

const saveUser = (user) => {
  wx.setStorageSync(USER_KEY, JSON.stringify(user))
}

const getUser = () => {
  const raw = wx.getStorageSync(USER_KEY)
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch (e) {
    return null
  }
}

const clearUser = () => {
  wx.removeStorageSync(USER_KEY)
}

const isLoggedIn = () => {
  return Boolean(getToken())
}

const clearAuth = () => {
  clearToken()
  clearUser()
}

module.exports = {
  saveToken,
  getToken,
  clearToken,
  saveUser,
  getUser,
  clearUser,
  isLoggedIn,
  clearAuth
}
