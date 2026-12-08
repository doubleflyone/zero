import assert from 'node:assert/strict'
import test from 'node:test'

import { buildInspectionWorkbook } from './inspectionExport.js'

const makeRecord = (satellite, itemName, status00, status08 = '', status16 = '') => ({
  satellite,
  itemName,
  status_00: status00,
  status_08: status08,
  status_16: status16
})

const findRowByValue = (sheet, column, value) => {
  for (let row = 1; row <= sheet.rowCount; row += 1) {
    if (sheet.getCell(row, column).value === value) return row
  }
  return -1
}

test('groups measurement and orbit statuses exactly like the V5 reference table', async () => {
  const records = [
    makeRecord('FY-2G', '设备状态', 'normal'),
    makeRecord('FY-2G', '频谱状态', 'abnormal'),
    makeRecord('FY-2G', '作业结果', '已完成'),
    makeRecord('FY-2H', '设备状态', 'normal'),
    makeRecord('FY-2H', '频谱状态', 'normal'),
    makeRecord('FY-2H', '作业结果', '已完成'),
    makeRecord('FY-4A', '设备状态', 'normal'),
    makeRecord('FY-4A', '时间表', '已加载'),
    makeRecord('FY-4A', '任务执行情况', '执行中'),
    makeRecord('FY-4A', '残差', '正常'),
    makeRecord('FY-4A', '告警信息', '无'),
    makeRecord('FY-4A', '在线状态', 'normal'),
    makeRecord('FY-4B', '设备状态', 'normal'),
    makeRecord('FY-4B', '时间表', '已加载'),
    makeRecord('FY-4B', '任务执行情况', '已完成')
  ]

  const workbook = await buildInspectionWorkbook({
    records,
    date: new Date(2026, 7, 29),
    username: '测试巡检员'
  })

  const fy2 = workbook.getWorksheet('FY-2G_FY-2H')
  const fy2MeasurementRow = findRowByValue(fy2, 1, '测距')
  assert.notEqual(fy2MeasurementRow, -1)
  assert.equal(fy2.getCell(fy2MeasurementRow, 9).value, '测距')
  assert.equal(
    fy2.getCell(fy2MeasurementRow, 2).value,
    '设备状态：正常\n频谱状态：异常\n作业结果：已完成'
  )
  assert.equal(
    fy2.getCell(fy2MeasurementRow, 10).value,
    '设备状态：正常\n频谱状态：正常\n作业结果：已完成'
  )
  const fy2TemperatureRow = findRowByValue(fy2, 1, '天线塔基温度')
  assert.equal(fy2.getCell(fy2TemperatureRow, 7).border.diagonal.up, true)
  assert.equal(fy2.getCell(fy2TemperatureRow, 15).border.diagonal.up, true)
  assert.equal(fy2.pageSetup.fitToHeight, 1)

  const fy4 = workbook.getWorksheet('FY-4A_FY-4B')
  const fy4MeasurementRow = findRowByValue(fy4, 1, '测距设备监控')
  assert.notEqual(fy4MeasurementRow, -1)
  assert.equal(fy4.getCell(fy4MeasurementRow, 8).value, '测距设备监控')
  assert.equal(
    fy4.getCell(fy4MeasurementRow, 2).value,
    '设备状态：正常\n时间表：已加载\n任务执行情况：执行中'
  )
  assert.equal(
    fy4.getCell(fy4MeasurementRow, 9).value,
    '设备状态：正常\n时间表：已加载\n任务执行情况：已完成'
  )

  const orbitRow = findRowByValue(fy4, 1, '定轨作业界面')
  assert.notEqual(orbitRow, -1)
  assert.equal(
    fy4.getCell(orbitRow, 2).value,
    '残差：正常\n告警信息：无\n在线状态：正常'
  )
  const unavailableAntennaRow = findRowByValue(fy4, 8, '天线 S-AGC-A')
  assert.equal(fy4.getCell(unavailableAntennaRow, 1).border.diagonal.up, true)
  assert.equal(fy4.getCell(unavailableAntennaRow, 2).border.diagonal.up, true)
  assert.equal(fy4.pageSetup.fitToHeight, 1)
  assert.match(fy4.getCell(2, 1).value, /巡检人：测试巡检员/)
})

test('aggregates inspectors, remarks, FY-2H bottom slot, and custom added items', async () => {
  const bottomLabel = '乌兰察布业务运行是否正常（若有异常请备注故障情况）'
  const records = [
    {
      satellite: 'FY-2G',
      itemName: '天线状态',
      status_00: 'normal',
      inspector_00: '张三',
      status_08: 'normal',
      inspector_08: '李四',
      remarks: '使用备份天线'
    },
    {
      satellite: 'FY-2G',
      itemName: bottomLabel,
      status_00: '',
      status_08: 'normal',
      status_16: ''
    },
    {
      satellite: 'FY-2H',
      itemName: bottomLabel,
      status_00: 'normal',
      status_08: 'abnormal',
      status_16: '',
      remarks: '链路瞬断已恢复'
    },
    {
      satellite: 'FY-2G',
      itemName: '自定义新增项',
      inputType: 'text',
      status_00: '42.5'
    },
    {
      satellite: 'FY-2H',
      itemName: '备用电源切换',
      inputType: 'ab',
      status_00: 'B'
    },
    {
      satellite: 'FY-4A',
      itemName: '遥测待发指令数',
      inputType: 'text',
      status_00: '0',
      inspector_00: '王五'
    }
  ]

  const workbook = await buildInspectionWorkbook({
    records,
    date: new Date(2026, 7, 29),
    username: '导出操作员'
  })

  const fy2 = workbook.getWorksheet('FY-2G_FY-2H')
  assert.match(fy2.getCell(2, 1).value, /巡检人：张三、李四/)
  assert.equal(fy2.getCell(3, 1).value, '备注：FY-2G 天线状态：使用备份天线')

  const customRow = findRowByValue(fy2, 1, '自定义新增项')
  assert.notEqual(customRow, -1)
  assert.equal(fy2.getCell(customRow, 2).value, '42.5')
  assert.equal(fy2.getCell(customRow, 9).value, '备用电源切换')
  assert.equal(fy2.getCell(customRow, 10).value, 'A')
  assert.equal(fy2.getCell(customRow, 11).value, 'B ✓')

  const bottomRow = findRowByValue(fy2, 1, bottomLabel)
  assert.notEqual(bottomRow, -1)
  assert.equal(fy2.getCell(bottomRow, 4).value, '正常')
  assert.equal(fy2.getCell(bottomRow, 8).value, '链路瞬断已恢复')
  assert.equal(fy2.getCell(bottomRow, 12).value, 'UTC:16')

  const fy4 = workbook.getWorksheet('FY-4A_FY-4B')
  assert.match(fy4.getCell(2, 1).value, /巡检人：王五/)
  const teleRow = findRowByValue(fy4, 1, '遥测待发指令数')
  assert.notEqual(teleRow, -1)
  assert.equal(fy4.getCell(teleRow, 2).value, '0')
})
