import { createRouter, createWebHistory } from 'vue-router'
import Layout from '../layout/Layout.vue'

// roles 为空表示所有已登录角色可见
const routes = [
  { path: '/login', name: 'login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      { path: 'dashboard', name: 'dashboard', component: () => import('../views/Dashboard.vue'), meta: { title: '经营看板' } },
      { path: 'skus', name: 'skus', component: () => import('../views/Skus.vue'), meta: { title: '商品与货源' } },
      { path: 'offer-pool', name: 'offerPool', component: () => import('../views/OfferPool.vue'), meta: { title: '1688 货源池' } },
      { path: 'purchase/needs', name: 'purchaseNeeds', component: () => import('../views/PurchaseNeeds.vue'), meta: { title: '采购需求', roles: ['PURCHASER', 'BOSS'] } },
      { path: 'purchase/orders', name: 'purchaseOrders', component: () => import('../views/PurchaseOrders.vue'), meta: { title: '采购单', roles: ['PURCHASER', 'BOSS'] } },
      { path: 'purchase/orders/:id', name: 'purchaseOrderDetail', component: () => import('../views/PurchaseOrderDetail.vue'), meta: { title: '采购单详情', roles: ['PURCHASER', 'BOSS'] } },
      { path: 'warehouse/batches', name: 'warehouseBatches', component: () => import('../views/WarehouseBatches.vue'), meta: { title: '到货收货', roles: ['WAREHOUSE', 'BOSS'] } },
      { path: 'warehouse/receive/:poId', name: 'warehouseReceive', component: () => import('../views/WarehouseReceive.vue'), meta: { title: '登记到货', roles: ['WAREHOUSE', 'BOSS'] } },
      { path: 'warehouse/batches/:id', name: 'warehouseBatchDetail', component: () => import('../views/WarehouseBatchDetail.vue'), meta: { title: '批次详情', roles: ['WAREHOUSE', 'BOSS'] } },
      { path: 'warehouse/stock', name: 'warehouseStock', component: () => import('../views/WarehouseStock.vue'), meta: { title: '库存与流水', roles: ['WAREHOUSE', 'BOSS', 'PURCHASER'] } },
      { path: 'finance/reconciliations', name: 'reconciliations', component: () => import('../views/Reconciliations.vue'), meta: { title: '采购对账', roles: ['FINANCE', 'BOSS'] } },
      { path: 'finance/reconciliations/:id', name: 'reconciliationDetail', component: () => import('../views/ReconciliationDetail.vue'), meta: { title: '对账单详情', roles: ['FINANCE', 'BOSS'] } },
      { path: 'finance/payments', name: 'payments', component: () => import('../views/Payments.vue'), meta: { title: '付款记录', roles: ['FINANCE', 'BOSS'] } }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('ds_token')
  if (to.path === '/login') {
    return true
  }
  if (!token) {
    return '/login'
  }
  const user = JSON.parse(localStorage.getItem('ds_user') || 'null')
  const role = user?.role || ''
  if (to.meta?.roles && !to.meta.roles.includes(role)) {
    return '/dashboard'
  }
  return true
})

export default router
