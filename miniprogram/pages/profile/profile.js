const { getUser, clearAuth } = require('../../utils/auth')

Page({
  data: {
    user: null,
    initial: ''
  },

  onShow() {
    const user = getUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    this.setData({
      user: user,
      initial: user.username ? user.username.charAt(0).toUpperCase() : '?'
    })
  },

  handleLogout() {
    wx.showModal({
      title: '提示',
      content: '确定要退出登录吗？',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          clearAuth()
          wx.reLaunch({ url: '/pages/login/login' })
        }
      }
    })
  },

  goToItems() {
    wx.navigateTo({ url: '/pages/items/items' })
  },

  goToUsers() {
    wx.navigateTo({ url: '/pages/users/users' })
  }
})
