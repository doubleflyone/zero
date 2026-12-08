// 全局配置：后端经 nginx 反代对外暴露，使用 HTTPS 域名
const BASE_URL = 'https://xunjian.cloud'

const { getToken } = require('./utils/auth')

App({
  globalData: {
    baseUrl: BASE_URL,
    userInfo: null
  },

  onLaunch() {
    const token = getToken()
    if (!token) {
      wx.reLaunch({ url: '/pages/login/login' })
    }
  }
})
