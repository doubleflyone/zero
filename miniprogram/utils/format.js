// 日期工具函数
const padZero = (n) => (n < 10 ? '0' + n : '' + n)

// Date -> 'YYYY-MM-DD'
const formatDate = (date) => {
  const d = date instanceof Date ? date : new Date(date)
  return d.getFullYear() + '-' + padZero(d.getMonth() + 1) + '-' + padZero(d.getDate())
}

// 'YYYY-MM-DD' -> Date
const parseDate = (str) => {
  const parts = str.split('-')
  return new Date(parseInt(parts[0]), parseInt(parts[1]) - 1, parseInt(parts[2]))
}

// 在日期字符串上加减天数，返回新字符串
const addDays = (str, delta) => {
  const d = parseDate(str)
  d.setDate(d.getDate() + delta)
  return formatDate(d)
}

const today = () => formatDate(new Date())

// 'YYYY-MM-DD' -> 'M月D日'
const formatDisplayDate = (str) => {
  const parts = str.split('-')
  return parseInt(parts[1]) + '月' + parseInt(parts[2]) + '日'
}

// 处理后端 LocalDateTime 序列化（Jackson 默认输出数组如 [2024,1,15,10,30]）
const formatDateTime = (dt) => {
  if (!dt) return ''
  if (Array.isArray(dt)) {
    return dt[0] + '-' + padZero(dt[1]) + '-' + padZero(dt[2]) + ' ' +
           padZero(dt[3] || 0) + ':' + padZero(dt[4] || 0)
  }
  const s = String(dt)
  return s.length > 10 ? s.substring(0, 16).replace('T', ' ') : s
}

const formatDateOnly = (dt) => {
  if (!dt) return ''
  if (Array.isArray(dt)) {
    return dt[0] + '-' + padZero(dt[1]) + '-' + padZero(dt[2])
  }
  return String(dt).substring(0, 10)
}

module.exports = {
  padZero,
  formatDate,
  parseDate,
  addDays,
  today,
  formatDisplayDate,
  formatDateTime,
  formatDateOnly
}
