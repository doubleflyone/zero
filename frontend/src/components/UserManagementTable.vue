<template>
  <div v-if="isMobile" v-loading="loading" class="user-card-list">
    <article v-for="(user, index) in users" :key="user.id" class="user-card">
      <div class="user-card__field"><span>序号</span><strong>{{ index + 1 }}</strong></div>
     <div class="user-card__field"><span>用户名</span><strong>{{ user.username }}</strong></div>
     <div class="user-card__field"><span>姓名</span><strong>{{ user.name || '-' }}</strong></div>
     <div class="user-card__field"><span>角色</span><el-tag :type="user.role === 'admin' ? 'danger' : 'primary'">{{ user.role === 'admin' ? '管理员' : '操作员' }}</el-tag></div>
      <div class="user-card__field"><span>状态</span><el-tag :type="user.status === 'active' ? 'success' : 'warning'">{{ user.status === 'active' ? '正常' : '待审批' }}</el-tag></div>
      <div class="user-card__field user-card__actions">
        <span>操作</span>
        <div>
          <template v-if="user.status === 'pending'">
            <el-button size="small" type="success" @click="emit('approve', user)">通过</el-button>
            <el-button size="small" type="danger" @click="emit('delete', user)">拒绝</el-button>
          </template>
          <template v-else>
            <el-button size="small" type="primary" @click="emit('edit', user)">编辑</el-button>
            <el-button size="small" type="danger" :disabled="user.id === currentUserId" @click="emit('delete', user)">删除</el-button>
          </template>
        </div>
      </div>
    </article>
  </div>

  <el-table v-else :data="users" v-loading="loading" border style="width: 100%; margin-top: 20px;">
    <el-table-column type="index" label="序号" width="80" align="center" />
   <el-table-column prop="username" label="用户名" />
   <el-table-column prop="name" label="姓名" />
   <el-table-column prop="role" label="角色" width="120" align="center">
      <template #default="{ row }"><el-tag :type="row.role === 'admin' ? 'danger' : 'primary'">{{ row.role === 'admin' ? '管理员' : '操作员' }}</el-tag></template>
    </el-table-column>
    <el-table-column prop="status" label="状态" width="120" align="center">
      <template #default="{ row }"><el-tag :type="row.status === 'active' ? 'success' : 'warning'">{{ row.status === 'active' ? '正常' : '待审批' }}</el-tag></template>
    </el-table-column>
    <el-table-column label="操作" width="280" align="center">
      <template #default="{ row }">
        <template v-if="row.status === 'pending'">
          <el-button size="small" type="success" @click="emit('approve', row)">通过</el-button>
          <el-button size="small" type="danger" @click="emit('delete', row)">拒绝</el-button>
        </template>
        <template v-else>
          <el-button size="small" type="primary" @click="emit('edit', row)">编辑</el-button>
          <el-button size="small" type="danger" :disabled="row.id === currentUserId" @click="emit('delete', row)">删除</el-button>
        </template>
      </template>
    </el-table-column>
  </el-table>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

defineProps({ users: Array, loading: Boolean, currentUserId: [Number, String] })
const emit = defineEmits(['approve', 'delete', 'edit'])
const isMobile = ref(false)
const updateViewport = () => { isMobile.value = window.innerWidth <= 768 }
onMounted(() => { updateViewport(); window.addEventListener('resize', updateViewport) })
onBeforeUnmount(() => window.removeEventListener('resize', updateViewport))
</script>

<style scoped>
@media (max-width: 768px) {
  .user-card-list { display: grid; gap: 14px; margin-top: 18px; }
  .user-card { overflow: hidden; border: 1px solid #e4ebf5; border-radius: 14px; background: #fff; box-shadow: 0 8px 20px rgba(15, 23, 42, .06); }
  .user-card__field { display: grid; grid-template-columns: 86px minmax(0, 1fr); align-items: center; min-height: 50px; padding: 12px 16px; border-bottom: 1px solid #edf1f6; }
  .user-card__field:last-child { border-bottom: 0; }
  .user-card__field > span { color: #64748b; font-size: 12px; font-weight: 700; }
  .user-card__field > strong { color: #334155; font-size: 14px; font-weight: 500; text-align: right; overflow-wrap: anywhere; }
  .user-card__field :deep(.el-tag) { justify-self: end; }
  .user-card__actions > div { display: flex; justify-content: flex-end; gap: 8px; }
  .user-card__actions :deep(.el-button) { margin: 0; }
}
</style>
