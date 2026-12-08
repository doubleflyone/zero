const { get, del, getBaseUrl } = require('../../utils/request')
const { formatDateOnly } = require('../../utils/format')
const { getUser } = require('../../utils/auth')
const { contentToHtml } = require('../../utils/blog-content')

Page({
 data: {
   postId: null,
   post: null,
   loading: false,
   canEdit: false
 },

 onLoad(options) {
   if (options.id) {
     this._loadedOnce = true
     this.setData({ postId: options.id })
     this.fetchPost(options.id)
   }
 },

 onShow() {
   if (!this._loadedOnce && this.data.postId) {
     this.fetchPost(this.data.postId)
   }
   this._loadedOnce = false
 },

 // 把 content 转为 rich-text 可渲染的 HTML，兼容统一 Markdown 与历史 HTML 两种格式
 prepareContentForDisplay(rawContent, baseUrl) {
   return contentToHtml(rawContent, baseUrl)
 },

 fetchPost(id) {
   this.setData({ loading: true })
   get('/api/blog-posts/' + id)
     .then((res) => {
       if (res.statusCode === 200 && res.data) {
         const baseUrl = getBaseUrl()
         const p = res.data
         const cover = p.coverImage || ''

         // 权限判断
         const currentUser = getUser()
         const canEdit = currentUser && (currentUser.role === 'admin' || currentUser.username === p.author)

         // 处理 content 中的图片路径，转成完整 URL 让 rich-text 能加载
         const contentHtml = this.prepareContentForDisplay(p.content, baseUrl)

         this.setData({
           post: {
              title: p.title,
              author: p.author,
              publishedAtText: formatDateOnly(p.publishedAt),
              coverImageUrl: cover
                ? cover.indexOf('http') === 0 ? cover : baseUrl + cover
                : '',
              contentHtml: contentHtml
            },
            canEdit: canEdit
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

  goEdit() {
    wx.navigateTo({ url: '/pages/blog-edit/blog-edit?id=' + this.data.postId })
  },

  deletePost() {
    const post = this.data.post
    if (!post) return
    wx.showModal({
      title: '确认删除',
      content: '删除公告「' + post.title + '」？删除后不可恢复。',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          del('/api/blog-posts/' + this.data.postId)
            .then((res2) => {
              if (res2.statusCode === 200 && res2.data.success) {
                wx.showToast({ title: '已删除', icon: 'success' })
                setTimeout(() => wx.navigateBack(), 800)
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
