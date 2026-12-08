<template>
  <div v-if="isMobile" v-loading="loading" class="item-card-list">
    <article v-for="(item, index) in items" :key="item.id" class="item-card">
      <div class="item-card__field"><span>序号</span><strong>{{ index + 1 }}</strong></div>
      <div class="item-card__field"><span>分类</span><strong>{{ item.category }}</strong></div>
      <div class="item-card__field"><span>巡检项名称</span><strong>{{ item.name }}</strong></div>
      <div class="item-card__field">
        <span>输入类型</span>
        <el-tag :type="inputTypeTag(item.inputType)" size="small">{{ inputTypeLabel(item.inputType) }}</el-tag>
      </div>
      <div class="item-card__field item-card__actions">
        <span>操作</span>
        <div>
          <el-button size="small" type="primary" @click="emit('edit-item', item)">编辑</el-button>
          <el-button size="small" type="danger" @click="emit('delete-item', item)">删除</el-button>
          <el-button size="small" :disabled="isFirst(index)" @click="emit('move-up', item, index)">上移</el-button>
          <el-button size="small" :disabled="isLast(index)" @click="emit('move-down', item, index)">下移</el-button>
        </div>
      </div>
    </article>
  </div>

  <el-table v-else :data="items" :span-method="spanMethod" v-loading="loading" border style="width: 100%; margin-top: 10px;">
    <el-table-column type="index" label="序号" width="80" align="center" />
    <el-table-column prop="category" label="分类" width="200" align="center">
      <template #default="{ row, $index }">
        <div v-if="spanArray[$index] > 0" class="category-cell">
          <div v-if="editingCategory !== row.category" class="category-view">
            <span class="category-name">{{ row.category }}</span>
            <div class="category-actions">
              <el-button link type="primary" size="small" @click="emit('edit-category', row.category)">修改</el-button>
              <el-button link type="info" size="small" :disabled="$index === 0" @click="emit('category-up', row.category)">上移</el-button>
              <el-button link type="info" size="small" :disabled="$index + spanArray[$index] === items.length" @click="emit('category-down', row.category)">下移</el-button>
            </div>
          </div>
          <div v-else class="category-edit">
            <el-input :model-value="categoryName" size="small" @update:model-value="emit('update:category-name', $event)" />
            <div class="category-actions">
              <el-button type="primary" size="small" @click="emit('save-category', row.category)">保存</el-button>
              <el-button size="small" @click="emit('cancel-category')">取消</el-button>
            </div>
          </div>
        </div>
      </template>
    </el-table-column>
    <el-table-column prop="name" label="巡检项名称" />
    <el-table-column label="输入类型" width="120" align="center">
      <template #default="{ row }">
        <el-tag :type="inputTypeTag(row.inputType)" size="small">{{ inputTypeLabel(row.inputType) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="操作" width="260" align="center">
      <template #default="{ row, $index }">
        <el-button size="small" type="primary" @click="emit('edit-item', row)">编辑</el-button>
        <el-button size="small" type="danger" @click="emit('delete-item', row)">删除</el-button>
        <el-button size="small" :disabled="isFirst($index)" @click="emit('move-up', row, $index)">上移</el-button>
        <el-button size="small" :disabled="isLast($index)" @click="emit('move-down', row, $index)">下移</el-button>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

defineProps({
  items: { type: Array, default: () => [] }, loading: Boolean, spanMethod: Function,
  spanArray: { type: Array, default: () => [] }, editingCategory: String, categoryName: String,
  isFirst: { type: Function, required: true }, isLast: { type: Function, required: true }
})
const emit = defineEmits(['edit-item', 'delete-item', 'move-up', 'move-down', 'edit-category', 'category-up', 'category-down', 'save-category', 'cancel-category', 'update:category-name'])
const isMobile = ref(false)
const updateViewport = () => { isMobile.value = window.innerWidth <= 768 }
const inputTypeLabel = (type) => ({ text: '文本', ab: 'A/B' }[type] || '选择')
const inputTypeTag = (type) => ({ text: 'info', ab: 'warning' }[type] || 'primary')
onMounted(() => { updateViewport(); window.addEventListener('resize', updateViewport) })
onBeforeUnmount(() => window.removeEventListener('resize', updateViewport))
</script>

<style scoped>
.category-cell {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 8px 0;
}
.category-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 4px;
}
.category-actions :deep(.el-button) {
  margin-left: 0;
}
.category-name { font-size: 16px; font-weight: 700; }
@media (max-width: 768px) {
  .item-card-list { display: grid; gap: 14px; margin-top: 18px; }
  .item-card { overflow: hidden; border: 1px solid #e4ebf5; border-radius: 14px; background: #fff; box-shadow: 0 8px 20px rgba(15, 23, 42, .06); }
  .item-card__field { display: grid; grid-template-columns: 96px minmax(0, 1fr); align-items: center; min-height: 50px; padding: 12px 16px; border-bottom: 1px solid #edf1f6; }
  .item-card__field:last-child { border-bottom: 0; }
  .item-card__field > span { color: #64748b; font-size: 12px; font-weight: 700; }
  .item-card__field > strong { color: #334155; font-size: 14px; font-weight: 500; text-align: right; overflow-wrap: anywhere; }
  .item-card__field :deep(.el-tag) { justify-self: end; }
  .item-card__actions > div { display: flex; justify-content: flex-end; flex-wrap: wrap; gap: 8px; }
  .item-card__actions :deep(.el-button) { min-width: 48px; margin: 0; }
}
</style>
