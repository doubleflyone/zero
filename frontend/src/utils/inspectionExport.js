export const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

const formatChineseDate = (date) => (
  `${date.getFullYear()}年${date.getMonth() + 1}月${date.getDate()}日`
)

const displayStatus = (status) => {
  if (!status) return ''
  return { normal: '正常', abnormal: '异常' }[status] || status
}

const BORDER = {
  top: { style: 'thin', color: { argb: 'FF000000' } },
  left: { style: 'thin', color: { argb: 'FF000000' } },
  bottom: { style: 'thin', color: { argb: 'FF000000' } },
  right: { style: 'thin', color: { argb: 'FF000000' } }
}

const styleCell = (cell, overrides = {}) => {
  cell.font = { name: 'Times New Roman', size: 11, color: { argb: 'FF000000' }, ...(overrides.font || {}) }
  cell.alignment = { horizontal: 'center', vertical: 'middle', wrapText: true, ...(overrides.alignment || {}) }
  cell.border = BORDER
}

const markUnavailable = (cell) => {
  cell.value = ''
  cell.border = {
    ...BORDER,
    diagonal: { up: true, down: false, style: 'thin', color: { argb: 'FF000000' } }
  }
}

// Row type constants
const NORMAL = 'normal'
const AB = 'ab'
const MULTILINE = 'multiline'
const EMPTY = 'empty'

// FY-2G / FY-2H 巡检项（文档表一，两侧卫星共用同一套项目）
const FY2_ROWS = [
  { type: NORMAL, name: '时统时间检查' },
  { type: NORMAL, name: '时统主机页面各指示状态' },
  { type: NORMAL, name: '天线状态' },
  { type: NORMAL, name: '天线方位驱动电机' },
  { type: NORMAL, name: '天线俯仰驱动电机' },
  { type: NORMAL, name: '天线方位角度' },
  { type: NORMAL, name: '天线俯仰角度' },
  { type: NORMAL, name: '天线塔基温度', unavailableSlots: ['16'] },
  { type: NORMAL, name: '天线塔基湿度', unavailableSlots: ['16'] },
  { type: NORMAL, name: '天线 AGC-A' },
  { type: NORMAL, name: '天线 AGC-B' },
  { type: NORMAL, name: '天线电平值曲线' },
  { type: NORMAL, name: '下行信号频谱监视' },
  { type: NORMAL, name: 'RT 分系统设备' },
  { type: NORMAL, name: '信道监控' },
  { type: NORMAL, name: '输出功率' },
  { type: NORMAL, name: '反射功率' },
  { type: AB, name: '调制器组在线', subLabels: ['A', 'B'] },
  { type: AB, name: '图像DPS、DPL', subLabels: ['A', 'B'] },
  { type: NORMAL, name: '图像输出' },
 { type: AB, name: '测控在线', subLabels: ['A', 'B'] },
  {
    type: MULTILINE,
    name: '测距',
    items: ['设备状态', '频谱状态', '作业结果']
  },
 { type: NORMAL, name: 'S/DB 文件' },
  { type: NORMAL, name: '服务器硬盘状态' }
]

// FY-2G/FY-2H 底部行（跨卫星汇总）
const FY2_BOTTOM = {
  label: '乌兰察布业务运行是否正常（若有异常请备注故障情况）',
  groups: [
    { start: 1, span: 3 },
    { start: 4, span: 4, text: 'UTC:0' },
    { start: 8, span: 4, text: 'UTC:08' },
    { start: 12, span: 5, text: 'UTC:16' }
  ]
}

// FY-4A / FY-4B 巡检项（文档表二，左右卫星项目不同）
const FY4_ROWS = [
  { type: NORMAL, left: '时统监控与B码解调时间一致?', right: '时统监控与B码解调时间一致?' },
  { type: NORMAL, left: '时统主机各指示', right: '时统主机各指示' },
  { type: NORMAL, left: '天线状态', right: '天线状态' },
  { type: NORMAL, left: '天线方位驱动电机', right: '天线方位驱动电机' },
  { type: NORMAL, left: '天线俯仰驱动电机', right: '天线俯仰驱动电机' },
  { type: NORMAL, left: '天线方位角度', right: '天线方位角度' },
  { type: NORMAL, left: '天线俯仰角度', right: '天线俯仰角度' },
  { type: NORMAL, left: '天线塔基温度', right: '天线塔基温度', unavailableSlots: ['16'] },
  { type: NORMAL, left: '天线塔基湿度', right: '天线塔基湿度', unavailableSlots: ['16'] },
  { type: NORMAL, left: '误差示波器', right: '误差示波器' },
  { type: NORMAL, left: '天线 X-AGC-A', right: '天线 ka-AGC-A' },
  { type: NORMAL, left: '天线 X-AGC-B', right: '天线 ka-AGC-B' },
  { type: NORMAL, left: '天线 S-AGC-A', right: '天线 X-AGC-A' },
  { type: NORMAL, left: '天线 S-AGC-B', right: '天线 X-AGC-B' },
  { type: EMPTY, left: '', right: '天线 S-AGC-A', diagonalLeft: true },
  { type: EMPTY, left: '', right: '天线 S-AGC-B', diagonalLeft: true },
  { type: NORMAL, left: '遥测待发指令数', right: '遥测待发指令数' },
  { type: NORMAL, left: '信道监控', right: '信道监控' },
  { type: NORMAL, left: '输出功率', right: '输出功率' },
  { type: NORMAL, left: '反射功率', right: '反射功率' },
  { type: NORMAL, left: '解调器 Eb/n0', right: '解调器 Eb/n0(Ka)' },
  { type: EMPTY, left: '', right: '解调器 Eb/n0(X)' },
 { type: AB, left: '测控(是否报警)', right: '测控(是否报警)', subLabels: ['主', '备'] },
  {
    type: MULTILINE,
    left: '测距设备监控',
    right: '测距设备监控',
    items: ['设备状态', '时间表', '任务执行情况']
  },
  {
    type: MULTILINE,
    left: '定轨作业界面',
    right: '定轨作业界面',
    items: ['残差', '告警信息', '在线状态']
  },
 { type: NORMAL, left: 'OMS 时间表', right: 'OMS 时间表' },
  { type: NORMAL, left: '服务器硬盘状态', right: '服务器硬盘状态' }
]

// 表配置
const FY2_CONFIG = {
  sheetName: 'FY-2G_FY-2H',
  totalCols: 16,
  colsPerSat: 8,
  satellites: ['FY-2G', 'FY-2H'],
  utcSpans: [3, 2, 2],
  utcLabels: ['UTC 00:00', 'UTC 08:00', 'UTC 16:00'],
  rows: FY2_ROWS,
  bottomRow: FY2_BOTTOM,
  colWidths: [22, 7, 7, 7, 10, 10, 10, 10, 22, 7, 7, 7, 10, 10, 10, 10]
}

const FY4_CONFIG = {
  sheetName: 'FY-4A_FY-4B',
  totalCols: 14,
  colsPerSat: 7,
  satellites: ['FY-4A', 'FY-4B'],
  utcSpans: [2, 2, 2],
  utcLabels: ['UTC 00:00', 'UTC 08:00', 'UTC 16:00'],
  rows: FY4_ROWS,
  bottomRow: null,
  colWidths: [22, 11, 11, 11, 11, 11, 11, 22, 11, 11, 11, 11, 11, 11]
}

const SLOTS = ['00', '08', '16']

const recordKey = (satellite, itemName) => `${String(satellite || '').trim()}|${String(itemName || '').trim()}`

const buildRecordMap = (records) => {
  const map = new Map()
  records.forEach((r) => {
    map.set(recordKey(r.satellite, r.itemName), r)
  })
  return map
}

const collectInspectors = (records, satellites, fallbackUsername) => {
  const satSet = new Set(satellites)
  const inspectors = []
  const seen = new Set()

  records.forEach((r) => {
    if (!satSet.has(String(r.satellite || '').trim())) return
    SLOTS.forEach((slot) => {
      const name = String(r[`inspector_${slot}`] || '').trim()
      if (name && !seen.has(name)) {
        seen.add(name)
        inspectors.push(name)
      }
    })
  })

  if (inspectors.length > 0) return inspectors.join('、')
  return fallbackUsername || ''
}

const collectRemarks = (records, satellites, excludedLabels = new Set()) => {
  const satSet = new Set(satellites)
  const items = []

  records.forEach((r) => {
    const sat = String(r.satellite || '').trim()
    const itemName = String(r.itemName || '').trim()
    const remark = String(r.remarks || '').trim()
    if (!satSet.has(sat) || !remark || excludedLabels.has(itemName)) return
    items.push(`${sat} ${itemName}：${remark}`)
  })

  return items
}

const collectExtraRecords = (records, satellite, consumedKeys) => {
  const sat = String(satellite || '').trim()
  return records.filter((r) => {
    const rSat = String(r.satellite || '').trim()
    const key = recordKey(rSat, r.itemName)
    return rSat === sat && !consumedKeys.has(key)
  })
}

const resolveBottomSlotValue = (slotRecords, slot, defaultText) => {
  const statusKey = `status_${slot}`
  const statuses = slotRecords
    .filter(Boolean)
    .map((r) => ({
      status: String(r[statusKey] || '').trim(),
      remarks: String(r.remarks || '').trim()
    }))
    .filter((entry) => entry.status.length > 0)

  if (statuses.length === 0) return defaultText

  const abnormals = statuses.filter((entry) => entry.status === 'abnormal')
  if (abnormals.length > 0) {
    const abnormalRemarks = abnormals.map((entry) => entry.remarks).filter(Boolean)
    return abnormalRemarks.length > 0 ? abnormalRemarks.join('；') : '异常'
  }

  return displayStatus(statuses[0].status) || defaultText
}

const writeAbCells = (ws, rowIdx, ranges, record, subLabels) => {
  const [l1, l2] = subLabels
  ranges.forEach((r, ti) => {
    const statusKey = `status_${SLOTS[ti]}`
    const statusVal = record ? (record[statusKey] || '') : ''
    if (r.span >= 3) {
      const c1 = ws.getCell(rowIdx, r.start)
      c1.value = statusVal === 'A' ? `${l1} ✓` : l1
      styleCell(c1, { font: { bold: true } })
      if (r.span - 1 > 1) ws.mergeCells(rowIdx, r.start + 1, rowIdx, r.end)
      const c2 = ws.getCell(rowIdx, r.start + 1)
      c2.value = statusVal === 'B' ? `${l2} ✓` : l2
      styleCell(c2, { font: { bold: true } })
    } else {
      const c1 = ws.getCell(rowIdx, r.start)
      c1.value = statusVal === 'A' ? `${l1} ✓` : l1
      styleCell(c1, { font: { bold: true } })
      const c2 = ws.getCell(rowIdx, r.end)
      c2.value = statusVal === 'B' ? `${l2} ✓` : l2
      styleCell(c2, { font: { bold: true } })
    }
  })
}

const utcColRanges = (config, side) => {
  const startBase = side === 0 ? 2 : config.colsPerSat + 2
  const ranges = []
  let col = startBase
  for (const span of config.utcSpans) {
    ranges.push({ start: col, end: col + span - 1, span })
    col += span
  }
  return ranges
}

const itemCol = (config, side) => (side === 0 ? 1 : config.colsPerSat + 1)

const buildSheet = (workbook, config, records, recordMap, date, username) => {
  const ws = workbook.addWorksheet(config.sheetName, {
    views: [{ state: 'frozen', ySplit: 5, showGridLines: false }],
    pageSetup: {
      paperSize: 9,
      orientation: 'landscape',
      fitToPage: true,
      fitToWidth: 1,
      fitToHeight: 1,
      horizontalCentered: true,
      margins: { left: 0.3, right: 0.3, top: 0.2, bottom: 0.2, header: 0.1, footer: 0.1 }
    }
  })

  ws.columns = config.colWidths.map((w) => ({ width: w }))

  const tc = config.totalCols
  const inspectorsText = collectInspectors(records, config.satellites, username)
  const excludedRemarkItems = new Set(config.bottomRow ? [config.bottomRow.label] : [])
  const remarkItems = collectRemarks(records, config.satellites, excludedRemarkItems)

  // Row 1: 标题
  ws.mergeCells(1, 1, 1, tc)
  const titleCell = ws.getCell(1, 1)
  titleCell.value = '维护岗机房巡检记录表'
  titleCell.font = { name: 'Times New Roman', size: 16, bold: true, color: { argb: 'FF000000' } }
  titleCell.alignment = { horizontal: 'center', vertical: 'middle' }
  ws.getRow(1).height = 30

  // Row 2: 日期/岗位/巡检人（优先汇总当日实际填报的巡检人，空表时回退为当前导出人）
  ws.mergeCells(2, 1, 2, tc)
  const dateCell = ws.getCell(2, 1)
  dateCell.value = `日期：${formatChineseDate(date)}        维护岗：                    加强岗：                    巡检人：${inspectorsText}`
  dateCell.font = { name: 'Times New Roman', size: 11, bold: true, color: { argb: 'FF000000' } }
  dateCell.alignment = { horizontal: 'center', vertical: 'middle' }
  ws.getRow(2).height = 24

  // Row 3: 备注（汇总当日各巡检项填写的备注；无备注时保留默认提示）
  ws.mergeCells(3, 1, 3, tc)
  const noteCell = ws.getCell(3, 1)
  const noteText = remarkItems.length > 0
    ? `备注：${remarkItems.join('；')}`
    : '备注：（如使用备份天线或设备正在维修、制控、地影等）'
  noteCell.value = noteText
  noteCell.font = { name: 'Times New Roman', size: 11, color: { argb: 'FF404040' } }
  noteCell.alignment = { horizontal: 'left', vertical: 'middle', wrapText: true }
  ws.getRow(3).height = remarkItems.length > 0
    ? Math.max(22, Math.ceil(noteText.length / 60) * 18)
    : 20

  // Row 4: UTC 时段表头
  for (let side = 0; side < 2; side++) {
    const ic = itemCol(config, side)
    const icell = ws.getCell(4, ic)
    icell.value = '巡检时间'
    styleCell(icell, { font: { bold: true } })

    const ranges = utcColRanges(config, side)
    config.utcLabels.forEach((label, i) => {
      const r = ranges[i]
      if (r.span > 1) ws.mergeCells(4, r.start, 4, r.end)
      const cell = ws.getCell(4, r.start)
      cell.value = label
      styleCell(cell, { font: { bold: true } })
    })
  }
  ws.getRow(4).height = 22

  // Row 5: 卫星名称
  for (let side = 0; side < 2; side++) {
    const start = side === 0 ? 1 : config.colsPerSat + 1
    const end = side === 0 ? config.colsPerSat : tc
    ws.mergeCells(5, start, 5, end)
    const cell = ws.getCell(5, start)
    cell.value = config.satellites[side]
    styleCell(cell, { font: { bold: true, size: 12 } })
  }
  ws.getRow(5).height = 22

  // 记录已被标准 V5 模板消费的巡检项，后续将管理员新增/改名的扩展项自动附加到表格中。
  const consumedKeys = new Set()

  // Row 6+: 标准巡检项
  let rowIdx = 6
  config.rows.forEach((row) => {
    const leftName = row.left !== undefined ? row.left : row.name
    const rightName = row.right !== undefined ? row.right : row.name

    for (let side = 0; side < 2; side++) {
      const itemName = side === 0 ? leftName : rightName
      const sat = config.satellites[side]
      const ic = itemCol(config, side)
      const ranges = utcColRanges(config, side)

      // 项目名称列
      const iCell = ws.getCell(rowIdx, ic)
      iCell.value = itemName
      styleCell(iCell, {
        alignment: { horizontal: 'left', vertical: 'middle', wrapText: true }
      })
      if (row.diagonalLeft && side === 0) markUnavailable(iCell)

      const key = recordKey(sat, itemName)
      const record = recordMap.get(key)
      if (itemName) consumedKeys.add(key)

      if (row.type === AB) {
        writeAbCells(ws, rowIdx, ranges, record, row.subLabels)
      } else if (row.type === MULTILINE) {
        // 参考表中的组合行：左侧显示分组名，每个时段单元格内逐项显示状态。
        row.items.forEach((nestedItemName) => consumedKeys.add(recordKey(sat, nestedItemName)))
        ranges.forEach((r, ti) => {
          if (r.span > 1) ws.mergeCells(rowIdx, r.start, rowIdx, r.end)
          const cell = ws.getCell(rowIdx, r.start)
          const statusKey = `status_${SLOTS[ti]}`
          cell.value = row.items.map((nestedItemName) => {
            const nestedRecord = recordMap.get(recordKey(sat, nestedItemName))
            const status = nestedRecord ? displayStatus(nestedRecord[statusKey]) : ''
            return `${nestedItemName}：${status}`
          }).join('\n')
          styleCell(cell, { alignment: { horizontal: 'left', vertical: 'middle', wrapText: true } })
        })
      } else {
        // 普通行或空行
        ranges.forEach((r, ti) => {
          if (r.span > 1) ws.mergeCells(rowIdx, r.start, rowIdx, r.end)
          const cell = ws.getCell(rowIdx, r.start)
          const statusKey = `status_${SLOTS[ti]}`
          styleCell(cell)
          const unavailable = (row.diagonalLeft && side === 0)
            || (row.unavailableSlots || []).includes(SLOTS[ti])
          if (unavailable) {
            markUnavailable(cell)
          } else {
            const statusVal = record ? displayStatus(record[statusKey]) : ''
            cell.value = statusVal || ''
          }
        })
      }
    }

    ws.getRow(rowIdx).height = row.type === MULTILINE ? 56 : 22
    rowIdx++
  })

  if (config.bottomRow) {
    config.satellites.forEach((sat) => consumedKeys.add(recordKey(sat, config.bottomRow.label)))
  }

  // 动态附加管理员新增或重命名、未在固定 V5 行中匹配到的自定义巡检项
  const extraLeft = collectExtraRecords(records, config.satellites[0], consumedKeys)
  const extraRight = collectExtraRecords(records, config.satellites[1], consumedKeys)
  const extraCount = Math.max(extraLeft.length, extraRight.length)

  for (let i = 0; i < extraCount; i++) {
    const pair = [extraLeft[i] || null, extraRight[i] || null]
    for (let side = 0; side < 2; side++) {
      const record = pair[side]
      const ic = itemCol(config, side)
      const ranges = utcColRanges(config, side)
      const iCell = ws.getCell(rowIdx, ic)
      iCell.value = record ? record.itemName : ''
      styleCell(iCell, {
        alignment: { horizontal: 'left', vertical: 'middle', wrapText: true }
      })

      if (record && (record.inputType === 'ab' || record.input_type === 'ab')) {
        writeAbCells(ws, rowIdx, ranges, record, ['A', 'B'])
      } else {
        ranges.forEach((r, ti) => {
          if (r.span > 1) ws.mergeCells(rowIdx, r.start, rowIdx, r.end)
          const cell = ws.getCell(rowIdx, r.start)
          const statusKey = `status_${SLOTS[ti]}`
          styleCell(cell)
          cell.value = record ? (displayStatus(record[statusKey]) || '') : ''
        })
      }
    }
    ws.getRow(rowIdx).height = 22
    rowIdx++
  }

  // 底部行（仅 FY-2G/FY-2H，逐时段合并检查双星数据）
  if (config.bottomRow) {
    const br = config.bottomRow
    const bottomRecords = config.satellites.map((sat) => recordMap.get(recordKey(sat, br.label)))
    br.groups.forEach((g) => {
      const end = g.start + g.span - 1
      if (g.span > 1) ws.mergeCells(rowIdx, g.start, rowIdx, end)
      const cell = ws.getCell(rowIdx, g.start)
      if (g.text) {
        const slot = g.text === 'UTC:0' ? '00' : g.text === 'UTC:08' ? '08' : '16'
        cell.value = resolveBottomSlotValue(bottomRecords, slot, g.text)
      } else {
        cell.value = br.label
      }
      styleCell(cell, { font: { bold: true } })
    })
    ws.getRow(rowIdx).height = 22
    rowIdx++
  }

  // 页面设置
  ws.pageSetup.printArea = `A1:${ws.getColumn(tc).letter}${rowIdx - 1}`
  ws.pageSetup.printTitlesRow = '4:5'
  ws.headerFooter.oddFooter = '&C第 &P 页 / 共 &N 页'

  return ws
}

export const buildInspectionWorkbook = async ({ records, date, username, ExcelJS: customExcelJS }) => {
  let ExcelJS = customExcelJS
  if (!ExcelJS) {
    const excelJsModule = await import('exceljs')
    ExcelJS = excelJsModule.default || excelJsModule
  }
  const workbook = new ExcelJS.Workbook()
  workbook.creator = '设备巡检管理系统'
  workbook.created = new Date()
  workbook.modified = new Date()

  const recordMap = buildRecordMap(records)

  buildSheet(workbook, FY2_CONFIG, records, recordMap, date, username)
  buildSheet(workbook, FY4_CONFIG, records, recordMap, date, username)

  return workbook
}

const downloadWorkbook = async (workbook, fileName) => {
  const buffer = await workbook.xlsx.writeBuffer()
  const blob = new Blob([buffer], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
  })
  const url = window.URL ? window.URL.createObjectURL(blob) : URL.createObjectURL(blob)
  const link = document.createElement('a')
  try {
    link.href = url
    link.download = fileName
    document.body.appendChild(link)
    link.click()
  } finally {
    link.remove()
    if (window.URL) window.URL.revokeObjectURL(url)
    else URL.revokeObjectURL(url)
  }
}

export const exportInspectionRecords = async ({ records, date, username }) => {
  const dateText = formatDate(date)
  const workbook = await buildInspectionWorkbook({ records, date, username })
  const fileName = `机房巡检记录表_${dateText}.xlsx`
  await downloadWorkbook(workbook, fileName)
  return fileName
}
