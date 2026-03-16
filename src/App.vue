<template>
  <div class="app-container">
    <!-- 登录/注册页面 -->
    <template v-if="!user">
      <div class="login-wrapper">
        <el-card class="login-card">
          <template #header>
            <h2 class="login-title">每日设备巡检系统</h2>
            <p class="login-subtitle" v-if="isLoginMode">测试账号: admin/123 或 user/123</p>
            <p class="login-subtitle" v-else>注册新账号，需管理员审批</p>
          </template>
          
          <el-form :model="authForm" @keyup.enter="isLoginMode ? handleLogin() : handleRegister()">
            <el-form-item>
              <el-input v-model="authForm.username" placeholder="请输入用户名" />
            </el-form-item>
            <el-form-item>
              <el-input v-model="authForm.password" type="password" placeholder="请输入密码" show-password />
            </el-form-item>
            <el-form-item v-if="!isLoginMode">
              <el-input v-model="authForm.confirmPassword" type="password" placeholder="请确认密码" show-password />
            </el-form-item>
            
            <el-button v-if="isLoginMode" type="primary" class="full-btn" :loading="loading" @click="handleLogin">登录</el-button>
            <el-button v-else type="success" class="full-btn" :loading="loading" @click="handleRegister">注册</el-button>
            
            <div class="auth-switch">
              <el-link type="primary" @click="toggleAuthMode">
                {{ isLoginMode ? '没有账号？去注册' : '已有账号？去登录' }}
              </el-link>
            </div>
          </el-form>
        </el-card>
      </div>
    </template>

    <!-- 主页 -->
    <template v-else>
      <el-container class="main-container">
        <!-- 顶部导航栏 -->
        <el-header class="header">
          <div class="header-left">
            <h2>设备巡检管理系统</h2>
            <el-menu 
              v-if="user.role === 'admin'"
              :default-active="activeMenu" 
              mode="horizontal" 
              @select="handleMenuSelect"
              class="top-menu"
            >
              <el-menu-item index="inspection">巡检管理</el-menu-item>
              <el-menu-item index="items">巡检项管理</el-menu-item>
              <el-menu-item index="users">用户管理</el-menu-item>
            </el-menu>
          </div>
          <div class="user-info">
            <span>欢迎, <span class="username">{{ user.username }}</span> ({{ user.role === 'admin' ? '管理员' : '操作员' }})</span>
            <el-button type="danger" link :icon="SwitchButton" @click="handleLogout">退出</el-button>
          </div>
        </el-header>

        <!-- 主体内容 -->
        <el-main>
          <!-- 巡检管理视图 -->
          <div v-if="activeMenu === 'inspection'" class="content-wrapper">
            <!-- 工具栏 -->
            <div class="toolbar">
              <h3>每日巡检表</h3>
              <div class="date-controls">
                <el-button :icon="ArrowLeft" circle @click="prevDay" />
                <el-date-picker
                  v-model="currentDate"
                  type="date"
                  placeholder="选择日期"
                  :clearable="false"
                  style="width: 150px; margin: 0 10px;"
                />
                <el-button :icon="ArrowRight" circle @click="nextDay" />
                <el-button @click="today" style="margin-left: 10px;">回到今天</el-button>
              </div>
            </div>

            <!-- 卫星选择 -->
            <el-tabs v-model="activeSatellite" style="margin-top: 20px;">
              <el-tab-pane label="FY-2G" name="FY-2G"></el-tab-pane>
              <el-tab-pane label="FY-2H" name="FY-2H"></el-tab-pane>
              <el-tab-pane label="FY-4A" name="FY-4A"></el-tab-pane>
              <el-tab-pane label="FY-4B" name="FY-4B"></el-tab-pane>
            </el-tabs>

            <!-- 巡检表格 -->
            <el-table :data="filteredRecords" :span-method="objectSpanMethod" v-loading="tableLoading" border style="width: 100%; margin-top: 10px;">
              <el-table-column type="index" label="序号" width="60" align="center" />
              <el-table-column prop="category" label="分类" width="120" align="center" />
              <el-table-column prop="itemName" label="巡检项" min-width="200" />
              
              <el-table-column label="UTC 00:00" width="150" align="center">
                <template #default="{ row }">
                  <el-select v-model="row.status_00" size="small" @change="updateStatus(row, '00', $event)" :class="`status-${row.status_00}`">
                    <el-option label="待检" value="pending"><span style="color: #909399; font-weight: bold;">待检</span></el-option>
                    <el-option label="正常" value="normal"><span style="color: #67c23a; font-weight: bold;">正常</span></el-option>
                    <el-option label="异常" value="abnormal"><span style="color: #f56c6c; font-weight: bold;">异常</span></el-option>
                  </el-select>
                  <div v-if="row.inspector_00" class="inspector-text">巡检人: {{ row.inspector_00 }}</div>
                </template>
              </el-table-column>
              
              <el-table-column label="UTC 08:00" width="150" align="center">
                <template #default="{ row }">
                  <el-select v-model="row.status_08" size="small" @change="updateStatus(row, '08', $event)" :class="`status-${row.status_08}`">
                    <el-option label="待检" value="pending"><span style="color: #909399; font-weight: bold;">待检</span></el-option>
                    <el-option label="正常" value="normal"><span style="color: #67c23a; font-weight: bold;">正常</span></el-option>
                    <el-option label="异常" value="abnormal"><span style="color: #f56c6c; font-weight: bold;">异常</span></el-option>
                  </el-select>
                  <div v-if="row.inspector_08" class="inspector-text">巡检人: {{ row.inspector_08 }}</div>
                </template>
              </el-table-column>
              
              <el-table-column label="UTC 16:00" width="150" align="center">
                <template #default="{ row }">
                  <el-select v-model="row.status_16" size="small" @change="updateStatus(row, '16', $event)" :class="`status-${row.status_16}`">
                    <el-option label="待检" value="pending"><span style="color: #909399; font-weight: bold;">待检</span></el-option>
                    <el-option label="正常" value="normal"><span style="color: #67c23a; font-weight: bold;">正常</span></el-option>
                    <el-option label="异常" value="abnormal"><span style="color: #f56c6c; font-weight: bold;">异常</span></el-option>
                  </el-select>
                  <div v-if="row.inspector_16" class="inspector-text">巡检人: {{ row.inspector_16 }}</div>
                </template>
              </el-table-column>
              
              <el-table-column label="备注" min-width="150">
                <template #default="{ row }">
                  <el-input
                    v-model="row.remarks"
                    placeholder="点击输入备注..."
                    @blur="updateRemarks(row)"
                  />
                </template>
              </el-table-column>
            </el-table>
          </div>

          <!-- 巡检项管理视图 -->
          <div v-else-if="activeMenu === 'items' && user.role === 'admin'" class="content-wrapper">
            <div class="toolbar">
              <h3>巡检项管理</h3>
              <div>
                <el-button type="success" @click="openCategoryDialog()">添加分类</el-button>
                <el-button type="primary" @click="openItemDialog()">添加巡检项</el-button>
              </div>
            </div>

            <!-- 卫星选择 -->
            <el-tabs v-model="activeItemSatellite" style="margin-top: 20px;">
              <el-tab-pane label="FY-2G" name="FY-2G"></el-tab-pane>
              <el-tab-pane label="FY-2H" name="FY-2H"></el-tab-pane>
              <el-tab-pane label="FY-4A" name="FY-4A"></el-tab-pane>
              <el-tab-pane label="FY-4B" name="FY-4B"></el-tab-pane>
            </el-tabs>

            <el-table :data="filteredItemList" :span-method="itemSpanMethod" v-loading="itemTableLoading" border style="width: 100%; margin-top: 10px;">
              <el-table-column type="index" label="序号" width="80" align="center" />
              <el-table-column prop="category" label="分类" width="200" align="center">
                <template #default="{ row, $index }">
                  <div v-if="itemSpanArr[$index] > 0" class="category-cell">
                    <div v-if="editingCategory !== row.category" class="category-view">
                      <span style="font-weight: bold; font-size: 16px;">{{ row.category }}</span>
                      <div class="category-actions">
                        <el-button link type="primary" size="small" @click="startEditCategory(row.category)">修改</el-button>
                        <el-button link type="info" size="small" @click="moveCategoryUp(row.category)" :disabled="$index === 0">上移</el-button>
                        <el-button link type="info" size="small" @click="moveCategoryDown(row.category)" :disabled="$index + itemSpanArr[$index] === filteredItemList.length">下移</el-button>
                      </div>
                    </div>
                    <div v-else class="category-edit">
                      <el-input v-model="newCategoryName" size="small" style="margin-bottom: 4px;" />
                      <div class="category-actions">
                        <el-button type="primary" size="small" @click="saveCategoryName(row.category)">保存</el-button>
                        <el-button size="small" @click="editingCategory = null">取消</el-button>
                      </div>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column prop="name" label="巡检项名称" />
              <el-table-column label="操作" width="260" align="center">
                <template #default="{ row, $index }">
                  <el-button size="small" type="primary" @click="openItemDialog(row)">编辑</el-button>
                  <el-button size="small" type="danger" @click="handleDeleteItem(row)">删除</el-button>
                  <el-button size="small" @click="moveItemUp(row, $index)" :disabled="isFirstInCategory($index)">上移</el-button>
                  <el-button size="small" @click="moveItemDown(row, $index)" :disabled="isLastInCategory($index)">下移</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>

          <!-- 用户管理视图 -->
          <div v-else-if="activeMenu === 'users' && user.role === 'admin'" class="content-wrapper">
            <div class="toolbar">
              <h3>用户管理</h3>
              <el-button type="primary" @click="openUserDialog()">添加用户</el-button>
            </div>

            <el-table :data="userList" v-loading="userTableLoading" border style="width: 100%; margin-top: 20px;">
              <el-table-column type="index" label="序号" width="80" align="center" />
              <el-table-column prop="username" label="用户名" />
              <el-table-column prop="role" label="角色" width="120" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.role === 'admin' ? 'danger' : 'primary'">
                    {{ row.role === 'admin' ? '管理员' : '操作员' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="120" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.status === 'active'" type="success">正常</el-tag>
                  <el-tag v-else-if="row.status === 'pending'" type="warning">待审批</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="280" align="center">
                <template #default="{ row }">
                  <template v-if="row.status === 'pending'">
                    <el-button size="small" type="success" @click="handleApproveUser(row)">通过</el-button>
                    <el-button size="small" type="danger" @click="handleDeleteUser(row)">拒绝</el-button>
                  </template>
                  <template v-else>
                    <el-button size="small" type="primary" @click="openUserDialog(row)">编辑</el-button>
                    <el-button size="small" type="danger" @click="handleDeleteUser(row)" :disabled="row.id === user.id">删除</el-button>
                  </template>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-main>
      </el-container>
    </template>

    <!-- 巡检项表单弹窗 -->
    <el-dialog :title="itemForm.id ? '编辑巡检项' : '添加巡检项'" v-model="itemDialogVisible" width="400px">
      <el-form :model="itemForm" label-width="100px">
        <el-form-item label="所属卫星">
          <el-select v-model="itemForm.satellite" style="width: 100%;">
            <el-option label="FY-2G" value="FY-2G" />
            <el-option label="FY-2H" value="FY-2H" />
            <el-option label="FY-4A" value="FY-4A" />
            <el-option label="FY-4B" value="FY-4B" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select
            v-model="itemForm.category"
            filterable
            allow-create
            default-first-option
            placeholder="请选择已有分类或输入新分类"
            style="width: 100%;"
          >
            <el-option
              v-for="cat in availableCategories"
              :key="cat"
              :label="cat"
              :value="cat"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="巡检项名称">
          <el-input v-model="itemForm.name" placeholder="请输入巡检项名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="itemDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSaveItem" :loading="saveItemLoading">确定</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 添加分类弹窗 -->
    <el-dialog title="添加新分类" v-model="categoryDialogVisible" width="400px">
      <el-form :model="categoryForm" label-width="100px">
        <el-form-item label="所属卫星">
          <el-select v-model="categoryForm.satellite" style="width: 100%;">
            <el-option label="FY-2G" value="FY-2G" />
            <el-option label="FY-2H" value="FY-2H" />
            <el-option label="FY-4A" value="FY-4A" />
            <el-option label="FY-4B" value="FY-4B" />
          </el-select>
        </el-form-item>
        <el-form-item label="新分类名称">
          <el-input v-model="categoryForm.category" placeholder="请输入新分类名称" />
        </el-form-item>
        <el-form-item label="初始巡检项">
          <el-input v-model="categoryForm.name" placeholder="请输入该分类下的第一个巡检项名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="categoryDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSaveCategory" :loading="saveCategoryLoading">确定</el-button>
        </span>
      </template>
    </el-dialog>

    <!-- 用户表单弹窗 -->
    <el-dialog :title="userForm.id ? '编辑用户' : '添加用户'" v-model="userDialogVisible" width="400px">
      <el-form :model="userForm" label-width="80px">
        <el-form-item label="用户名">
          <el-input v-model="userForm.username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="userForm.password" type="password" show-password placeholder="不修改请留空（仅编辑时）" v-if="userForm.id" />
          <el-input v-model="userForm.password" type="password" show-password v-else />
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
          <el-button type="primary" @click="handleSaveUser" :loading="saveUserLoading">确定</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ArrowRight, SwitchButton, Check, Close, Clock } from '@element-plus/icons-vue'

// --- 认证状态 ---
const user = ref(null)
const isLoginMode = ref(true)
const authForm = ref({ username: '', password: '', confirmPassword: '' })
const loading = ref(false)

// --- 导航状态 ---
const activeMenu = ref('inspection')
const activeSatellite = ref('FY-2G')

// --- 巡检状态 ---
const currentDate = ref(new Date())
const records = ref([])
const tableLoading = ref(false)

import { computed } from 'vue'
const filteredRecords = computed(() => {
  return records.value.filter(r => r.satellite === activeSatellite.value)
})

const spanArr = computed(() => {
  let arr = []
  let pos = 0
  const data = filteredRecords.value
  for (let i = 0; i < data.length; i++) {
    if (i === 0) {
      arr.push(1)
      pos = 0
    } else {
      if (data[i].category === data[i - 1].category) {
        arr[pos] += 1
        arr.push(0)
      } else {
        arr.push(1)
        pos = i
      }
    }
  }
  return arr
})

const objectSpanMethod = ({ row, column, rowIndex, columnIndex }) => {
  if (columnIndex === 1) { // 1 is '分类' column
    const _row = spanArr.value[rowIndex]
    const _col = _row > 0 ? 1 : 0
    return {
      rowspan: _row,
      colspan: _col
    }
  }
}

// --- 巡检项管理状态 ---
const activeItemSatellite = ref('FY-2G')
const itemList = ref([])
const itemTableLoading = ref(false)
const itemDialogVisible = ref(false)
const saveItemLoading = ref(false)
const itemForm = ref({ id: null, satellite: 'FY-2G', category: '', name: '' })

const filteredItemList = computed(() => {
  return itemList.value.filter(item => item.satellite === activeItemSatellite.value)
})

const availableCategories = computed(() => {
  const sat = itemForm.value.satellite;
  if (!sat) return [];
  const items = itemList.value.filter(i => i.satellite === sat);
  const categories = new Set(items.map(i => i.category).filter(Boolean));
  return Array.from(categories);
})

const itemSpanArr = computed(() => {
  let arr = []
  let pos = 0
  const data = filteredItemList.value
  for (let i = 0; i < data.length; i++) {
    if (i === 0) {
      arr.push(1)
      pos = 0
    } else {
      if (data[i].category === data[i - 1].category) {
        arr[pos] += 1
        arr.push(0)
      } else {
        arr.push(1)
        pos = i
      }
    }
  }
  return arr
})

const itemSpanMethod = ({ row, column, rowIndex, columnIndex }) => {
  if (columnIndex === 1) { // 1 is '分类' column
    const _row = itemSpanArr.value[rowIndex]
    const _col = _row > 0 ? 1 : 0
    return {
      rowspan: _row,
      colspan: _col
    }
  }
}

// --- 巡检项分类编辑与排序 ---
const editingCategory = ref(null)
const newCategoryName = ref('')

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
    const res = await fetch('/api/inspection-items/category', {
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
      fetchItems()
    }
  } catch (e) {
    ElMessage.error('修改失败')
  }
}

const saveOrder = async () => {
  const itemIds = filteredItemList.value.map(i => i.id);
  try {
    await fetch('/api/inspection-items/reorder', {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ satellite: activeItemSatellite.value, itemIds })
    });
  } catch (e) {
    ElMessage.error('保存排序失败');
  }
}

const isFirstInCategory = (index) => {
  if (index === 0) return true;
  return filteredItemList.value[index].category !== filteredItemList.value[index - 1].category;
}

const isLastInCategory = (index) => {
  if (index === filteredItemList.value.length - 1) return true;
  return filteredItemList.value[index].category !== filteredItemList.value[index + 1].category;
}

const moveItemUp = (row, index) => {
  if (isFirstInCategory(index)) return;
  const prevItem = filteredItemList.value[index - 1];
  
  const globalIndex1 = itemList.value.findIndex(i => i.id === row.id);
  const globalIndex2 = itemList.value.findIndex(i => i.id === prevItem.id);
  
  const temp = itemList.value[globalIndex1];
  itemList.value[globalIndex1] = itemList.value[globalIndex2];
  itemList.value[globalIndex2] = temp;
  
  saveOrder();
}

const moveItemDown = (row, index) => {
  if (isLastInCategory(index)) return;
  const nextItem = filteredItemList.value[index + 1];
  
  const globalIndex1 = itemList.value.findIndex(i => i.id === row.id);
  const globalIndex2 = itemList.value.findIndex(i => i.id === nextItem.id);
  
  const temp = itemList.value[globalIndex1];
  itemList.value[globalIndex1] = itemList.value[globalIndex2];
  itemList.value[globalIndex2] = temp;
  
  saveOrder();
}

const moveCategoryUp = (categoryName) => {
  const items = filteredItemList.value;
  const currentCatItems = items.filter(i => i.category === categoryName);
  const firstIndex = items.findIndex(i => i.category === categoryName);
  if (firstIndex === 0) return;
  
  const prevCategoryName = items[firstIndex - 1].category;
  
  let satItems = [...filteredItemList.value];
  satItems = satItems.filter(i => i.category !== categoryName);
  
  const insertIdx = satItems.findIndex(i => i.category === prevCategoryName);
  satItems.splice(insertIdx, 0, ...currentCatItems);
  
  const otherItems = itemList.value.filter(i => i.satellite !== activeItemSatellite.value);
  itemList.value = [...otherItems, ...satItems];
  
  saveOrder();
}

const moveCategoryDown = (categoryName) => {
  const items = filteredItemList.value;
  const currentCatItems = items.filter(i => i.category === categoryName);
  
  let lastIndex = -1;
  for (let i = items.length - 1; i >= 0; i--) {
    if (items[i].category === categoryName) {
      lastIndex = i;
      break;
    }
  }
  if (lastIndex === items.length - 1) return;
  
  const nextCategoryName = items[lastIndex + 1].category;
  
  let satItems = [...filteredItemList.value];
  satItems = satItems.filter(i => i.category !== categoryName);
  
  let insertIdx = -1;
  for (let i = satItems.length - 1; i >= 0; i--) {
    if (satItems[i].category === nextCategoryName) {
      insertIdx = i + 1;
      break;
    }
  }
  satItems.splice(insertIdx, 0, ...currentCatItems);
  
  const otherItems = itemList.value.filter(i => i.satellite !== activeItemSatellite.value);
  itemList.value = [...otherItems, ...satItems];
  
  saveOrder();
}

// --- 用户管理状态 ---
const userList = ref([])
const userTableLoading = ref(false)
const userDialogVisible = ref(false)
const saveUserLoading = ref(false)
const userForm = ref({ id: null, username: '', password: '', role: 'user', status: 'active' })

// ==========================================
// 认证逻辑
// ==========================================
const toggleAuthMode = () => {
  isLoginMode.value = !isLoginMode.value
  authForm.value = { username: '', password: '', confirmPassword: '' }
}

const handleLogin = async () => {
  if (!authForm.value.username || !authForm.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  
  loading.value = true
  try {
    const res = await fetch('/api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: authForm.value.username, password: authForm.value.password })
    })
    const data = await res.json()
    if (data.success) {
      user.value = data.user
      localStorage.setItem('inspection_user', JSON.stringify(data.user))
      ElMessage.success('登录成功')
      fetchRecords()
    } else {
      ElMessage.error(data.message || '登录失败')
    }
  } catch (e) {
    ElMessage.error('网络错误，请稍后再试')
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  if (!authForm.value.username || !authForm.value.password) {
    ElMessage.warning('请输入完整信息')
    return
  }
  if (authForm.value.password !== authForm.value.confirmPassword) {
    ElMessage.warning('两次密码输入不一致')
    return
  }

  loading.value = true
  try {
    const res = await fetch('/api/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: authForm.value.username, password: authForm.value.password })
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success(data.message)
      toggleAuthMode() // 切换回登录
    } else {
      ElMessage.error(data.message || '注册失败')
    }
  } catch (e) {
    ElMessage.error('网络错误，请稍后再试')
  } finally {
    loading.value = false
  }
}

const handleLogout = () => {
  user.value = null
  activeMenu.value = 'inspection'
  localStorage.removeItem('inspection_user')
  authForm.value.password = ''
}

// ==========================================
// 导航逻辑
// ==========================================
const handleMenuSelect = (index) => {
  activeMenu.value = index
  if (index === 'users') {
    fetchUsers()
  } else if (index === 'inspection') {
    fetchRecords()
  } else if (index === 'items') {
    fetchItems()
  }
}

// ==========================================
// 巡检逻辑
// ==========================================
const formatDate = (date) => {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

const fetchRecords = async () => {
  if (!user.value) return
  tableLoading.value = true
  try {
    const dateStr = formatDate(currentDate.value)
    const res = await fetch(`/api/inspections?date=${dateStr}`)
    records.value = await res.json()
  } catch (e) {
    ElMessage.error('获取巡检数据失败')
  } finally {
    tableLoading.value = false
  }
}

watch(currentDate, () => {
  if (activeMenu.value === 'inspection') fetchRecords()
})

const updateStatus = async (row, timeSlot, status) => {
  try {
    const dateStr = formatDate(currentDate.value)
    const payload = { date: dateStr }
    if (timeSlot === '00') { payload.status_00 = status; payload.inspector_00 = user.value.username; }
    if (timeSlot === '08') { payload.status_08 = status; payload.inspector_08 = user.value.username; }
    if (timeSlot === '16') { payload.status_16 = status; payload.inspector_16 = user.value.username; }
    
    const res = await fetch(`/api/inspections/${row.id}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    })
    const updated = await res.json()
    Object.assign(row, updated)
    ElMessage.success(`UTC ${timeSlot}:00 已标记为${status === 'normal' ? '正常' : (status === 'abnormal' ? '异常' : '待检')}`)
  } catch (e) {
    ElMessage.error('更新状态失败')
  }
}

const updateRemarks = async (row) => {
  try {
    const dateStr = formatDate(currentDate.value)
    const res = await fetch(`/api/inspections/${row.id}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ date: dateStr, remarks: row.remarks })
    })
    const updated = await res.json()
    Object.assign(row, updated)
    ElMessage.success('备注已保存')
  } catch (e) {
    ElMessage.error('保存备注失败')
  }
}

const prevDay = () => {
  const d = new Date(currentDate.value)
  d.setDate(d.getDate() - 1)
  currentDate.value = d
}

const nextDay = () => {
  const d = new Date(currentDate.value)
  d.setDate(d.getDate() + 1)
  currentDate.value = d
}

const today = () => {
  currentDate.value = new Date()
}

// ==========================================
// 巡检项管理逻辑
// ==========================================
const fetchItems = async () => {
  itemTableLoading.value = true
  try {
    const res = await fetch('/api/inspection-items')
    itemList.value = await res.json()
  } catch (e) {
    ElMessage.error('获取巡检项列表失败')
  } finally {
    itemTableLoading.value = false
  }
}

const openItemDialog = (row = null) => {
  if (row && row.id) {
    itemForm.value = { ...row }
  } else {
    itemForm.value = { id: null, satellite: activeItemSatellite.value, category: '', name: '' }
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
    const url = itemForm.value.id ? `/api/inspection-items/${itemForm.value.id}` : '/api/inspection-items'
    const method = itemForm.value.id ? 'PUT' : 'POST'
    
    const res = await fetch(url, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(itemForm.value)
    })
    const data = await res.json()
    
    if (data.success) {
      ElMessage.success(itemForm.value.id ? '更新成功' : '添加成功')
      itemDialogVisible.value = false
      fetchItems()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (e) {
    ElMessage.error('网络错误')
  } finally {
    saveItemLoading.value = false
  }
}

const categoryDialogVisible = ref(false)
const saveCategoryLoading = ref(false)
const categoryForm = ref({ satellite: 'FY-2G', category: '', name: '' })

const openCategoryDialog = () => {
  categoryForm.value = { satellite: activeItemSatellite.value, category: '', name: '' }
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
    const res = await fetch('/api/inspection-items', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(categoryForm.value)
    })
    const data = await res.json()
    
    if (data.success) {
      ElMessage.success('分类及初始巡检项添加成功')
      categoryDialogVisible.value = false
      fetchItems()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (e) {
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
  }).then(async () => {
    try {
      const res = await fetch(`/api/inspection-items/${row.id}`, { method: 'DELETE' })
      const data = await res.json()
      if (data.success) {
        ElMessage.success('已删除')
        fetchItems()
      }
    } catch (e) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

// ==========================================
// 用户管理逻辑
// ==========================================
const fetchUsers = async () => {
  userTableLoading.value = true
  try {
    const res = await fetch('/api/users')
    userList.value = await res.json()
  } catch (e) {
    ElMessage.error('获取用户列表失败')
  } finally {
    userTableLoading.value = false
  }
}

const openUserDialog = (row = null) => {
  if (row) {
    userForm.value = { ...row, password: '' } // 编辑时不显示原密码
  } else {
    userForm.value = { id: null, username: '', password: '', role: 'user', status: 'active' }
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
    
    // 如果是编辑且密码为空，则不提交密码字段
    const payload = { ...userForm.value }
    if (userForm.value.id && !payload.password) {
      delete payload.password
    }

    const res = await fetch(url, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    })
    const data = await res.json()
    
    if (data.success) {
      ElMessage.success(userForm.value.id ? '更新成功' : '添加成功')
      userDialogVisible.value = false
      fetchUsers()
    } else {
      ElMessage.error(data.message || '操作失败')
    }
  } catch (e) {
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
  }).then(async () => {
    try {
      const res = await fetch(`/api/users/${row.id}`, { method: 'DELETE' })
      const data = await res.json()
      if (data.success) {
        ElMessage.success('已删除')
        fetchUsers()
      }
    } catch (e) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

const handleApproveUser = async (row) => {
  try {
    const res = await fetch(`/api/users/${row.id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ status: 'active' })
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success('已通过审批')
      fetchUsers()
    }
  } catch (e) {
    ElMessage.error('审批失败')
  }
}

// 初始化
onMounted(() => {
  const stored = localStorage.getItem('inspection_user')
  if (stored) {
    user.value = JSON.parse(stored)
    fetchRecords()
  }
})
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
.category-actions .el-button {
  margin-left: 0;
}
.app-container {
  min-height: 100vh;
  background-color: #f0f2f5;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
}

.login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
}

.login-card {
  width: 400px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.login-title {
  text-align: center;
  margin: 0;
  color: #303133;
  font-size: 22px;
}

.login-subtitle {
  text-align: center;
  margin: 8px 0 0;
  color: #909399;
  font-size: 12px;
}

.full-btn {
  width: 100%;
  margin-top: 10px;
}

.auth-switch {
  text-align: center;
  margin-top: 15px;
  font-size: 14px;
}

.main-container {
  height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  background-color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  z-index: 10;
  padding: 0 24px;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-left h2 {
  margin: 0;
  font-size: 20px;
  color: #303133;
  margin-right: 40px;
}

.top-menu {
  border-bottom: none !important;
  height: 60px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
  font-size: 14px;
  color: #606266;
}

.username {
  color: #409EFF;
  font-weight: bold;
}

.content-wrapper {
  max-width: 1200px;
  margin: 0 auto;
  background: transparent;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  padding: 15px 20px;
  border-radius: 8px;
  box-shadow: 0 1px 3px rgba(0,0,0,0.05);
}

.toolbar h3 {
  margin: 0;
  color: #303133;
  font-size: 18px;
}

.date-controls {
  display: flex;
  align-items: center;
}

.inspector-text {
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
</style>
