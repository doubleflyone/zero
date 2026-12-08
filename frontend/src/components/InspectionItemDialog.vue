<template>
  <el-dialog :title="form.id ? '编辑巡检项' : '添加巡检项'" :model-value="visible" width="min(500px, 92vw)" @update:model-value="emit('update:visible', $event)">
    <el-form :model="form" label-width="100px">
      <el-form-item label="所属卫星">
        <el-select v-model="form.satellite" style="width: 100%;">
          <el-option v-for="satellite in satellites" :key="satellite" :label="satellite" :value="satellite" />
        </el-select>
      </el-form-item>
      <el-form-item label="分类">
        <el-select v-model="form.category" filterable allow-create default-first-option placeholder="请选择或输入新分类" style="width: 100%;">
          <el-option v-for="category in categories" :key="category" :label="category" :value="category" />
        </el-select>
      </el-form-item>
      <el-form-item label="巡检项名称"><el-input v-model="form.name" placeholder="请输入巡检项名称" /></el-form-item>
      <el-form-item label="输入类型">
        <el-radio-group v-model="form.inputType">
          <el-radio value="select">选择（正常/异常）</el-radio>
          <el-radio value="text">文本输入</el-radio>
          <el-radio value="ab">A/B 切换</el-radio>
        </el-radio-group>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:visible', false)">取消</el-button>
      <el-button type="primary" :loading="loading" @click="emit('save')">确定</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
defineProps({
  visible: Boolean,
  form: { type: Object, required: true },
  categories: { type: Array, default: () => [] },
  loading: Boolean
})
const emit = defineEmits(['update:visible', 'save'])
const satellites = ['FY-2G', 'FY-2H', 'FY-4A', 'FY-4B']
</script>
