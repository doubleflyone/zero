const { get, post, put, del } = require('../../utils/request')
const { getUser } = require('../../utils/auth')

const SATELLITES = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B']

Page({
  data: {
    satellites: SATELLITES,
    activeSatellite: 'FY-2G',
    allItems: [],
    groupedItems: [],
    availableCategories: [],
    loading: false,
    saving: false,
    reordering: false,
    dialogVisible: false,
    editId: null,
    formSatellite: 'FY-2G',
    formCategory: '',
    formName: '',
    formInputType: 'select',
    catDialogVisible: false,
    editingCategoryOld: '',
    formCategoryName: ''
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
    this.fetchItems()
  },

  fetchItems() {
    this.setData({ loading: true })
    get('/api/inspection-items')
      .then((res) => {
        if (res.statusCode === 200 && Array.isArray(res.data)) {
          this.setData({ allItems: res.data })
          this.processItems()
        }
      })
      .catch(() => {
        wx.showToast({ title: '加载失败', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false })
      })
  },

  // 按卫星过滤、按分类分组
  processItems() {
    const sat = this.data.activeSatellite
    const satItems = this.data.allItems.filter((i) => i.satellite === sat)

    // 提取已有分类供弹窗选择
    const catSet = new Set()
    satItems.forEach((i) => { if (i.category) catSet.add(i.category) })
    const availableCategories = Array.from(catSet)

    // 按 categorySortOrder / sortOrder 排序后分组
    const sorted = satItems.slice().sort((a, b) => {
      const ca = a.categorySortOrder || 0
      const cb = b.categorySortOrder || 0
      if (ca !== cb) return ca - cb
      return (a.sortOrder || 0) - (b.sortOrder || 0)
    })

    const groupMap = new Map()
    sorted.forEach((item) => {
      if (!groupMap.has(item.category)) {
        groupMap.set(item.category, [])
      }
      groupMap.get(item.category).push(item)
    })

    const entries = Array.from(groupMap.entries())
    const groupedItems = entries.map(([category, items], groupIdx) => ({
      category: category,
      isFirst: groupIdx === 0,
      isLast: groupIdx === entries.length - 1,
      items: items.map((item, itemIdx) => Object.assign({}, item, {
        isFirstInCategory: itemIdx === 0,
        isLastInCategory: itemIdx === items.length - 1
      }))
    }))

    this.setData({
      groupedItems: groupedItems,
      availableCategories: availableCategories
    })
  },

  switchSatellite(e) {
    const sat = e.currentTarget.dataset.sat
    if (sat === this.data.activeSatellite) return
    this.setData({ activeSatellite: sat })
    this.processItems()
  },

  // --- 弹窗 ---
  openAddDialog() {
    this.setData({
      dialogVisible: true,
      editId: null,
      formSatellite: this.data.activeSatellite,
      formCategory: '',
      formName: '',
      formInputType: 'select'
    })
    this.updateAvailableCategories(this.data.activeSatellite)
  },

  openEditDialog(e) {
    const id = e.currentTarget.dataset.id
    const item = this.data.allItems.find((i) => i.id === id)
    if (!item) return
    this.setData({
      dialogVisible: true,
      editId: id,
      formSatellite: item.satellite,
      formCategory: item.category,
      formName: item.name,
      formInputType: item.inputType || 'select'
    })
    this.updateAvailableCategories(item.satellite)
  },

  closeDialog() {
    this.setData({ dialogVisible: false })
  },

  noop() {},

  updateAvailableCategories(sat) {
    const cats = new Set()
    this.data.allItems.forEach((i) => {
      if (i.satellite === sat && i.category) cats.add(i.category)
    })
    this.setData({ availableCategories: Array.from(cats) })
  },

  onSatelliteChange(e) {
    const sat = e.currentTarget.dataset.sat
    this.setData({ formSatellite: sat })
    this.updateAvailableCategories(sat)
  },

  onCategoryInput(e) {
    this.setData({ formCategory: e.detail.value })
  },

  pickCategory(e) {
    this.setData({ formCategory: e.currentTarget.dataset.cat })
  },

  onNameInput(e) {
    this.setData({ formName: e.detail.value })
  },

  onInputTypeChange(e) {
    this.setData({ formInputType: e.currentTarget.dataset.type })
  },

  saveItem() {
    const { editId, formSatellite, formCategory, formName, formInputType, saving } = this.data
    if (saving) return
    if (!formName.trim()) {
      wx.showToast({ title: '巡检项名称不能为空', icon: 'none' })
      return
    }
    if (!formSatellite) {
      wx.showToast({ title: '请选择卫星', icon: 'none' })
      return
    }
    const category = formCategory.trim() || '其他'

    const payload = {
      satellite: formSatellite,
      category: category,
      name: formName.trim(),
      inputType: formInputType
    }

    this.setData({ saving: true })
    const requestPromise = editId
      ? put('/api/inspection-items/' + editId, payload)
      : post('/api/inspection-items', payload)

    requestPromise
      .then((res) => {
        if (res.statusCode === 200 && res.data && res.data.success) {
          wx.showToast({ title: editId ? '已保存' : '已添加', icon: 'success' })
          this.closeDialog()
          this.fetchItems()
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
  },

  // --- 分类重命名 ---
  openRenameDialog(e) {
    const cat = e.currentTarget.dataset.cat
    if (!cat) return
    this.setData({
      catDialogVisible: true,
      editingCategoryOld: cat,
      formCategoryName: cat
    })
  },

  closeCatDialog() {
    this.setData({
      catDialogVisible: false,
      editingCategoryOld: '',
      formCategoryName: ''
    })
  },

  onCategoryNameInput(e) {
    this.setData({ formCategoryName: e.detail.value })
  },

  saveCategoryName() {
    const { activeSatellite, editingCategoryOld, formCategoryName, saving } = this.data
    if (saving) return
    const newCategory = formCategoryName.trim()
    if (!newCategory) {
      wx.showToast({ title: '分类名称不能为空', icon: 'none' })
      return
    }
    if (newCategory === editingCategoryOld) {
      this.closeCatDialog()
      return
    }

    this.setData({ saving: true })
    put('/api/inspection-items/category', {
      satellite: activeSatellite,
      oldCategory: editingCategoryOld,
      newCategory: newCategory
    })
      .then((res) => {
        if (res.statusCode === 200 && res.data && res.data.success) {
          wx.showToast({ title: '分类已重命名', icon: 'success' })
          this.closeCatDialog()
          this.fetchItems()
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '重命名失败', icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '网络错误', icon: 'none' })
      })
      .finally(() => {
        this.setData({ saving: false })
      })
  },

  // --- 分类与巡检项排序 ---
  rebuildGroupFlags(groups) {
    return groups.map((group, groupIdx) => ({
      category: group.category,
      isFirst: groupIdx === 0,
      isLast: groupIdx === groups.length - 1,
      items: group.items.map((item, itemIdx) => Object.assign({}, item, {
        isFirstInCategory: itemIdx === 0,
        isLastInCategory: itemIdx === group.items.length - 1
      }))
    }))
  },

  moveCategory(e) {
    if (this.data.reordering) return
    const cat = e.currentTarget.dataset.cat
    const delta = Number(e.currentTarget.dataset.delta)
    const groups = this.data.groupedItems.slice()
    const index = groups.findIndex((g) => g.category === cat)
    const targetIndex = index + delta
    if (index < 0 || targetIndex < 0 || targetIndex >= groups.length) return

    const swapped = groups[index]
    groups[index] = groups[targetIndex]
    groups[targetIndex] = swapped

    const nextGroups = this.rebuildGroupFlags(groups)
    const itemIds = nextGroups.reduce((acc, g) => acc.concat(g.items.map((i) => i.id)), [])
    this.submitReorder(itemIds, nextGroups)
  },

  moveItem(e) {
    if (this.data.reordering) return
    const id = e.currentTarget.dataset.id
    const delta = Number(e.currentTarget.dataset.delta)
    const groups = this.data.groupedItems.map((g) => ({
      category: g.category,
      items: g.items.slice()
    }))

    let targetGroup = null
    let itemIndex = -1
    for (let i = 0; i < groups.length; i++) {
      const idx = groups[i].items.findIndex((item) => item.id === id)
      if (idx >= 0) {
        targetGroup = groups[i]
        itemIndex = idx
        break
      }
    }

    const targetIndex = itemIndex + delta
    if (!targetGroup || itemIndex < 0 || targetIndex < 0 || targetIndex >= targetGroup.items.length) return

    const swapped = targetGroup.items[itemIndex]
    targetGroup.items[itemIndex] = targetGroup.items[targetIndex]
    targetGroup.items[targetIndex] = swapped

    const nextGroups = this.rebuildGroupFlags(groups)
    const itemIds = nextGroups.reduce((acc, g) => acc.concat(g.items.map((i) => i.id)), [])
    this.submitReorder(itemIds, nextGroups)
  },

  submitReorder(itemIds, optimisticGroups) {
    if (!itemIds.length) return
    this.setData({
      reordering: true,
      groupedItems: optimisticGroups
    })

    put('/api/inspection-items/reorder', {
      satellite: this.data.activeSatellite,
      itemIds: itemIds
    })
      .then((res) => {
        if (res.statusCode === 200 && res.data && res.data.success) {
          wx.showToast({ title: '排序已更新', icon: 'success' })
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '排序保存失败', icon: 'none' })
        }
        this.fetchItems()
      })
      .catch(() => {
        wx.showToast({ title: '网络错误', icon: 'none' })
        this.fetchItems()
      })
      .finally(() => {
        this.setData({ reordering: false })
      })
  },

  deleteItem(e) {
    const id = e.currentTarget.dataset.id
    const item = this.data.allItems.find((i) => i.id === id)
    if (!item) return
    wx.showModal({
      title: '确认删除',
      content: '删除巡检项「' + item.name + '」？删除后不影响已生成的历史记录。',
      confirmColor: '#f56c6c',
      success: (res) => {
        if (res.confirm) {
          del('/api/inspection-items/' + id)
            .then((res2) => {
              if (res2.statusCode === 200 && res2.data.success) {
                wx.showToast({ title: '已删除', icon: 'success' })
                this.fetchItems()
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