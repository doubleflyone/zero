import assert from 'node:assert/strict'
import test from 'node:test'

import {
  STATUS_FILTERS,
  computeCategorySpans,
  computeSatelliteBadges,
  computeSatelliteSummary,
  filterInspectionRecords
} from './inspectionStats.js'

const sampleRecords = [
  { id: '1', satellite: 'FY-2G', category: '时统', itemName: '时间检查', status_00: 'normal', status_08: 'normal', status_16: 'normal' },
  { id: '2', satellite: 'FY-2G', category: '时统', itemName: '主机指示', status_00: 'abnormal', status_08: '', status_16: '' },
  { id: '3', satellite: 'FY-2G', category: '天线', itemName: '方位角度', status_00: '120.5', status_08: '120.6', status_16: 'pending' },
  { id: '4', satellite: 'FY-2H', category: '时统', itemName: '时间检查', status_00: 'normal', status_08: 'normal', status_16: 'normal' }
]

test('computes per-slot progress, abnormal count, and incomplete count accurately', () => {
  const fy2g = sampleRecords.filter((r) => r.satellite === 'FY-2G')
  const summary = computeSatelliteSummary(fy2g)

  assert.equal(summary.total, 3)
  assert.equal(summary.abnormalCount, 1)
  assert.equal(summary.incompleteCount, 2)
  assert.equal(summary.completedCount, 1)
  assert.equal(summary.isAllDone, false)
  assert.equal(summary.slots[0].filled, 3)
  assert.equal(summary.slots[0].abnormal, 1)
  assert.equal(summary.slots[0].percent, 100)
  assert.equal(summary.slots[1].filled, 2)
  assert.equal(summary.slots[2].filled, 1)
})

test('computes satellite badges across all satellites', () => {
  const badges = computeSatelliteBadges(sampleRecords, ['FY-2G', 'FY-2H', 'FY-4A'])
  assert.equal(badges['FY-2G'].abnormalCount, 1)
  assert.equal(badges['FY-2G'].isAllDone, false)
  assert.equal(badges['FY-2H'].isAllDone, true)
  assert.equal(badges['FY-2H'].overallPercent, 100)
  assert.equal(badges['FY-4A'].total, 0)
  assert.equal(badges['FY-4A'].isAllDone, false)
})

test('filters records by status and category and computes accurate spans', () => {
  const fy2g = sampleRecords.filter((r) => r.satellite === 'FY-2G')

  const incomplete = filterInspectionRecords(fy2g, {
    category: '__all__',
    allCategoriesKey: '__all__',
    statusFilter: STATUS_FILTERS.INCOMPLETE
  })
  assert.deepEqual(incomplete.map((r) => r.id), ['2', '3'])
  assert.deepEqual(computeCategorySpans(incomplete), [1, 1])

  const abnormal = filterInspectionRecords(fy2g, {
    category: '__all__',
    allCategoriesKey: '__all__',
    statusFilter: STATUS_FILTERS.ABNORMAL
  })
  assert.deepEqual(abnormal.map((r) => r.id), ['2'])

  const allSpans = computeCategorySpans(fy2g)
  assert.deepEqual(allSpans, [2, 0, 1])
})
