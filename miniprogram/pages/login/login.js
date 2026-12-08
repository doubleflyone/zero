const { post } = require('../../utils/request')
const { saveToken, saveUser, isLoggedIn } = require('../../utils/auth')

Page({
  data: {
    username: '',
    name: '',
    password: '',
    confirmPassword: '',
    isLoginMode: true,
    loading: false
  },

  onLoad() {
    // 已登录则直接跳巡检页
    if (isLoggedIn()) {
      wx.switchTab({ url: '/pages/inspection/inspection' })
    }
  },

  onUsernameInput(e) {
    this.setData({ username: e.detail.value })
  },

  onNameInput(e) {
    this.setData({ name: e.detail.value })
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value })
  },

  onConfirmPasswordInput(e) {
    this.setData({ confirmPassword: e.detail.value })
  },

  toggleMode() {
    this.setData({
      isLoginMode: !this.data.isLoginMode,
      name: '',
      password: '',
      confirmPassword: ''
    })
  },

  handleLogin() {
    const { username, password } = this.data
    if (!username.trim() || !password.trim()) {
      wx.showToast({ title: '用户名和密码不能为空', icon: 'none' })
      return
    }

    this.setData({ loading: true })
    post('/api/login', { username: username, password: password })
      .then((res) => {
        if (res.statusCode === 200 && res.data.success) {
          saveToken(res.data.token)
          saveUser(res.data.user)
          wx.switchTab({ url: '/pages/inspection/inspection' })
        } else {
          wx.showToast({ title: res.data.message || '登录失败', icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '网络错误，请重试', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  },

  handleRegister() {
    const { username, password, confirmPassword } = this.data
    if (!username.trim() || !password.trim()) {
      wx.showToast({ title: '用户名和密码不能为空', icon: 'none' })
      return
    }
    if (password !== confirmPassword) {
      wx.showToast({ title: '两次密码不一致', icon: 'none' })
      return
    }

    this.setData({ loading: true })
    post('/api/register', {
      username: username,
      name: this.data.name.trim(),
      password: password
    })
      .then((res) => {
        if (res.statusCode === 200 && res.data.success) {
          wx.showToast({ title: '注册成功，请等待审批', icon: 'success' })
          this.setData({
            isLoginMode: true,
            name: '',
            password: '',
            confirmPassword: ''
          })
        } else {
          wx.showToast({ title: res.data.message || '注册失败', icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '网络错误，请重试', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  }
})