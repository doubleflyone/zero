<template>
  <div v-if="isMobile" class="inspection-card-list">
    <article v-for="(row, index) in records" :key="row.id" class="inspection-card">
      <div class="inspection-card__field">
        <span>序号</span><strong>{{ index + 1 }}</strong>
      </div>
      <div class="inspection-card__field">
        <span>分类</span><strong>{{ row.category }}</strong>
      </div>
      <div class="inspection-card__field">
        <span>巡检项</span><strong>{{ row.itemName }}</strong>
      </div>
      <div v-for="time in timeSlots" :key="time.key" class="inspection-card__field inspection-card__field--input">
        <span>{{ time.label }}</span>
        <div>
          <el-input
            v-if="row.inputType === 'text'"
            v-model="row[time.statusKey]"
            size="small"
            placeholder="请输入内容..."
           @blur="saveTextStatus(row, time)"
         />
         <el-select
            v-else-if="row.inputType === 'ab'"
            v-model="row[time.statusKey]"
            size="small"
            placeholder="请选择"
            @change="emit('update-status', row, time.key, $event)"
          >
            <el-option label="A" value="A" />
            <el-option label="B" value="B" />
          </el-select>
          <el-select
            v-else
            v-model="row[time.statusKey]"
            size="small"
            :class="`status-${row[time.statusKey]}`"
            placeholder="请选择状态"
            @change="emit('update-status', row, time.key, $event)"
          >
            <el-option label="正常" value="normal" />
            <el-option label="异常" value="abnormal" />
          </el-select>
          <div v-if="hasStatus(row[time.statusKey]) && row[time.inspectorKey]" class="inspector-text">
            巡检人: {{ row[time.inspectorKey] }}
          </div>
        </div>
      </div>
      <div class="inspection-card__field inspection-card__field--input">
        <span>备注</span>
        <el-input v-model="row.remarks" placeholder="点击输入备注..." @blur="emit('update-remarks', row)" />
      </div>
    </article>
  </div>

  <el-table
    v-else
    :data="records"
    :span-method="spanMethod"
    v-loading="loading"
    border
    class="mobile-card-table"
  >
    <el-table-column type="index" label="序号" label-class-name="col-序号" width="60" align="center" />
    <el-table-column prop="category" label="分类" label-class-name="col-分类" width="120" align="center" />
    <el-table-column prop="itemName" label="巡检项" label-class-name="col-巡检项" min-width="200" />

    <el-table-column v-for="time in timeSlots" :key="time.key" :label="time.label" :label-class-name="time.className" width="180" align="center">
      <template #default="{ row }">
        <el-input
          v-if="row.inputType === 'text'"
          v-model="row[time.statusKey]"
          size="small"
          placeholder="请输入内容..."
         @blur="saveTextStatus(row, time)"
       />
       <el-select
          v-else-if="row.inputType === 'ab'"
          v-model="row[time.statusKey]"
          size="small"
          placeholder="请选择"
          @change="emit('update-status', row, time.key, $event)"
        >
          <el-option label="A" value="A" />
          <el-option label="B" value="B" />
        </el-select>
        <el-select
          v-else
         v-model="row[time.statusKey]"
         size="small"
         :class="`status-${row[time.statusKey]}`"
         placeholder="请选择状态"
          @change="emit('update-status', row, time.key, $event)"
        >
          <el-option label="正常" value="normal" />
          <el-option label="异常" value="abnormal" />
        </el-select>
        <div v-if="hasStatus(row[time.statusKey]) && row[time.inspectorKey]" class="inspector-text">
          巡检人: {{ row[time.inspectorKey] }}
        </div>
      </template>
    </el-table-column>

    <el-table-column label="备注" label-class-name="col-备注" min-width="150">
      <template #default="{ row }">
        <el-input v-model="row.remarks" placeholder="点击输入备注..." @blur="emit('update-remarks', row)" />
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import '../styles/inspection-records.css'

defineProps({
  records: { type: Array, required: true },
  spanMethod: { type: Function, required: true },
  loading: { type: Boolean, default: false }
})

const emit = defineEmits(['update-status', 'update-remarks'])

const timeSlots = [
  { key: '00', label: 'UTC 00:00', className: 'col-utc00', statusKey: 'status_00', inspectorKey: 'inspector_00' },
  { key: '08', label: 'UTC 08:00', className: 'col-utc08', statusKey: 'status_08', inspectorKey: 'inspector_08' },
  { key: '16', label: 'UTC 16:00', className: 'col-utc16', statusKey: 'status_16', inspectorKey: 'inspector_16' }
]

const isMobile = ref(false)
const updateViewport = () => { isMobile.value = window.innerWidth <= 768 }

onMounted(() => {
  updateViewport()
  window.addEventListener('resize', updateViewport)
})
onBeforeUnmount(() => window.removeEventListener('resize', updateViewport))

const hasStatus = (value) => String(value ?? '').trim().length > 0

const saveTextStatus = (row, time) => {
  const status = String(row[time.statusKey] ?? '').trim()
  row[time.statusKey] = status
  emit('update-status', row, time.key, status)
}
</script>

<style>
@media (max-width: 768px) {
  .inspection-card-list {
    display: grid;
    gap: 16px;
    padding: 0 6px;
  }
  .inspection-card {
    overflow: hidden;
    border: 1px solid #e4ebf5;
    border-radius: 14px;
    background: #fff;
    box-shadow: 0 8px 20px rgba(15, 23, 42, .06);
  }
  .inspection-card__field {
    display: grid;
    grid-template-columns: 94px minmax(0, 1fr);
    align-items: center;
    min-height: 52px;
    padding: 13px 18px;
    border-bottom: 1px solid #edf1f6;
  }
  .inspection-card__field:last-child { border-bottom: 0; }
  .inspection-card__field > span {
    color: #64748b;
    font-size: 12px;
    font-weight: 700;
  }
  .inspection-card__field > strong {
    color: #334155;
    font-size: 14px;
    font-weight: 500;
    text-align: right;
    overflow-wrap: anywhere;
  }
  .inspection-card__field--input > div { min-width: 0; }
  .inspection-card__field--input .el-input,
  .inspection-card__field--input .el-select { width: 100%; }
  .inspection-card__field--input .inspector-text {
    margin-top: 6px;
    color: #94a3b8;
    font-size: 11px;
    text-align: right;
  }

  .mobile-card-table,
  .mobile-card-table .el-table__inner-wrapper,
  .mobile-card-table .el-table__body-wrapper,
  .mobile-card-table .el-scrollbar__wrap,
  .mobile-card-table .el-scrollbar__view,
  .mobile-card-table .el-table__body,
  .mobile-card-table .el-table__body tbody,
  .mobile-card-table .el-table__body tr {
    display: block;
    width: 100% !important;
    height: auto !important;
  }

  .mobile-card-table {
    overflow: visible !important;
    border: 0 !important;
    background: transparent !important;
    box-shadow: none !important;
  }
  .mobile-card-table .el-table__header-wrapper,
  .mobile-card-table .el-table__header,
  .mobile-card-table .el-table__inner-wrapper::before {
    display: none;
  }
  .mobile-card-table .el-table__body-wrapper,
  .mobile-card-table .el-scrollbar__wrap {
    overflow: visible !important;
  }
  .mobile-card-table .el-table__body tr {
    margin-bottom: 14px;
    overflow: hidden;
    border: 1px solid #e4ebf5;
    border-radius: 14px;
    background: #fff;
    box-shadow: 0 8px 20px rgba(15, 23, 42, .06);
  }
  .mobile-card-table .el-table__body td.el-table__cell {
    display: grid;
    grid-template-columns: 86px minmax(0, 1fr);
    align-items: center;
    width: 100% !important;
    min-height: 50px;
    padding: 10px 14px;
    border-right: 0;
    border-bottom: 1px solid #edf1f6;
    text-align: left;
  }
  .mobile-card-table .el-table__body td.el-table__cell:last-child { border-bottom: 0; }
  .mobile-card-table .el-table__body td.el-table__cell::before {
    color: #64748b;
    font-size: 12px;
    font-weight: 700;
  }
  .mobile-card-table .el-table__body td:nth-child(1)::before { content: '序号'; }
  .mobile-card-table .el-table__body td:nth-child(2)::before { content: '分类'; }
  .mobile-card-table .el-table__body td:nth-child(3)::before { content: '巡检项'; }
  .mobile-card-table .el-table__body td:nth-child(4)::before { content: 'UTC 00:00'; }
  .mobile-card-table .el-table__body td:nth-child(5)::before { content: 'UTC 08:00'; }
  .mobile-card-table .el-table__body td:nth-child(6)::before { content: 'UTC 16:00'; }
  .mobile-card-table .el-table__body td:nth-child(7)::before { content: '备注'; }
  .mobile-card-table .el-table__body td.el-table__cell .cell {
    min-width: 0;
    padding: 0;
    text-align: right;
    word-break: break-word;
  }
  .mobile-card-table .el-select,
  .mobile-card-table .el-input { width: 100%; }
  .mobile-card-table .inspector-text { margin-top: 5px; text-align: right; }
}
</style>
