const { get, del, getBaseUrl } = require('../../utils/request')
const { formatDateOnly } = require('../../utils/format')
const { getUser } = require('../../utils/auth')
const { htmlToCanonicalContent, isHtmlContent } = require('../../utils/blog-content')

const PAGE_SIZE = 10

const cleanSummary = (raw) => {
  if (!raw) return ''
  const text = isHtmlContent(raw) ? htmlToCanonicalContent(raw) : String(raw)
  return text
    .replace(/!\[[^\]]*\]\([^)]+\)/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

Page({
  data: {
    posts: [],
    loading: false,
    loadingMore: false,
    page: 1,
    hasMore: false,
    currentUser: null
  },

  onShow() {
    const user = getUser()
    this.setData({ currentUser: user })
    this.fetchPosts()
  },

  onPullDownRefresh() {
    this.fetchPosts(() => {
      wx.stopPullDownRefresh()
    }, false)
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading && !this.data.loadingMore) {
      this.fetchPosts(null, true)
    }
  },

  fetchPosts(callback, loadMore = false) {
    const targetPage = loadMore ? this.data.page + 1 : 1
    this.setData(loadMore ? { loadingMore: true } : { loading: true })
    get('/api/blog-posts', { page: targetPage, size: PAGE_SIZE })
      .then((res) => {
        if (res.statusCode === 200 && res.data) {
          const isLegacyArray = Array.isArray(res.data)
          const rawList = isLegacyArray ? res.data : (res.data.items || [])
          const baseUrl = getBaseUrl()
          const currentUser = this.data.currentUser
          const mapped = rawList.map((p) => {
            const cover = p.coverImage || ''
            // 权限判断：管理员可编辑所有，操作员只能编辑自己的
            const canEdit = currentUser && (currentUser.role === 'admin' || currentUser.username === p.author)
            return {
              id: p.id,
              title: p.title,
              summary: cleanSummary(p.summary),
              author: p.author,
              publishedAtText: formatDateOnly(p.publishedAt),
              coverImageUrl: cover
                ? cover.indexOf('http') === 0 ? cover : baseUrl + cover
                : '',
              canEdit: canEdit
            }
          })

          let nextPosts = mapped
          if (loadMore) {
            const existingIds = new Set(this.data.posts.map((item) => item.id))
            nextPosts = this.data.posts.concat(mapped.filter((item) => !existingIds.has(item.id)))
          }

          this.setData({
            posts: nextPosts,
            page: isLegacyArray ? 1 : (res.data.page || targetPage),
            hasMore: isLegacyArray ? false : Boolean(res.data.hasMore)
          })
        }
      })
      .catch(() => {
        wx.showToast({ title: '加载失败', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false, loadingMore: false })
        if (callback) callback()
      })
  },

  openPost(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/blog-detail/blog-detail?id=' + id })
  },

  goPublish() {
    wx.navigateTo({
      url: '/pages/blog-edit/blog-edit',
      fail: (err) => {
        console.error('navigateTo fail', err)
        wx.showToast({ title: '页面跳转失败', icon: 'none' })
      }
    })
  },

  goEdit(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/blog-edit/blog-edit?id=' + id })
  },

  deletePost(e) {
    const id = e.currentTarget.dataset.id
    const post = this.data.posts.find((p) => p.id === id)
    if (!post) return
    wx.showModal({
      title: '确认删除',
      content: '删除公告「' + post.title + '」？删除后不可恢复。',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          del('/api/blog-posts/' + id)
            .then((res2) => {
              if (res2.statusCode === 200 && res2.data.success) {
                wx.showToast({ title: '已删除', icon: 'success' })
                this.fetchPosts()
              } else if (res2.statusCode === 403) {
                wx.showToast({ title: res2.data.message || '没有权限', icon: 'none' })
              } else {
                wx.showToast({ title: '删除失败', icon: 'none' })
              }
            })
            .catch(() => {
              wx.showToast({ title: '网络错误', icon: 'none' })
            })
        }
      }
    })
  }
})
