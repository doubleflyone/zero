<template>
  <div class="content-wrapper">
    <div class="toolbar">
      <h3>每日巡检表</h3>
      <div class="date-controls">
        <el-button :icon="ArrowLeft" circle @click="prevDay" />
        <el-date-picker
          v-model="currentDate"
          type="date"
          placeholder="选择日期"
          format="YYYY年MM月DD日"
          :clearable="false"
          style="width: 150px; margin: 0 10px;"
        />
        <el-button :icon="ArrowRight" circle @click="nextDay" />
        <el-button @click="today" style="margin-left: 10px;">回到今天</el-button>
      </div>

      <el-button
        type="primary"
        :icon="Upload"
        :disabled="!records || records.length === 0"
        @click="exportToExcel"
      >
        导出 Excel
      </el-button>
    </div>

    <el-tabs v-model="activeSatellite" class="satellite-tabs">
      <el-tab-pane v-for="sat in SATELLITES" :key="sat" :name="sat">
        <template #label>
          <span class="sat-tab-label">
            <span>{{ sat }}</span>
            <span
              v-if="satelliteBadges[sat]?.abnormalCount > 0"
              class="sat-badge sat-badge--alert"
              :title="`${satelliteBadges[sat].abnormalCount} 项异常`"
            >
              {{ satelliteBadges[sat].abnormalCount }}
            </span>
            <span
              v-else-if="satelliteBadges[sat]?.isAllDone"
              class="sat-badge sat-badge--done"
              title="全部时段已完成"
            />
          </span>
        </template>
      </el-tab-pane>
    </el-tabs>

    <section v-if="filteredRecords.length" class="progress-overview" aria-label="巡检进度概览">
      <div class="progress-slots">
        <div
          v-for="slot in satelliteSummary.slots"
          :key="slot.key"
          class="progress-slot"
          :class="{
            'is-complete': slot.isComplete && slot.abnormal === 0,
            'is-alert': slot.abnormal > 0
          }"
        >
          <div class="progress-slot__head">
            <span class="progress-slot__label">{{ slot.label }}</span>
            <span class="progress-slot__meta">
              <strong>{{ slot.filled }}/{{ slot.total }}</strong>
              <span v-if="slot.abnormal > 0" class="progress-slot__alert">异常 {{ slot.abnormal }}</span>
              <span v-else class="progress-slot__pct">{{ slot.percent }}%</span>
            </span>
          </div>
          <div class="progress-track">
            <div class="progress-fill" :style="{ width: `${slot.percent}%` }" />
          </div>
        </div>
      </div>

      <div class="status-filters" role="group" aria-label="状态快捷筛选">
        <button
          type="button"
          class="status-pill"
          :class="{ 'is-active': activeStatusFilter === STATUS_FILTERS.ALL }"
          @click="activeStatusFilter = STATUS_FILTERS.ALL"
        >
          全部
          <span>{{ satelliteSummary.total }}</span>
        </button>
        <button
          type="button"
          class="status-pill status-pill--todo"
          :class="{ 'is-active': activeStatusFilter === STATUS_FILTERS.INCOMPLETE }"
          @click="activeStatusFilter = STATUS_FILTERS.INCOMPLETE"
        >
          未填完
          <span>{{ satelliteSummary.incompleteCount }}</span>
        </button>
        <button
          type="button"
          class="status-pill status-pill--alert"
          :class="{ 'is-active': activeStatusFilter === STATUS_FILTERS.ABNORMAL }"
          @click="activeStatusFilter = STATUS_FILTERS.ABNORMAL"
        >
          异常项
          <span>{{ satelliteSummary.abnormalCount }}</span>
        </button>
      </div>
    </section>

    <nav v-if="inspectionCategories.length" class="category-nav" aria-label="巡检分类导航">
      <span class="category-nav__title">分类导航</span>
      <div class="category-nav__scroller">
        <button
          type="button"
          class="category-nav__item"
          :class="{ 'is-active': activeInspectionCategory === ALL_CATEGORIES }"
          @click="activeInspectionCategory = ALL_CATEGORIES"
        >
          全部
          <span>{{ filteredRecords.length }}</span>
        </button>
        <button
          v-for="category in inspectionCategories"
          :key="category.name"
          type="button"
          class="category-nav__item"
          :class="{ 'is-active': activeInspectionCategory === category.name }"
          @click="activeInspectionCategory = category.name"
        >
          {{ category.name }}
          <span>{{ category.count }}</span>
        </button>
      </div>
    </nav>

    <InspectionRecordsTable
      :records="visibleInspectionRecords"
      :span-method="inspectionSpanMethod"
      :loading="tableLoading"
      @update-status="updateStatus"
      @update-remarks="updateRemarks"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref, toRef, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { ArrowLeft, ArrowRight, Upload } from '@element-plus/icons-vue'
import InspectionRecordsTable from './InspectionRecordsTable.vue'
import { useInspectionRecords } from '../composables/useInspectionRecords'
import { exportInspectionRecords } from '../utils/inspectionExport'
import {
  STATUS_FILTERS,
  computeCategorySpans,
  computeSatelliteBadges,
  computeSatelliteSummary,
  filterInspectionRecords
} from '../utils/inspectionStats'

const SATELLITES = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B']
const ALL_CATEGORIES = '__all_categories__'

const props = defineProps({
  user: { type: Object, required: true }
})

const userRef = toRef(props, 'user')
const {
  activeSatellite,
  currentDate,
  tableLoading,
  filteredRecords,
  records,
  fetchRecords,
  updateStatus,
  updateRemarks,
  prevDay,
  nextDay,
  today
} = useInspectionRecords({ user: userRef })

const activeInspectionCategory = ref(ALL_CATEGORIES)
const activeStatusFilter = ref(STATUS_FILTERS.ALL)

const satelliteSummary = computed(() => computeSatelliteSummary(filteredRecords.value))
const satelliteBadges = computed(() => computeSatelliteBadges(records.value, SATELLITES))

const inspectionCategories = computed(() => {
  const counts = new Map()
  filteredRecords.value.forEach((record) => {
    const category = String(record.category || '').trim()
    if (category) counts.set(category, (counts.get(category) || 0) + 1)
  })
  return Array.from(counts, ([name, count]) => ({ name, count }))
})

const visibleInspectionRecords = computed(() =>
  filterInspectionRecords(filteredRecords.value, {
    category: activeInspectionCategory.value,
    allCategoriesKey: ALL_CATEGORIES,
    statusFilter: activeStatusFilter.value
  })
)

const visibleSpanArr = computed(() => computeCategorySpans(visibleInspectionRecords.value))

const inspectionSpanMethod = ({ rowIndex, columnIndex }) => {
  if (columnIndex !== 1) return undefined
  const rowspan = visibleSpanArr.value[rowIndex] ?? 0
  return { rowspan, colspan: rowspan > 0 ? 1 : 0 }
}

watch([activeSatellite, currentDate], () => {
  activeInspectionCategory.value = ALL_CATEGORIES
  activeStatusFilter.value = STATUS_FILTERS.ALL
})

watch(inspectionCategories, (categories) => {
  if (
    activeInspectionCategory.value !== ALL_CATEGORIES &&
    !categories.some((category) => category.name === activeInspectionCategory.value)
  ) {
    activeInspectionCategory.value = ALL_CATEGORIES
  }
})

const exportToExcel = async () => {
  if (!records.value || records.value.length === 0) {
    ElMessage.warning('当前没有可导出的巡检数据')
    return
  }
  try {
    const fileName = await exportInspectionRecords({
      records: records.value,
      date: currentDate.value,
      username: props.user?.name || props.user?.username || ''
    })
    ElMessage.success(`导出成功：${fileName}`)
  } catch (error) {
    console.error('导出巡检表失败', error)
    ElMessage.error('导出失败，请稍后重试')
  }
}

onMounted(fetchRecords)
</script>

<style scoped>
.date-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.sat-tab-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.sat-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 999px;
}

.sat-badge--alert {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  background: #ef4444;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}

.sat-badge--done {
  width: 8px;
  height: 8px;
  background: #16a34a;
}

.progress-overview {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin-top: 14px;
  padding: 14px 16px;
  border: 1px solid var(--line, #e5eaf3);
  border-radius: 14px;
  background: var(--surface, rgba(255, 255, 255, 0.94));
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.035);
}

.progress-slots {
  display: grid;
  flex: 1 1 520px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.progress-slot {
  padding: 10px 12px;
  border: 1px solid #e6edf7;
  border-radius: 10px;
  background: #f8fbff;
}

.progress-slot.is-complete {
  border-color: #bbf7d0;
  background: #f0fdf4;
}

.progress-slot.is-alert {
  border-color: #fecaca;
  background: #fef2f2;
}

.progress-slot__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 12px;
}

.progress-slot__label {
  color: #475569;
  font-weight: 700;
}

.progress-slot__meta {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #334155;
}

.progress-slot__pct {
  color: #64748b;
  font-weight: 600;
}

.progress-slot__alert {
  padding: 1px 6px;
  border-radius: 999px;
  background: #fee2e2;
  color: #dc2626;
  font-size: 11px;
  font-weight: 700;
}

.progress-track {
  height: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #e2e8f0;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #2563eb, #0ea5e9);
  transition: width 0.25s ease;
}

.progress-slot.is-complete .progress-fill {
  background: linear-gradient(90deg, #16a34a, #22c55e);
}

.progress-slot.is-alert .progress-fill {
  background: linear-gradient(90deg, #dc2626, #f87171);
}

.status-filters {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 36px;
  padding: 0 13px;
  border: 1px solid #dbe6f5;
  border-radius: 999px;
  background: #fff;
  color: #475569;
  cursor: pointer;
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  transition: all 0.18s ease;
}

.status-pill span {
  display: inline-grid;
  min-width: 20px;
  height: 20px;
  place-items: center;
  padding: 0 5px;
  border-radius: 999px;
  background: #edf2f7;
  color: #475569;
  font-size: 11px;
}

.status-pill.is-active {
  border-color: #2563eb;
  background: #2563eb;
  color: #fff;
}

.status-pill.is-active span {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
}

.status-pill--todo {
  border-color: #fde68a;
  color: #b45309;
}

.status-pill--todo span {
  background: #fef3c7;
  color: #b45309;
}

.status-pill--todo.is-active {
  border-color: #d97706;
  background: #d97706;
  color: #fff;
}

.status-pill--alert {
  border-color: #fecaca;
  color: #dc2626;
}

.status-pill--alert span {
  background: #fee2e2;
  color: #dc2626;
}

.status-pill--alert.is-active {
  border-color: #dc2626;
  background: #dc2626;
  color: #fff;
}

.category-nav {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 14px;
  padding: 10px 12px;
  border: 1px solid var(--line, #e5eaf3);
  border-radius: 14px;
  background: var(--surface, rgba(255, 255, 255, 0.94));
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.035);
}

.category-nav__title {
  flex: 0 0 auto;
  padding-left: 4px;
  color: #475569;
  font-size: 13px;
  font-weight: 700;
}

.category-nav__scroller {
  display: flex;
  min-width: 0;
  gap: 8px;
  overflow-x: auto;
  padding: 2px;
  scrollbar-width: thin;
}

.category-nav__item {
  display: inline-flex;
  min-height: 36px;
  align-items: center;
  gap: 7px;
  padding: 0 14px;
  flex: 0 0 auto;
  border: 1px solid #dbe6f5;
  border-radius: 999px;
  background: #f8fbff;
  color: #475569;
  cursor: pointer;
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  transition: border-color 0.18s ease, background 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;
}

.category-nav__item:hover {
  border-color: #93c5fd;
  color: var(--brand, #2563eb);
}

.category-nav__item:focus-visible {
  outline: 3px solid rgba(37, 99, 235, 0.2);
  outline-offset: 2px;
}

.category-nav__item span {
  display: inline-grid;
  min-width: 20px;
  height: 20px;
  place-items: center;
  padding: 0 5px;
  border-radius: 999px;
  background: #e8eef8;
  color: #64748b;
  font-size: 11px;
}

.category-nav__item.is-active {
  border-color: var(--brand, #2563eb);
  background: linear-gradient(135deg, var(--brand, #2563eb), #0ea5e9);
  box-shadow: 0 5px 12px rgba(37, 99, 235, 0.2);
  color: #fff;
}

.category-nav__item.is-active span {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
}

:deep(.inspector-text) {
  font-size: 11px;
  color: #909399;
  margin-top: 4px;
}

:deep(.status-normal .el-select__wrapper),
:deep(.status-normal .el-input__wrapper) {
  background-color: #f0f9eb !important;
  box-shadow: 0 0 0 1px #67c23a inset !important;
}

:deep(.status-normal .el-select__placeholder),
:deep(.status-normal .el-input__inner) {
  color: #67c23a !important;
  font-weight: bold !important;
}

:deep(.status-abnormal .el-select__wrapper),
:deep(.status-abnormal .el-input__wrapper) {
  background-color: #fef0f0 !important;
  box-shadow: 0 0 0 1px #f56c6c inset !important;
}

:deep(.status-abnormal .el-select__placeholder),
:deep(.status-abnormal .el-input__inner) {
  color: #f56c6c !important;
  font-weight: bold !important;
}

:deep(.status-pending .el-select__wrapper),
:deep(.status-pending .el-input__wrapper) {
  background-color: #f4f4f5 !important;
  box-shadow: 0 0 0 1px #909399 inset !important;
}

:deep(.status-pending .el-select__placeholder),
:deep(.status-pending .el-input__inner) {
  color: #909399 !important;
  font-weight: bold !important;
}

@media (max-width: 768px) {
  .progress-overview {
    margin-top: 10px;
    padding: 12px;
    border-radius: 12px;
  }

  .progress-slots {
    flex-basis: 100%;
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .status-filters {
    width: 100%;
  }

  .status-pill {
    flex: 1 1 auto;
    justify-content: center;
    min-height: 34px;
    padding: 0 10px;
    font-size: 12px;
  }

  .category-nav {
    margin-top: 10px;
    padding: 8px;
    border-radius: 12px;
  }

  .category-nav__title {
    display: none;
  }

  .category-nav__scroller {
    width: 100%;
  }

  .category-nav__item {
    min-height: 34px;
    padding: 0 12px;
  }

  .date-controls {
    --mobile-date-control-width: 250px;
    display: grid;
    grid-template-columns: 42px 150px 42px;
    justify-content: center;
    gap: 8px;
    width: var(--mobile-date-control-width);
    margin: 0 auto;
  }

  .date-controls :deep(.el-date-editor),
  .date-controls :deep(.el-date-picker) {
    width: 100% !important;
    margin: 0 !important;
  }

  .date-controls :deep(.el-button) {
    width: 42px;
    min-width: 42px;
    height: 42px;
    padding: 0;
    border-color: #dbe6f5;
    background: #f8fbff;
    color: #2563eb;
  }

  .date-controls :deep(.el-button:last-child) {
    grid-column: 1 / -1;
    width: 100%;
    height: 38px;
    padding: 0 14px;
    margin-left: 0 !important;
    border-color: #dbe6f5;
    background: #f8fbff;
    color: #475569;
  }
}
</style>
