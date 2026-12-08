export const TIME_SLOT_DEFS = [
  { key: '00', label: 'UTC 00:00', statusKey: 'status_00' },
  { key: '08', label: 'UTC 08:00', statusKey: 'status_08' },
  { key: '16', label: 'UTC 16:00', statusKey: 'status_16' }
]

export const STATUS_FILTERS = {
  ALL: 'all',
  INCOMPLETE: 'incomplete',
  ABNORMAL: 'abnormal'
}

export const isFilledStatus = (value) => {
  const text = String(value ?? '').trim()
  return text.length > 0 && text !== 'pending'
}

export const isRecordAbnormal = (record) =>
  TIME_SLOT_DEFS.some((slot) => String(record?.[slot.statusKey] ?? '').trim() === 'abnormal')

export const isRecordIncomplete = (record) =>
  TIME_SLOT_DEFS.some((slot) => !isFilledStatus(record?.[slot.statusKey]))

export const computeSatelliteSummary = (records = []) => {
  const total = records.length
  const slots = TIME_SLOT_DEFS.map((slot) => {
    let filled = 0
    let abnormal = 0
    records.forEach((record) => {
      const val = String(record?.[slot.statusKey] ?? '').trim()
      if (isFilledStatus(val)) filled += 1
      if (val === 'abnormal') abnormal += 1
    })
    const percent = total > 0 ? Math.round((filled / total) * 100) : 0
    return {
      key: slot.key,
      label: slot.label,
      filled,
      total,
      percent,
      abnormal,
      isComplete: total > 0 && filled === total
    }
  })

  let abnormalCount = 0
  let incompleteCount = 0
  records.forEach((record) => {
    if (isRecordAbnormal(record)) abnormalCount += 1
    if (isRecordIncomplete(record)) incompleteCount += 1
  })

  const totalCells = total * TIME_SLOT_DEFS.length
  const filledCells = slots.reduce((sum, s) => sum + s.filled, 0)
  const overallPercent = totalCells > 0 ? Math.round((filledCells / totalCells) * 100) : 0

  return {
    total,
    slots,
    abnormalCount,
    incompleteCount,
    completedCount: total - incompleteCount,
    overallPercent,
    isAllDone: total > 0 && incompleteCount === 0
  }
}

export const computeSatelliteBadges = (allRecords = [], satellites = []) => {
  const result = {}
  satellites.forEach((sat) => {
    const satRecords = allRecords.filter((r) => r.satellite === sat)
    const summary = computeSatelliteSummary(satRecords)
    result[sat] = {
      total: summary.total,
      abnormalCount: summary.abnormalCount,
      incompleteCount: summary.incompleteCount,
      overallPercent: summary.overallPercent,
      isAllDone: summary.isAllDone
    }
  })
  return result
}

export const filterInspectionRecords = (
  records = [],
  { category, allCategoriesKey, statusFilter = STATUS_FILTERS.ALL } = {}
) => records.filter((record) => {
  if (category && category !== allCategoriesKey && String(record.category || '').trim() !== category) {
    return false
  }
  if (statusFilter === STATUS_FILTERS.INCOMPLETE) {
    return isRecordIncomplete(record)
  }
  if (statusFilter === STATUS_FILTERS.ABNORMAL) {
    return isRecordAbnormal(record)
  }
  return true
})

export const computeCategorySpans = (records = []) => {
  const spans = []
  let groupStart = 0
  records.forEach((record, index) => {
    if (index === 0 || record.category !== records[index - 1].category) {
      spans.push(1)
      groupStart = index
    } else {
      spans[groupStart] += 1
      spans.push(0)
    }
  })
  return spans
}
