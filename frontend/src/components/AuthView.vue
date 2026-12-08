<template>
  <div class="login-wrapper">
    <el-card class="login-card">
      <el-button class="back-home" link @click="emit('close')">← 返回首页</el-button>
      <template #header>
        <h2 class="login-title">每日设备巡检系统</h2>
        <p class="login-subtitle">
          {{ isLoginMode ? '登录后可以发布文章并使用巡检功能' : '注册新账号，需管理员审批' }}
        </p>
      </template>
      <el-form :model="authForm" @keyup.enter="isLoginMode ? handleLogin() : handleRegister()">
        <el-form-item>
          <el-input v-model="authForm.username" placeholder="请输入用户名" />
        </el-form-item>
        <el-form-item>
          <el-input v-model="authForm.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item v-if="!isLoginMode">
          <el-input v-model="authForm.name" placeholder="请输入真实姓名" />
        </el-form-item>
        <el-form-item v-if="!isLoginMode">
          <el-input v-model="authForm.confirmPassword" type="password" placeholder="请确认密码" show-password />
        </el-form-item>
        <el-button v-if="isLoginMode" type="primary" class="full-btn" :loading="loading" @click="handleLogin">
          登录
        </el-button>
        <el-button v-else type="success" class="full-btn" :loading="loading" @click="handleRegister">
          注册
        </el-button>
        <div class="auth-switch">
          <el-link type="primary" @click="toggleAuthMode">
            {{ isLoginMode ? '没有账号？去注册' : '已有账号？去登录' }}
          </el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { apiFetch, saveAuthToken, saveAuthUser } from '../utils/api'

const emit = defineEmits(['close', 'login-success'])

const isLoginMode = ref(true)
const loading = ref(false)
const authForm = ref({ username: '', name: '', password: '', confirmPassword: '' })

const resetForm = () => {
  authForm.value = { username: '', name: '', password: '', confirmPassword: '' }
}

const toggleAuthMode = () => {
  isLoginMode.value = !isLoginMode.value
  resetForm()
}

const handleLogin = async () => {
  if (!authForm.value.username || !authForm.value.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }

  loading.value = true
  try {
    const res = await apiFetch('/api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        username: authForm.value.username,
        password: authForm.value.password
      })
    })
    const data = await res.json()
    if (data.success) {
      saveAuthToken(data.token)
      saveAuthUser(data.user)
      ElMessage.success('登录成功')
      emit('login-success', data.user)
    } else {
      ElMessage.error(data.message || '登录失败')
    }
  } catch {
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
    const res = await apiFetch('/api/register', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        username: authForm.value.username,
        name: authForm.value.name,
        password: authForm.value.password
      })
    })
    const data = await res.json()
    if (data.success) {
      ElMessage.success(data.message)
      toggleAuthMode()
    } else {
      ElMessage.error(data.message || '注册失败')
    }
  } catch {
    ElMessage.error('网络错误，请稍后再试')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  padding: 24px;
  background: linear-gradient(135deg, #0f3b82 0%, #2563eb 48%, #38bdf8 100%);
}

.login-card {
  overflow: hidden;
  width: min(420px, 100%);
  border: 1px solid rgba(255, 255, 255, 0.55) !important;
  border-radius: 20px !important;
  box-shadow: 0 24px 60px rgba(12, 42, 100, 0.3) !important;
}

:deep(.login-card .el-card__header) {
  padding: 30px 30px 22px;
  border-bottom: 1px solid #edf2f8;
  background: linear-gradient(180deg, #f8fbff, #fff);
}

:deep(.login-card .el-card__body) {
  padding: 28px 30px 30px;
}

.login-title {
  text-align: center;
  margin: 0;
  color: #172554;
  font-size: 24px;
  letter-spacing: 0.04em;
}

.login-subtitle {
  text-align: center;
  margin: 10px 0 0;
  font-size: 13px;
  color: #64748b;
}

.back-home {
  margin: -10px 0 16px;
  padding: 0;
}

.full-btn {
  width: 100%;
  height: 44px;
  margin-top: 6px;
  border-radius: 10px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.auth-switch {
  text-align: center;
  margin-top: 22px;
  font-size: 14px;
}

@media (max-width: 768px) {
  .login-wrapper {
    padding: 16px;
  }

  .login-card {
    width: 100%;
  }
}
</style>
