<template>
  <div class="content-wrapper">
    <div class="toolbar">
      <h3>巡检项管理</h3>
      <div class="toolbar-actions">
        <el-button type="success" @click="openCategoryDialog">添加分类</el-button>
        <el-button type="primary" @click="openItemDialog()">添加巡检项</el-button>
      </div>
    </div>

    <el-tabs v-model="activeItemSatellite" class="satellite-tabs">
      <el-tab-pane v-for="sat in SATELLITES" :key="sat" :label="sat" :name="sat" />
    </el-tabs>

    <InspectionItemsTable
      :items="filteredItemList"
      :loading="itemTableLoading"
      :span-method="itemSpanMethod"
      :span-array="itemSpanArr"
      :editing-category="editingCategory"
      :category-name="newCategoryName"
      :is-first="isFirstInCategory"
      :is-last="isLastInCategory"
      @edit-item="openItemDialog"
      @delete-item="handleDeleteItem"
      @move-up="moveItemUp"
      @move-down="moveItemDown"
      @edit-category="startEditCategory"
      @category-up="moveCategoryUp"
      @category-down="moveCategoryDown"
      @save-category="saveCategoryName"
      @cancel-category="editingCategory = null"
      @update:category-name="newCategoryName = $event"
    />

    <InspectionItemDialog
      v-model:visible="itemDialogVisible"
      :form="itemForm"
      :categories="availableCategories"
      :loading="saveItemLoading"
      @save="handleSaveItem"
    />

    <el-dialog title="添加新分类" v-model="categoryDialogVisible" width="min(500px, 92vw)">
      <el-form :model="categoryForm" label-width="100px">
        <el-form-item label="所属卫星">
          <el-select v-model="categoryForm.satellite" style="width: 100%;">
            <el-option v-for="sat in SATELLITES" :key="sat" :label="sat" :value="sat" />
          </el-select>
        </el-form-item>
        <el-form-item label="新分类名称">
          <el-input v-model="categoryForm.category" placeholder="请输入新分类名称" />
        </el-form-item>
        <el-form-item label="初始巡检项">
          <el-input v-model="categoryForm.name" placeholder="请输入该分类下的第一个巡检项名称" />
        </el-form-item>
        <el-form-item label="输入类型">
          <el-radio-group v-model="categoryForm.inputType">
            <el-radio value="select">选择（正常/异常）</el-radio>
            <el-radio value="text">文本输入</el-radio>
            <el-radio value="ab">A/B 切换</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="categoryDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saveCategoryLoading" @click="handleSaveCategory">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import InspectionItemDialog from './InspectionItemDialog.vue'
import InspectionItemsTable from './InspectionItemsTable.vue'
import { apiFetch } from '../utils/api'

const SATELLITES = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B']

const activeItemSatellite = ref('FY-2G')
const itemList = ref([])
const itemTableLoading = ref(false)
const itemDialogVisible = ref(false)
const saveItemLoading = ref(false)
const itemForm = ref({ id: null, satellite: 'FY-2G', category: '', name: '', inputType: 'select' })

const categoryDialogVisible = ref(false)
const saveCategoryLoading = ref(false)
const categoryForm = ref({ satellite: 'FY-2G', category: '', name: '', inputType: 'select' })

const editingCategory = ref(null)
const newCategoryName = ref('')

const filteredItemList = computed(() =>
  itemList.value.filter((item) => item.satellite === activeItemSatellite.value)
)

const availableCategories = computed(() => {
  const sat = itemForm.value.satellite
  if (!sat) return []
  const categories = new Set(
    itemList.value.filter((item) => item.satellite === sat).map((item) => item.category).filter(Boolean)
  )
  return Array.from(categories)
})

const itemSpanArr = computed(() => {
  const spans = []
  let groupStart = 0
  const data = filteredItemList.value
  for (let i = 0; i < data.length; i++) {
    if (i === 0 || data[i].category !== data[i - 1].category) {
      spans.push(1)
      groupStart = i
    } else {
      spans[groupStart] += 1
      spans.push(0)
    }
  }
  return spans
})

const itemSpanMethod = ({ rowIndex, columnIndex }) => {
  if (columnIndex !== 1) return undefined
  if (typeof window !== 'undefined' && window.innerWidth <= 768) {
    return { rowspan: 1, colspan: 1 }
  }
  const rowspan = itemSpanArr.value[rowIndex]
  return { rowspan, colspan: rowspan > 0 ? 1 : 0 }
}

const isFirstInCategory = (index) => {
  if (index === 0) return true
  return filteredItemList.value[index].category !== filteredItemList.value[index - 1].category
}

const isLastInCategory = (index) => {
  if (index === filteredItemList.value.length - 1) return true
  return filteredItemList.value[index].category !== filteredItemList.value[index + 1].category
}

const fetchItems = async () => {
  itemTableLoading.value = true
  try {
    const res = await apiFetch('/api/inspection-items')
    if (!res.ok) throw new Error('请求失败')
    itemList.value = await res.json()
  } catch {
    ElMessage.error('获取巡检项列表失败')
  } finally {
    itemTableLoading.value = false
  }
}

const openItemDialog = (row = null) => {
  if (row && row.id) {
    itemForm.value = {
      ...row,
      inputType: row.inputType || row.input_type || 'select'
    }
  } else {
    itemForm.value = { id: null, satellite: activeItemSatellite.value, category: '', name: '', inputType: 'select' }
  }
  itemDialogVisible.value = true
}

const handleSaveItem = async () => {
  if (!itemForm.value.name) {
    ElMessage.warning('请输入巡检项名称')
    return
  }
  if (!itemForm.value.satellite) {
    ElMessage.warning('请选择所属卫星')
    return
  }

  saveItemLoading.value = true
  try {
    const payload = {
      satellite: itemForm.value.satellite,
      category: itemForm.value.category,
      name: itemForm.value.name,
      inputType: itemForm.value.inputType || 'select',
      sortOrder: itemForm.value.sortOrder ?? 0,
      categorySortOrder: itemForm.value.categorySortOrder ?? 0
    }
    const url = itemForm.value.id
      ? `/api/inspection-items/${itemForm.value.id}`
      : '/api/inspection-items'
    const method = itemForm.value.id ? 'PUT' : 'POST'

    const res = await apiFetch(url, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success(itemForm.value.id ? '更新成功' : '添加成功')
      itemDialogVisible.value = false
      await fetchItems()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch {
    ElMessage.error('保存失败')
  } finally {
    saveItemLoading.value = false
  }
}

const openCategoryDialog = () => {
  categoryForm.value = { satellite: activeItemSatellite.value, category: '', name: '', inputType: 'select' }
  categoryDialogVisible.value = true
}

const handleSaveCategory = async () => {
  if (!categoryForm.value.category) {
    ElMessage.warning('请输入新分类名称')
    return
  }
  if (!categoryForm.value.name) {
    ElMessage.warning('请输入初始巡检项名称')
    return
  }
  if (!categoryForm.value.satellite) {
    ElMessage.warning('请选择所属卫星')
    return
  }

  saveCategoryLoading.value = true
  try {
    const res = await apiFetch('/api/inspection-items', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(categoryForm.value)
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success('分类及初始巡检项添加成功')
      categoryDialogVisible.value = false
      await fetchItems()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch {
    ElMessage.error('网络错误')
  } finally {
    saveCategoryLoading.value = false
  }
}

const handleDeleteItem = (row) => {
  ElMessageBox.confirm(`确定要删除巡检项"${row.name}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      try {
        const res = await apiFetch(`/api/inspection-items/${row.id}`, { method: 'DELETE' })
        const data = await res.json()
        if (data.success) {
          ElMessage.success('已删除')
          await fetchItems()
        } else {
          ElMessage.error(data.message || '删除失败')
        }
      } catch {
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

const startEditCategory = (category) => {
  editingCategory.value = category
  newCategoryName.value = category
}

const saveCategoryName = async (oldCategory) => {
  if (!newCategoryName.value) {
    ElMessage.warning('分类名称不能为空')
    return
  }
  if (newCategoryName.value === oldCategory) {
    editingCategory.value = null
    return
  }

  try {
    const res = await apiFetch('/api/inspection-items/category', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        satellite: activeItemSatellite.value,
        oldCategory,
        newCategory: newCategoryName.value
      })
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success('分类名称已修改')
      editingCategory.value = null
      await fetchItems()
    } else {
      ElMessage.error(data.message || '修改失败')
    }
  } catch {
    ElMessage.error('修改失败')
  }
}

const saveOrder = async () => {
  const sat = activeItemSatellite.value
  const itemIds = itemList.value.filter((i) => i.satellite === sat).map((i) => i.id)

  try {
    const res = await apiFetch('/api/inspection-items/reorder', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ satellite: sat, itemIds })
    })
    const data = await res.json()
    if (data.success) {
      await fetchItems()
      ElMessage.success('列表已更新')
    } else {
      ElMessage.error(data.message || '保存失败')
      await fetchItems()
    }
  } catch {
    ElMessage.error('保存失败')
    await fetchItems()
  }
}

const moveItem = (row, delta) => {
  const sat = activeItemSatellite.value
  const satItems = itemList.value.filter((i) => i.satellite === sat)
  const index = satItems.findIndex((i) => i.id === row.id)
  const targetIndex = index + delta
  if (index < 0 || targetIndex < 0 || targetIndex >= satItems.length) return

  if (satItems[index].category !== satItems[targetIndex].category) {
    ElMessage.warning('不能跨分类移动')
    return
  }

  ;[satItems[index], satItems[targetIndex]] = [satItems[targetIndex], satItems[index]]
  itemList.value = [...itemList.value.filter((i) => i.satellite !== sat), ...satItems]
  saveOrder()
}

const moveItemUp = (row) => moveItem(row, -1)
const moveItemDown = (row) => moveItem(row, 1)

const moveCategory = (categoryName, delta) => {
  const sat = activeItemSatellite.value
  const satItems = itemList.value.filter((i) => i.satellite === sat)
  const categories = []
  const seen = new Set()
  satItems.forEach((item) => {
    if (!seen.has(item.category)) {
      seen.add(item.category)
      categories.push(item.category)
    }
  })

  const currentIdx = categories.indexOf(categoryName)
  const targetIdx = currentIdx + delta
  if (currentIdx < 0 || targetIdx < 0 || targetIdx >= categories.length) {
    ElMessage.warning(delta < 0 ? '已经是第一个分类' : '已经是最后一个分类')
    return
  }

  ;[categories[currentIdx], categories[targetIdx]] = [categories[targetIdx], categories[currentIdx]]
  const newSatItems = categories.flatMap((cat) => satItems.filter((i) => i.category === cat))
  itemList.value = [...itemList.value.filter((i) => i.satellite !== sat), ...newSatItems]
  saveOrder()
}

const moveCategoryUp = (categoryName) => moveCategory(categoryName, -1)
const moveCategoryDown = (categoryName) => moveCategory(categoryName, 1)

onMounted(fetchItems)
</script>
