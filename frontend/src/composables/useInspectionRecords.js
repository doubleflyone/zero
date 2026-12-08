import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { formatDate } from '../utils/inspectionExport'
import { apiFetch } from '../utils/api'

export const useInspectionRecords = ({ user, activeMenu = null }) => {
  const activeSatellite = ref('FY-2G')
  const currentDate = ref(new Date())
  const records = ref([])
  const tableLoading = ref(false)

  const filteredRecords = computed(() => records.value.filter(record => record.satellite === activeSatellite.value))
  const spanArr = computed(() => {
    const spans = []
    let groupStart = 0
    filteredRecords.value.forEach((record, index, list) => {
      if (index === 0 || record.category !== list[index - 1].category) {
        spans.push(1)
        groupStart = index
      } else {
        spans[groupStart] += 1
        spans.push(0)
      }
    })
    return spans
  })

  const objectSpanMethod = ({ rowIndex, columnIndex }) => {
    if (columnIndex !== 1) return undefined
    const rowspan = spanArr.value[rowIndex]
    return { rowspan, colspan: rowspan > 0 ? 1 : 0 }
  }

  const fetchRecords = async () => {
    if (!user.value) return
    tableLoading.value = true
    try {
      const response = await apiFetch(`/api/inspections?date=${formatDate(currentDate.value)}`)
      if (!response.ok) throw new Error('请求失败')
      records.value = (await response.json()).map(record => ({
        ...record,
        inputType: record.inputType || record.input_type || 'select'
      }))
    } catch (error) {
      console.error(error)
      records.value = []
      ElMessage.error('获取巡检数据失败')
    } finally {
      tableLoading.value = false
    }
  }

  const extractErrorMessage = async (response, fallback) => {
    try {
      const data = await response.json()
      return data?.message || fallback
    } catch {
      return fallback
    }
  }

  const updateStatus = async (row, timeSlot, status) => {
    try {
      const payload = { date: formatDate(currentDate.value), [`status_${timeSlot}`]: status }
      const response = await apiFetch(`/api/inspections/${row.id}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload)
      })
      if (!response.ok) throw new Error(await extractErrorMessage(response, '更新状态失败'))
      const updated = await response.json()
      row[`status_${timeSlot}`] = updated[`status_${timeSlot}`] || status
      row[`inspector_${timeSlot}`] = updated[`inspector_${timeSlot}`]
      records.value = [...records.value]
    } catch (error) {
      console.error('更新失败:', error)
      ElMessage.error(error.message || '更新状态失败')
      fetchRecords()
    }
  }

  const updateRemarks = async (row) => {
    try {
      const response = await apiFetch(`/api/inspections/${row.id}`, {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ date: formatDate(currentDate.value), remarks: row.remarks })
      })
      if (!response.ok) throw new Error(await extractErrorMessage(response, '保存备注失败'))
      row.remarks = (await response.json()).remarks || row.remarks
      records.value = [...records.value]
    } catch (error) {
      console.error('保存备注失败:', error)
      ElMessage.error(error.message || '保存备注失败')
      fetchRecords()
    }
  }

  const changeDay = (amount) => {
    const date = new Date(currentDate.value)
    date.setDate(date.getDate() + amount)
    currentDate.value = date
  }

  watch(currentDate, () => { if (!activeMenu || activeMenu.value === 'inspection') fetchRecords() })

  return { activeSatellite, currentDate, records, tableLoading, filteredRecords, objectSpanMethod, fetchRecords, updateStatus, updateRemarks, prevDay: () => changeDay(-1), nextDay: () => changeDay(1), today: () => { currentDate.value = new Date() } }
}
