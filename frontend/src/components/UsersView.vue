<template>
  <div class="content-wrapper">
    <div class="toolbar">
      <h3>用户管理</h3>
      <el-button type="primary" @click="openUserDialog()">添加用户</el-button>
    </div>

    <UserManagementTable
      :users="userList"
      :loading="userTableLoading"
      :current-user-id="currentUserId"
      @approve="handleApproveUser"
      @delete="handleDeleteUser"
      @edit="openUserDialog"
    />

    <el-dialog :title="userForm.id ? '编辑用户' : '添加用户'" v-model="userDialogVisible" width="400px">
      <el-form :model="userForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="userForm.name" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input
            v-if="userForm.id"
            v-model="userForm.password"
            type="password"
            show-password
            placeholder="不修改请留空（仅编辑时）"
          />
          <el-input v-else v-model="userForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="userForm.role" style="width: 100%;">
            <el-option label="操作员" value="user" />
            <el-option label="管理员" value="admin" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="userForm.status" style="width: 100%;">
            <el-option label="正常" value="active" />
            <el-option label="待审批" value="pending" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="userDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="saveUserLoading" @click="handleSaveUser">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import UserManagementTable from './UserManagementTable.vue'
import { apiFetch } from '../utils/api'

defineProps({
  currentUserId: { type: [Number, String], required: true }
})

const userList = ref([])
const userTableLoading = ref(false)
const userDialogVisible = ref(false)
const saveUserLoading = ref(false)
const userForm = ref({ id: null, username: '', name: '', password: '', role: 'user', status: 'active' })

const fetchUsers = async () => {
  userTableLoading.value = true
  try {
    const res = await apiFetch('/api/users')
    if (!res.ok) throw new Error('请求失败')
    userList.value = await res.json()
  } catch {
    ElMessage.error('获取用户列表失败')
  } finally {
    userTableLoading.value = false
  }
}

const openUserDialog = (row = null) => {
  if (row) {
    userForm.value = { ...row, password: '' }
  } else {
    userForm.value = { id: null, username: '', name: '', password: '', role: 'user', status: 'active' }
  }
  userDialogVisible.value = true
}

const handleSaveUser = async () => {
  if (!userForm.value.username) {
    ElMessage.warning('请输入用户名')
    return
  }
  if (!userForm.value.id && !userForm.value.password) {
    ElMessage.warning('请输入密码')
    return
  }

  saveUserLoading.value = true
  try {
    const url = userForm.value.id ? `/api/users/${userForm.value.id}` : '/api/users'
    const method = userForm.value.id ? 'PUT' : 'POST'
    const payload = { ...userForm.value }
    if (userForm.value.id && !payload.password) {
      delete payload.password
    }

    const res = await apiFetch(url, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success(userForm.value.id ? '更新成功' : '添加成功')
      userDialogVisible.value = false
      await fetchUsers()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch {
    ElMessage.error('网络错误')
  } finally {
    saveUserLoading.value = false
  }
}

const handleDeleteUser = (row) => {
  const isPending = row.status === 'pending'
  const actionText = isPending ? '拒绝并删除该注册申请' : '删除该用户'

  ElMessageBox.confirm(`确定要${actionText}吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
    .then(async () => {
      try {
        const res = await apiFetch(`/api/users/${row.id}`, { method: 'DELETE' })
        const data = await res.json()
        if (data.success) {
          ElMessage.success('已删除')
          await fetchUsers()
        } else {
          ElMessage.error(data.message || '删除失败')
        }
      } catch {
        ElMessage.error('删除失败')
      }
    })
    .catch(() => {})
}

const handleApproveUser = async (row) => {
  try {
    const res = await apiFetch(`/api/users/${row.id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: 'active' })
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success('已通过审批')
      await fetchUsers()
    } else {
      ElMessage.error(data.message || '审批失败')
    }
  } catch {
    ElMessage.error('审批失败')
  }
}

onMounted(fetchUsers)
</script>
