const { get, getBaseUrl } = require('../../utils/request')
const { getToken } = require('../../utils/auth')
const { contentToHtml, htmlToCanonicalContent } = require('../../utils/blog-content')

Page({
  data: {
    editId: null,
    title: '',
    summary: '',
    content: '',
    coverUrl: '',
    coverChanged: false,
    coverRemoved: false,
    canSubmit: false,
    submitting: false,
    editorReady: false
  },

  onLoad(options) {
    if (options.id) {
      this.setData({ editId: options.id })
      wx.setNavigationBarTitle({ title: '编辑公告' })
    } else {
      wx.setNavigationBarTitle({ title: '发布公告' })
    }
  },

  onEditorReady() {
    // editor 的 ready 事件不会在 e.detail 中返回 EditorContext，
    // 必须通过 SelectorQuery.context() 获取后才能调用 setContents/insertImage。
    wx.createSelectorQuery()
      .select('#editor')
      .context((res) => {
        if (!res || !res.context) {
          wx.showToast({ title: '编辑器初始化失败', icon: 'none' })
          return
        }
        this.editorCtx = res.context
        this.setData({ editorReady: true })
        if (this.data.editId) {
          this.loadPost(this.data.editId)
        }
      })
      .exec()
  },

  onEditorInput(e) {
    this.setData({ content: e.detail.html })
    this.checkCanSubmit()
  },

  // 把 content 转为小程序 <editor> 可编辑 HTML，兼容 Markdown 和历史 HTML 两种格式
  prepareContentForEditor(rawContent, baseUrl) {
    return contentToHtml(rawContent, baseUrl)
  },

  // 提交前将富文本 HTML 转为统一的纯文本 + Markdown 图片格式，确保与 Web 端互通
  normalizeContentForSave(html) {
    return htmlToCanonicalContent(html)
  },

  loadPost(id) {
    get('/api/blog-posts/' + id)
      .then((res) => {
        if (res.statusCode !== 200 || !res.data) {
          throw new Error('加载公告失败(' + res.statusCode + ')')
        }

        const baseUrl = getBaseUrl()
        const cover = res.data.coverImage || ''
        const html = this.prepareContentForEditor(res.data.content || '', baseUrl)
        this.setData({
          title: res.data.title || '',
          summary: res.data.summary || '',
          content: html,
          coverUrl: cover ? (cover.indexOf('http') === 0 ? cover : baseUrl + cover) : ''
        })

        return new Promise((resolve, reject) => {
          this.editorCtx.setContents({
            html: html,
            success: resolve,
            fail: reject
          })
        }).then(() => {
          this.checkCanSubmit()
        })
      })
      .catch((error) => {
        console.error('load post for editing failed', error)
        wx.showToast({
          title: error && error.message ? error.message : '加载失败',
          icon: 'none'
        })
      })
  },

  onTitleInput(e) {
    this.setData({ title: e.detail.value })
    this.checkCanSubmit()
  },

  onSummaryInput(e) {
    this.setData({ summary: e.detail.value })
  },

  checkCanSubmit() {
    const hasTitle = Boolean(this.data.title.trim())
    const hasContent = Boolean(htmlToCanonicalContent(this.data.content))
    this.setData({ canSubmit: hasTitle && hasContent })
  },

  // --- 封面图 ---
  chooseCoverImage() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempPath = res.tempFiles[0].tempFilePath
        this.prepareImagePath(tempPath, (preparedPath) => {
          this.setData({
            coverUrl: preparedPath,
            coverChanged: true,
            coverRemoved: false
          })
        }, () => {
          wx.showToast({ title: '图片处理失败', icon: 'none' })
        })
      }
    })
  },

  removeCover() {
    this.setData({
      coverUrl: '',
      coverChanged: true,
      coverRemoved: true
    })
  },

  // --- 正文插入图片 ---
  insertImage() {
    if (!this.editorCtx) {
      wx.showToast({ title: '编辑器未就绪', icon: 'none' })
      return
    }
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const tempPath = res.tempFiles[0].tempFilePath
        wx.showLoading({ title: '上传中...' })
        this.prepareImagePath(tempPath, (preparedPath) => {
          this.uploadContentImage(preparedPath)
        }, () => {
          wx.hideLoading()
          wx.showToast({ title: '图片处理失败', icon: 'none' })
        })
      }
    })
  },

  // 将临时图片复制到带正确扩展名的路径，确保后端能通过扩展名校验
  prepareImagePath(tempPath, onSuccess, onFail) {
    wx.getImageInfo({
      src: tempPath,
      success: (info) => {
        const ext = info.type === 'png' ? 'png' : 'jpg'
        const newPath = wx.env.USER_DATA_PATH + '/upload_' + Date.now() + '.' + ext
        wx.getFileSystemManager().copyFile({
          srcPath: tempPath,
          destPath: newPath,
          success: () => onSuccess(newPath),
          fail: () => onFail()
        })
      },
      fail: () => onFail()
    })
  },

  // 上传正文图片到 /api/blog-images
  uploadContentImage(filePath) {
    const baseUrl = getBaseUrl()
    const token = getToken()
    wx.uploadFile({
      url: baseUrl + '/api/blog-images',
      filePath: filePath,
      name: 'image',
      header: { 'Authorization': 'Bearer ' + token },
      success: (res) => {
        wx.hideLoading()
        try {
          if (res.statusCode !== 200) {
            const msg = (function () { try { return JSON.parse(res.data).message } catch (e) { return '' } })()
            wx.showToast({ title: msg || '上传失败(' + res.statusCode + ')', icon: 'none' })
            return
          }
          const data = JSON.parse(res.data)
          if (data.success && data.path) {
            const fullUrl = data.path.indexOf('http') === 0 ? data.path : baseUrl + data.path
            this.editorCtx.insertImage({
              src: fullUrl,
              width: '100%',
              success: () => {
                this.editorCtx.insertText({
                  text: '\n',
                  complete: () => {
                    this.editorCtx.getContents({
                      success: (editorRes) => {
                        this.setData({ content: editorRes.html || '' })
                        this.checkCanSubmit()
                      }
                    })
                  }
                })
              },
              fail: (error) => {
                console.error('insert uploaded image failed', error)
                wx.showToast({ title: '图片已上传，但插入失败', icon: 'none' })
              }
            })
          } else {
            wx.showToast({ title: data.message || '上传失败', icon: 'none' })
          }
        } catch (e) {
          wx.showToast({ title: '上传失败', icon: 'none' })
        }
      },
      fail: () => {
        wx.hideLoading()
        wx.showToast({ title: '网络错误', icon: 'none' })
      }
    })
  },

  // --- 提交 ---
  handleSubmit() {
    const { editId, title, summary, canSubmit, submitting } = this.data
    if (!canSubmit || submitting) return

    this.editorCtx.getContents({
      success: (res) => {
        const canonicalContent = this.normalizeContentForSave(res.html)
        if (!canonicalContent) {
          wx.showToast({ title: '正文不能为空', icon: 'none' })
          return
        }
        this.setData({ submitting: true })
        this.doSubmit(title, summary, canonicalContent)
      },
      fail: () => {
        wx.showToast({ title: '获取内容失败', icon: 'none' })
      }
    })
  },

  doSubmit(title, summary, canonicalContent) {
    const { editId, coverChanged, coverRemoved } = this.data
    const baseUrl = getBaseUrl()
    const url = editId ? baseUrl + '/api/blog-posts/' + editId : baseUrl + '/api/blog-posts'
    // wx.uploadFile 是 multipart POST；后端为编辑地址同时提供 POST 和 PUT。
    const method = 'POST'

    const formData = {
      title: title,
      summary: summary,
      content: canonicalContent
    }

    if (editId && coverRemoved) {
      formData.removeImage = 'true'
    }

    const token = getToken()
    const hasImage = coverChanged && !coverRemoved

    if (hasImage) {
      wx.uploadFile({
        url: url,
        filePath: this.data.coverUrl,
        name: 'image',
        formData: formData,
        method: method,
        header: { 'Authorization': 'Bearer ' + token },
        success: (res) => this.handleResponse(res),
        fail: () => {
          wx.showToast({ title: '网络错误', icon: 'none' })
          this.setData({ submitting: false })
        }
      })
    } else {
      const fs = wx.getFileSystemManager()
      const tempPath = wx.env.USER_DATA_PATH + '/_empty.txt'
      try {
        fs.writeFileSync(tempPath, '', 'utf8')
      } catch (e) {
        // 忽略
      }
      wx.uploadFile({
        url: url,
        filePath: tempPath,
        name: 'image',
        formData: formData,
        method: method,
        header: { 'Authorization': 'Bearer ' + token },
        success: (res) => this.handleResponse(res),
        fail: () => {
          wx.showToast({ title: '网络错误', icon: 'none' })
          this.setData({ submitting: false })
        }
      })
    }
  },

  handleResponse(res) {
    this.setData({ submitting: false })
    if (res.statusCode === 200) {
      try {
        const data = JSON.parse(res.data)
        if (data.success) {
          wx.showToast({ title: this.data.editId ? '已保存' : '已发布', icon: 'success' })
          setTimeout(() => wx.navigateBack(), 800)
        } else {
          wx.showToast({ title: data.message || '操作失败', icon: 'none' })
        }
      } catch (e) {
        wx.showToast({ title: '操作失败', icon: 'none' })
      }
    } else if (res.statusCode === 403) {
      try {
        const data = JSON.parse(res.data)
        wx.showToast({ title: data.message || '没有权限', icon: 'none' })
      } catch (e) {
        wx.showToast({ title: '没有权限', icon: 'none' })
      }
    } else {
      wx.showToast({ title: '操作失败', icon: 'none' })
    }
  }
})
