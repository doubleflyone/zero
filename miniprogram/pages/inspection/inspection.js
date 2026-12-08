const { get, post } = require('../../utils/request')
const { getUser } = require('../../utils/auth')
const { today, addDays, formatDisplayDate } = require('../../utils/format')

const SATELLITES = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B']
const ALL_CATEGORIES = '__all__'
const STATUS_ALL = 'all'
const STATUS_INCOMPLETE = 'incomplete'
const STATUS_ABNORMAL = 'abnormal'

const TIME_SLOTS = [
  { key: '00', label: 'UTC 00:00', statusKey: 'status_00', inspectorKey: 'inspector_00' },
  { key: '08', label: 'UTC 08:00', statusKey: 'status_08', inspectorKey: 'inspector_08' },
  { key: '16', label: 'UTC 16:00', statusKey: 'status_16', inspectorKey: 'inspector_16' }
]

const isFilled = (val) => {
  const s = String(val == null ? '' : val).trim()
  return s.length > 0 && s !== 'pending'
}

const isRecordAbnormal = (r) =>
  TIME_SLOTS.some((slot) => String(r[slot.statusKey] == null ? '' : r[slot.statusKey]).trim() === 'abnormal')

const isRecordIncomplete = (r) =>
  TIME_SLOTS.some((slot) => !isFilled(r[slot.statusKey]))

const buildSatelliteSummary = (records) => {
  const total = records.length
  const slots = TIME_SLOTS.map((slot) => {
    let filled = 0
    let abnormal = 0
    records.forEach((r) => {
      const val = String(r[slot.statusKey] == null ? '' : r[slot.statusKey]).trim()
      if (isFilled(val)) filled += 1
      if (val === 'abnormal') abnormal += 1
    })
    const percent = total > 0 ? Math.round((filled / total) * 100) : 0
    return {
      key: slot.key,
      shortLabel: 'UTC ' + slot.key,
      filled: filled,
      total: total,
      percent: percent,
      abnormal: abnormal,
      isComplete: total > 0 && filled === total
    }
  })

  let abnormalCount = 0
  let incompleteCount = 0
  records.forEach((r) => {
    if (isRecordAbnormal(r)) abnormalCount += 1
    if (isRecordIncomplete(r)) incompleteCount += 1
  })

  return {
    total: total,
    slots: slots,
    abnormalCount: abnormalCount,
    incompleteCount: incompleteCount,
    isAllDone: total > 0 && incompleteCount === 0
  }
}

const buildSatBadges = (allRecords) => {
  const badges = {}
  SATELLITES.forEach((sat) => {
    const satRecords = allRecords.filter((r) => r.satellite === sat)
    const summary = buildSatelliteSummary(satRecords)
    badges[sat] = {
      abnormalCount: summary.abnormalCount,
      isAllDone: summary.isAllDone
    }
  })
  return badges
}

const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

// 'YYYY-MM-DD' -> '周X'，用于日期栏读数旁的星期显示
const weekdayOf = (str) => {
  const parts = str.split('-')
  const d = new Date(parseInt(parts[0]), parseInt(parts[1]) - 1, parseInt(parts[2]))
  return WEEKDAYS[d.getDay()]
}

Page({
  data: {
    currentDate: '',
    displayDate: '',
    weekdayText: '',
    activeSatellite: 'FY-2G',
    satellites: SATELLITES,
    timeSlots: TIME_SLOTS,
    allRecords: [],
    totalCount: 0,
    visibleRecords: [],
    categories: [],
    activeCategory: ALL_CATEGORIES,
    statusFilter: STATUS_ALL,
    summary: buildSatelliteSummary([]),
    satBadges: {},
    loading: false
  },

  onLoad() {
    this.setDate(today())
  },

  onShow() {
    const user = getUser()
    if (!user) {
      wx.reLaunch({ url: '/pages/login/login' })
      return
    }
  },

  onPullDownRefresh() {
    this.fetchRecords(() => {
      wx.stopPullDownRefresh()
    })
  },

  fetchRecords(callback) {
    // 仅在首次加载/切日期时显示 loading，避免每次交互都整页闪一下
    if (!this.data.allRecords.length) this.setData({ loading: true })
    get('/api/inspections', { date: this.data.currentDate })
      .then((res) => {
        if (res.statusCode === 200 && Array.isArray(res.data)) {
          this.processRecords(res.data)
        } else if (res.data && res.data.message) {
          // 后端出错时返回 { success: false, message }
          wx.showToast({ title: res.data.message, icon: 'none' })
          this.setData({ visibleRecords: [] })
        } else {
          wx.showToast({ title: '获取数据失败', icon: 'none' })
        }
      })
      .catch(() => {
        wx.showToast({ title: '获取数据失败', icon: 'none' })
      })
      .finally(() => {
        this.setData({ loading: false })
        if (callback) callback()
      })
  },

  // 过滤卫星、提取分类、刷新可见列表（合并为一次 setData，减少渲染往返）
  processRecords(records) {
    const filtered = records.filter((r) => r.satellite === this.data.activeSatellite)

    const catMap = new Map()
    filtered.forEach((r) => {
      const cat = (r.category || '').trim()
      if (cat) catMap.set(cat, (catMap.get(cat) || 0) + 1)
    })
    const categories = Array.from(catMap, ([name, count]) => ({ name, count }))

    // 检查当前选中分类是否还存在
    let activeCategory = this.data.activeCategory
    if (activeCategory !== ALL_CATEGORIES && !catMap.has(activeCategory)) {
      activeCategory = ALL_CATEGORIES
    }

    const visible = this.computeVisible(filtered, activeCategory, this.data.statusFilter)
    const summary = buildSatelliteSummary(filtered)
    const satBadges = buildSatBadges(records)

    this.setData({
      allRecords: records,
      filteredIds: filtered.map((r) => r.id),
      totalCount: filtered.length,
      categories: categories,
      activeCategory: activeCategory,
      summary: summary,
      satBadges: satBadges,
      visibleRecords: visible
    })
  },

  computeVisible(filtered, activeCategory, statusFilter) {
    return filtered.filter((r) => {
      if (activeCategory !== ALL_CATEGORIES && (r.category || '').trim() !== activeCategory) {
        return false
      }
      if (statusFilter === STATUS_INCOMPLETE) {
        return isRecordIncomplete(r)
      }
      if (statusFilter === STATUS_ABNORMAL) {
        return isRecordAbnormal(r)
      }
      return true
    })
  },

  updateVisibleRecords() {
    const { allRecords, activeSatellite, activeCategory, statusFilter } = this.data
    const filtered = allRecords.filter((r) => r.satellite === activeSatellite)
    this.setData({ visibleRecords: this.computeVisible(filtered, activeCategory, statusFilter) })
  },

  // --- 日期切换：统一入口，切日期即回到"全部"分类与状态 ---
  setDate(d) {
    this.setData({
      currentDate: d,
      displayDate: formatDisplayDate(d),
      weekdayText: weekdayOf(d),
      activeCategory: ALL_CATEGORIES,
      statusFilter: STATUS_ALL
    })
    this.fetchRecords()
  },

  onDateChange(e) {
    this.setDate(e.detail.value)
  },

  prevDay() {
    this.setDate(addDays(this.data.currentDate, -1))
  },

  nextDay() {
    this.setDate(addDays(this.data.currentDate, 1))
  },

  goToday() {
    this.setDate(today())
  },

  // --- 卫星切换 ---
  switchSatellite(e) {
    const sat = e.currentTarget.dataset.sat
    if (sat === this.data.activeSatellite) return
    this.setData({ activeSatellite: sat, activeCategory: ALL_CATEGORIES, statusFilter: STATUS_ALL })
    this.processRecords(this.data.allRecords)
  },

  // --- 分类筛选 ---
  selectCategory(e) {
    const cat = e.currentTarget.dataset.cat
    this.setData({ activeCategory: cat })
    this.updateVisibleRecords()
  },

  // --- 状态筛选（全部 / 未填完 / 异常项） ---
  selectStatusFilter(e) {
    const filter = e.currentTarget.dataset.filter
    if (filter === this.data.statusFilter) return
    this.setData({ statusFilter: filter })
    this.updateVisibleRecords()
  },

  // 精准更新单条记录并同步刷新进度概览与卫星徽标，避免整页重渲染
  patchRecord(id, patch) {
    const allRecords = this.data.allRecords.map((r) =>
      r.id === id ? Object.assign({}, r, patch) : r
    )
    const filtered = allRecords.filter((r) => r.satellite === this.data.activeSatellite)

    // 找到在 visibleRecords 中的位置，用路径 setData 只改变化的字段
    const vi = this.data.visibleRecords.findIndex((r) => r.id === id)
    const setDataObj = {
      allRecords: allRecords,
      summary: buildSatelliteSummary(filtered),
      satBadges: buildSatBadges(allRecords)
    }
    if (vi >= 0) {
      Object.keys(patch).forEach((k) => {
        setDataObj['visibleRecords[' + vi + '].' + k] = patch[k]
      })
    }
    this.setData(setDataObj)
  },

  // --- 状态选择 ---
  onStatusTap(e) {
    const { id, slot, value } = e.currentTarget.dataset
    const statusKey = 'status_' + slot

    // 精准更新单条记录，立即响应点击
    this.patchRecord(id, { [statusKey]: value })

    const payload = {}
    payload[statusKey] = value
    post('/api/inspections/' + id, payload)
      .then((res) => {
        if (res.statusCode === 200 && res.data) {
          this.patchRecord(id, res.data)
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '保存失败', icon: 'none' })
          this.fetchRecords()
        }
      })
      .catch(() => {
        wx.showToast({ title: '保存失败', icon: 'none' })
        this.fetchRecords()
      })
  },

  // --- 文本输入型状态 ---
  onTextInput(e) {
    const { id, key } = e.currentTarget.dataset
    const value = String(e.detail.value || '').trim()

    this.patchRecord(id, { [key]: value })

    const payload = {}
    payload[key] = value
    post('/api/inspections/' + id, payload)
      .then((res) => {
        if (res.statusCode === 200 && res.data) {
          this.patchRecord(id, res.data)
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '保存失败', icon: 'none' })
          this.fetchRecords()
        }
      })
      .catch(() => {
        wx.showToast({ title: '保存失败', icon: 'none' })
        this.fetchRecords()
      })
  },

  // --- 备注 ---
  onRemarksInput(e) {
    const { id } = e.currentTarget.dataset
    const value = e.detail.value

    this.patchRecord(id, { remarks: value })

    post('/api/inspections/' + id, { remarks: value })
      .then((res) => {
        if (res.statusCode === 200 && res.data) {
          this.patchRecord(id, res.data)
        } else {
          wx.showToast({ title: (res.data && res.data.message) || '保存失败', icon: 'none' })
          this.fetchRecords()
        }
      })
      .catch(() => {
        wx.showToast({ title: '保存失败', icon: 'none' })
        this.fetchRecords()
      })
  }
})
