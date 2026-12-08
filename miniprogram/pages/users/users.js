const { get, post, put, del } = require('../../utils/request')
const { getUser, saveUser: saveAuthUser } = require('../../utils/auth')

Page({
  data: {
    users: [],
    loading: false,
    saving: false,
    currentUserId: null,
    pendingCount: 0,
    adminCount: 0,
    dialogVisible: false,
    editId: null,
    formUsername: '',
    formName: '',
    formPassword: '',
    formRole: 'user',
    formStatus: 'active'
  },

  onShow() {
    const user = getUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
    if (user.role !== 'admin') {
      wx.showToast({ title: '仅管理员可访问', icon: 'none' })
      setTimeout(() => wx.navigateBack(), 1000)
      return
    }
    this.setData({ currentUserId: user.id })
    this.fetchUsers()
  },

  fetchUsers() {
    this.setData({ loading: true })
    get('/api/users')
      .then((res) => {
        if (res.statusCode === 200 && Array.isArray(res.data)) {
          const users = res.data.map((u) => ({
            id: u.id,
            username: u.username,
            name: u.name || '',
            role: u.role,
            status: u.status,
            initial: u.username ? u.username.charAt(0).toUpperCase() : '?'
          }))
          this.setData({
            users: users,
            pendingCount: users.filter((u) => u.status === 'pending').length,
            adminCount: users.filter((u) => u.role === 'admin').length
          })
        }
      })
      .catch(() => {
        wx.showToast({ title: '加载失败', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  },

  approveUser(e) {
    const id = e.currentTarget.dataset.id
    const user = this.data.users.find((u) => u.id === id)
    if (!user) return
    put('/api/users/' + id, {
      username: user.username,
      name: user.name || '',
      role: user.role,
      status: 'active'
    })
      .then((res) => {
        if (res.statusCode === 200 && res.data && res.data.success) {
          wx.showToast({ title: '已通过', icon: 'success' })
          this.fetchUsers()
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '操作失败', icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '网络错误', icon: 'none' })
      })
  },

  rejectUser(e) {
    const id = e.currentTarget.dataset.id
    wx.showModal({
      title: '确认拒绝',
      content: '拒绝后该用户将被删除，确定吗？',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          del('/api/users/' + id)
            .then((res2) => {
              if (res2.statusCode === 200 && res2.data && res2.data.success) {
                wx.showToast({ title: '已拒绝', icon: 'success' })
                this.fetchUsers()
              } else {
                wx.showToast({ title: (res2.data && res2.data.message) || '操作失败', icon: 'none' })
              }
            })
            .catch(() => {
              wx.showToast({ title: '网络错误', icon: 'none' })
            })
        }
      }
    })
  },

  deleteUser(e) {
    const id = e.currentTarget.dataset.id
    if (id === this.data.currentUserId) {
      wx.showToast({ title: '不能删除自己', icon: 'none' })
      return
    }
    wx.showModal({
      title: '确认删除',
      content: '删除后不可恢复，确定吗？',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          del('/api/users/' + id)
            .then((res2) => {
              if (res2.statusCode === 200 && res2.data && res2.data.success) {
                wx.showToast({ title: '已删除', icon: 'success' })
                this.fetchUsers()
              } else {
                wx.showToast({ title: (res2.data && res2.data.message) || '删除失败', icon: 'none' })
              }
            })
            .catch(() => {
              wx.showToast({ title: '网络错误', icon: 'none' })
            })
        }
      }
    })
  },

  openAddDialog() {
    this.setData({
      dialogVisible: true,
      editId: null,
      formUsername: '',
      formName: '',
      formPassword: '',
      formRole: 'user',
      formStatus: 'active'
    })
  },

  openEditDialog(e) {
    const id = e.currentTarget.dataset.id
    const user = this.data.users.find((u) => u.id === id)
    if (!user) return
    this.setData({
      dialogVisible: true,
      editId: id,
      formUsername: user.username,
      formName: user.name || '',
      formPassword: '',
      formRole: user.role,
      formStatus: user.status
    })
  },

  closeDialog() {
    this.setData({ dialogVisible: false })
  },

  noop() {},

  onFormUsernameInput(e) {
    this.setData({ formUsername: e.detail.value })
  },

  onFormNameInput(e) {
    this.setData({ formName: e.detail.value })
  },

  onFormPasswordInput(e) {
    this.setData({ formPassword: e.detail.value })
  },

  onRoleChange(e) {
    this.setData({ formRole: e.currentTarget.dataset.role })
  },

  onStatusChange(e) {
    this.setData({ formStatus: e.currentTarget.dataset.status })
  },

  saveUser() {
    const { editId, formUsername, formName, formPassword, formRole, formStatus, saving, currentUserId } = this.data
    if (saving) return
    const username = formUsername.trim()
    if (!username) {
      wx.showToast({ title: '用户名不能为空', icon: 'none' })
      return
    }
    if (!editId && !formPassword.trim()) {
      wx.showToast({ title: '密码不能为空', icon: 'none' })
      return
    }

    const payload = {
      username: username,
      name: formName.trim(),
      role: formRole,
      status: formStatus
    }
    if (formPassword.trim()) {
      payload.password = formPassword
    }

    this.setData({ saving: true })
    const requestPromise = editId
      ? put('/api/users/' + editId, payload)
      : post('/api/users', payload)

    requestPromise
      .then((res) => {
        if (res.statusCode === 200 && res.data && res.data.success) {
          if (editId && editId === currentUserId && res.data.user) {
            const updated = res.data.user
            saveAuthUser({
              id: updated.id,
              username: updated.username,
              name: updated.name || '',
              role: updated.role
            })
          }
          wx.showToast({ title: editId ? '已保存' : '已添加', icon: 'success' })
          this.closeDialog()
          this.fetchUsers()
        } else {
          wx.showToast({ title: (res.data && res.data.message) || (editId ? '保存失败' : '添加失败'), icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '网络错误', icon: 'none' })
      })
      .finally(() => {
        this.setData({ saving: false })
      })
  }
})