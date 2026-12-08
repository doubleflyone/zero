<template>
  <div class="app-container">
    <AuthView
      v-if="showAuthPage"
      @close="closeLoginPage"
      @login-success="handleLoginSuccess"
    />

    <el-container v-else class="main-container">
      <el-header class="header" :class="{ 'header--guest': !user }">
        <div class="header-left">
          <div class="brand">
            <span class="brand-mark">巡</span>
            <h2>设备巡检管理系统</h2>
          </div>
          <el-menu
            :default-active="activeMenu"
            mode="horizontal"
            class="top-menu"
            @select="handleMenuSelect"
          >
            <el-menu-item index="home">首页</el-menu-item>
            <el-menu-item v-if="user" index="inspection">巡检管理</el-menu-item>
            <el-menu-item v-if="user?.role === 'admin'" index="items">巡检项管理</el-menu-item>
            <el-menu-item v-if="user?.role === 'admin'" index="users">用户管理</el-menu-item>
          </el-menu>
        </div>

        <div v-if="user" class="user-info">
          <span>
            欢迎, <span class="username">{{ user.username }}</span>
            ({{ user.role === 'admin' ? '管理员' : '操作员' }})
          </span>
          <el-button type="danger" link :icon="SwitchButton" @click="handleLogout">退出</el-button>
        </div>
        <el-button v-else type="primary" round @click="openLoginPage">登录 / 注册</el-button>
      </el-header>

      <el-main>
        <BlogHome v-if="activeMenu === 'home'" :user="user" />
        <InspectionView v-else-if="user && activeMenu === 'inspection'" :user="user" />
        <InspectionItemsView v-else-if="activeMenu === 'items' && user?.role === 'admin'" />
        <UsersView v-else-if="activeMenu === 'users' && user?.role === 'admin'" :current-user-id="user.id" />
      </el-main>
    </el-container>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { SwitchButton } from '@element-plus/icons-vue'
import AuthView from './components/AuthView.vue'
import BlogHome from './components/BlogHome.vue'
import InspectionView from './components/InspectionView.vue'
import InspectionItemsView from './components/InspectionItemsView.vue'
import UsersView from './components/UsersView.vue'
import { clearAuthToken, clearAuthUser, getAuthUser, hasAuthToken } from './utils/api'
import './styles/app-layout.css'

const user = ref(null)
const showAuthPage = ref(false)
const activeMenu = ref('home')

const resolveMenuFromHash = (currentUser) => {
  const hash = window.location.hash.replace(/^#/, '')
  if (hash === 'inspection' && currentUser) return 'inspection'
  if (hash === 'items' && currentUser?.role === 'admin') return 'items'
  if (hash === 'users' && currentUser?.role === 'admin') return 'users'
  return 'home'
}

const syncUrlHash = (hash) => {
  if (hash) {
    if (window.location.hash !== `#${hash}`) window.location.hash = hash
  } else {
    window.history.replaceState(null, '', `${window.location.pathname}${window.location.search}`)
  }
}

const openLoginPage = () => {
  showAuthPage.value = true
  syncUrlHash('login')
}

const closeLoginPage = () => {
  showAuthPage.value = false
  activeMenu.value = resolveMenuFromHash(user.value)
  syncUrlHash(activeMenu.value === 'home' ? '' : activeMenu.value)
}

const handleLoginSuccess = (loggedInUser) => {
  user.value = loggedInUser
  showAuthPage.value = false
  activeMenu.value = 'home'
  syncUrlHash('')
}

const handleLogout = () => {
  user.value = null
  activeMenu.value = 'home'
  clearAuthUser()
  clearAuthToken()
  if (window.location.hash && window.location.hash !== '#login') {
    syncUrlHash('')
  }
}

const handleMenuSelect = (index) => {
  activeMenu.value = index
  syncUrlHash(index === 'home' ? '' : index)
}

const handleAuthExpired = () => {
  user.value = null
  activeMenu.value = 'home'
  syncUrlHash('')
  ElMessage.warning('登录已过期，请重新登录')
}

const handleHashChange = () => {
  if (window.location.hash === '#login') {
    showAuthPage.value = true
    return
  }
  showAuthPage.value = false
  activeMenu.value = resolveMenuFromHash(user.value)
}

onMounted(() => {
  window.addEventListener('inspection-auth-expired', handleAuthExpired)
  window.addEventListener('hashchange', handleHashChange)
  const stored = getAuthUser()
  if (stored && hasAuthToken()) {
    try {
      user.value = JSON.parse(stored)
    } catch {
      handleLogout()
    }
  } else {
    handleLogout()
  }
  handleHashChange()
})

onBeforeUnmount(() => {
  window.removeEventListener('inspection-auth-expired', handleAuthExpired)
  window.removeEventListener('hashchange', handleHashChange)
})
</script>

<style scoped>
.app-container {
  --brand: #2563eb;
  --brand-dark: #1d4ed8;
  --surface: rgba(255, 255, 255, 0.94);
  --line: #e5eaf3;
  min-height: 100vh;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
  background:
    radial-gradient(circle at 5% 0%, rgba(59, 130, 246, 0.16), transparent 30rem),
    radial-gradient(circle at 100% 10%, rgba(14, 165, 233, 0.12), transparent 26rem),
    #f6f8fc;
  color: #172033;
}

.main-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

.header {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 72px;
  padding: 0 clamp(16px, 4vw, 48px);
  background: rgba(255, 255, 255, 0.88);
  border-bottom: 1px solid rgba(226, 232, 240, 0.9);
  box-shadow: 0 4px 20px rgba(15, 23, 42, 0.05);
  backdrop-filter: blur(18px);
}

.header-left {
  display: flex;
  align-items: center;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  display: grid;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 10px;
  background: linear-gradient(135deg, var(--brand), #38bdf8);
  box-shadow: 0 6px 14px rgba(37, 99, 235, 0.28);
  color: #fff;
  font-size: 15px;
  font-weight: 800;
}

.header-left h2 {
  margin: 0 26px 0 0;
  color: #172554;
  font-size: 19px;
  letter-spacing: 0.03em;
}

.top-menu {
  border-bottom: none !important;
  background: transparent !important;
  height: 60px;
}

:deep(.top-menu .el-menu-item) {
  height: 72px;
  padding: 0 16px;
  color: #64748b;
  font-weight: 600;
}

:deep(.top-menu .el-menu-item.is-active) {
  color: var(--brand);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 15px;
  font-size: 14px;
  color: #606266;
  padding: 7px 10px 7px 14px;
  border: 1px solid #e6edf7;
  border-radius: 999px;
  background: #fff;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
}

.username {
  color: var(--brand-dark);
  font-weight: bold;
}

:deep(.el-main) {
  padding: 32px clamp(16px, 4vw, 48px) 48px;
}

@media (max-width: 768px) {
  .header {
    position: static;
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
    padding: 10px 12px;
    height: auto !important;
  }

  .header-left {
    flex-direction: column;
    align-items: flex-start;
    width: 100%;
    gap: 6px;
  }

  .brand-mark {
    display: none;
  }

  .header-left h2 {
    margin-right: 0;
    font-size: 17px;
  }

  .top-menu {
    width: 100%;
    overflow-x: auto;
    height: auto;
  }

  .user-info {
    width: 100%;
    justify-content: space-between;
    padding-left: 0;
    border: 0;
    box-shadow: none;
    background: transparent;
  }

  :deep(.el-main) {
    padding: 18px 10px 32px;
  }

  .header.header--guest {
    display: flex;
    height: 64px !important;
    padding: 0 14px;
    flex-direction: row;
    align-items: center;
    gap: 10px;
  }

  .header--guest .header-left {
    display: flex;
    width: auto;
    min-width: 0;
    flex: 1;
    flex-direction: row;
    align-items: center;
  }

  .header--guest .brand {
    min-width: 0;
  }

  .header--guest .brand h2 {
    overflow: hidden;
    margin: 0;
    font-size: 16px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .header--guest .top-menu {
    display: none;
  }

  .header--guest > .el-button {
    width: auto;
    margin: 0;
    flex: 0 0 auto;
  }
}
</style>
