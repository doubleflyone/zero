const { getToken, clearAuth } = require('./auth')

// 从全局配置获取后端地址
const getBaseUrl = () => {
  const app = getApp()
  return (app && app.globalData && app.globalData.baseUrl) || 'http://localhost:8080'
}

// 统一请求封装：自动注入 JWT、401 拦截跳登录
const request = (options) => {
  return new Promise((resolve, reject) => {
    const { url, method = 'GET', data, header = {}, isLogin = false } = options
    const fullUrl = url.startsWith('http') ? url : getBaseUrl() + url

    const finalHeader = Object.assign({}, header)
    if (!isLogin) {
      const token = getToken()
      if (token) {
        finalHeader['Authorization'] = 'Bearer ' + token
      }
    }

    wx.request({
      url: fullUrl,
      method: method,
      data: data,
      header: finalHeader,
      success: (res) => {
        if (res.statusCode === 401 && !isLogin) {
          clearAuth()
          wx.reLaunch({ url: '/pages/login/login' })
          reject({ message: '登录已过期，请重新登录' })
          return
        }
        resolve(res)
      },
      fail: (err) => {
        reject(err)
      }
    })
  })
}

const get = (url, data) => request({ url: url, method: 'GET', data: data })
const post = (url, data) => request({ url: url, method: 'POST', data: data })
const put = (url, data) => request({ url: url, method: 'PUT', data: data })
const del = (url, data) => request({ url: url, method: 'DELETE', data: data })

module.exports = { request, get, post, put, del, getBaseUrl }
