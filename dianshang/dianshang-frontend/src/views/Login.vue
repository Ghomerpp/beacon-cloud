<template>
  <div class="login-page">
    <el-card class="login-card">
      <template #header>
        <div style="text-align: center; font-size: 20px; font-weight: 600">老王采购仓储系统</div>
      </template>
      <el-form :model="form" label-width="70px" @keyup.enter="submit">
        <el-form-item label="账号">
          <el-input v-model="form.username" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width: 100%" :loading="loading" @click="submit">登 录</el-button>
        </el-form-item>
      </el-form>
      <div style="color: #909399; font-size: 13px; margin-bottom: 8px">演示账号（密码均为 123456），点击一键填入：</div>
      <div style="display: flex; flex-wrap: wrap; gap: 8px">
        <el-button v-for="a in accounts" :key="a.username" size="small" @click="fill(a)">{{ a.label }}</el-button>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const accounts = [
  { username: 'boss', password: '123456', label: '老王（老板）' },
  { username: 'purchaser', password: '123456', label: '采购员小李' },
  { username: 'warehouse', password: '123456', label: '仓管小张' },
  { username: 'finance', password: '123456', label: '财务小刘' }
]

function fill(a) {
  form.username = a.username
  form.password = a.password
}

async function submit() {
  loading.value = true
  try {
    await auth.login(form.username, form.password)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #1f2d3d 0%, #3a5677 100%);
}
.login-card {
  width: 420px;
}
</style>
