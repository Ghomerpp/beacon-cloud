<template>
  <el-container style="height: 100vh">
    <el-aside width="210px" style="background: #1f2d3d">
      <div style="color: #fff; font-size: 16px; font-weight: 600; padding: 18px 16px">老王采购仓储系统</div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#1f2d3d"
        text-color="#cfd8e3"
        active-text-color="#ffd04b"
        style="border-right: none"
      >
        <template v-for="item in menus" :key="item.path">
          <el-menu-item :index="item.path">{{ item.title }}</el-menu-item>
        </template>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header style="display: flex; align-items: center; justify-content: space-between; border-bottom: 1px solid #eee; background: #fff">
        <div style="font-size: 15px; color: #333">{{ $route.meta.title || '' }}</div>
        <div style="display: flex; align-items: center; gap: 12px">
          <el-tag type="info">{{ roleName }}</el-tag>
          <span>{{ auth.displayName }}</span>
          <el-button v-if="auth.role === 'BOSS'" size="small" @click="resetDemo">重置演示数据</el-button>
          <el-button size="small" @click="logout">退出登录</el-button>
        </div>
      </el-header>
      <el-main style="background: #f5f7fa; overflow: auto">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '../stores/auth'
import http from '../api/http'
import { ROLE_NAMES } from '../utils/labels'

const auth = useAuthStore()
const router = useRouter()

const roleName = computed(() => ROLE_NAMES[auth.role] || auth.role)

const allMenus = [
  { path: '/dashboard', title: '经营看板', roles: null },
  { path: '/ai-search', title: '以图搜品', roles: ['PURCHASER', 'BOSS'] },
  { path: '/skus', title: '商品与货源', roles: null },
  { path: '/offer-pool', title: '1688 货源池', roles: null },
  { path: '/purchase/needs', title: '采购需求', roles: ['PURCHASER', 'BOSS'] },
  { path: '/purchase/orders', title: '采购单', roles: ['PURCHASER', 'BOSS'] },
  { path: '/warehouse/batches', title: '到货收货', roles: ['WAREHOUSE', 'BOSS'] },
  { path: '/warehouse/stock', title: '库存与流水', roles: ['WAREHOUSE', 'BOSS', 'PURCHASER'] },
  { path: '/finance/reconciliations', title: '采购对账', roles: ['FINANCE', 'BOSS'] },
  { path: '/finance/payments', title: '付款记录', roles: ['FINANCE', 'BOSS'] }
]

const menus = computed(() =>
  allMenus.filter((m) => !m.roles || m.roles.includes(auth.role))
)

async function resetDemo() {
  try {
    await ElMessageBox.confirm('将清空所有采购/收货/对账业务单据，恢复到初始演示场景（保留 1688 真实数据与图片索引），确定重置？', '重置演示数据', { type: 'warning' })
  } catch (e) {
    return
  }
  await http.post('/admin/reset-demo')
  ElMessage.success('已重置为初始演示场景，请重新登录')
  auth.token = ''
  auth.user = null
  localStorage.removeItem('ds_token')
  localStorage.removeItem('ds_user')
  router.push('/login')
}

async function logout() {
  await auth.logout()
  router.push('/login')
}
</script>
