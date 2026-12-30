<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>采购单</span>
        <div style="display: flex; gap: 8px; align-items: center">
          <el-select v-model="status" placeholder="全部状态" clearable size="small" style="width: 150px" @change="load">
            <el-option v-for="(v, k) in PO_STATUS" :key="k" :label="v.text" :value="k" />
          </el-select>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column prop="order.poNo" label="采购单号" width="190">
        <template #default="{ row }">
          <el-link type="primary" @click="$router.push('/purchase/orders/' + row.order.id)">{{ row.order.poNo }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="shopName" label="供应商" min-width="160" />
      <el-table-column label="状态" width="130">
        <template #default="{ row }">
          <el-tag :type="PO_STATUS[row.order.status]?.type" size="small">{{ PO_STATUS[row.order.status]?.text || row.order.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="商品行" min-width="180">
        <template #default="{ row }">
          <span v-for="it in row.items" :key="it.id">{{ it.skuName }} × {{ it.quantity }} </span>
        </template>
      </el-table-column>
      <el-table-column label="总金额" width="100">
        <template #default="{ row }">{{ MONEY(row.order.totalAmount) }}</template>
      </el-table-column>
      <el-table-column label="1688 订单号" width="190">
        <template #default="{ row }">{{ row.order.platformOrderNo || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="230">
        <template #default="{ row }">
          <el-button v-if="auth.role === 'PURCHASER' && row.order.status === 'DRAFT'" type="primary" size="small" @click="act(row, 'place', '在 1688 模拟下单')">1688 下单</el-button>
          <el-button v-if="auth.role === 'PURCHASER' && row.order.status === 'ORDERED'" type="warning" size="small" @click="act(row, 'sync', '同步 1688 订单')">同步订单</el-button>
          <el-button v-if="['PURCHASER', 'WAREHOUSE'].includes(auth.role) && ['PAID', 'PARTIAL'].includes(row.order.status)" size="small" @click="act(row, 'finish-receiving', '确认收货结束')">确认收货结束</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { MONEY, PO_STATUS } from '../utils/labels'

const auth = useAuthStore()
const list = ref([])
const status = ref('')

async function load() {
  list.value = await http.get('/purchase/orders', { params: status.value ? { status: status.value } : {} })
}

const actTexts = { place: '1688 模拟下单', sync: '同步 1688 订单（视为已支付）', 'finish-receiving': '确认收货结束' }

async function act(row, action, title) {
  if (action === 'finish-receiving') {
    const orderedTotal = row.items.reduce((s, it) => s + it.quantity, 0)
    const receivedTotal = row.items.reduce((s, it) => s + it.receivedQty, 0)
    let claimed
    try {
      const r = await ElMessageBox.prompt(
        `仓库实收 ${receivedTotal}，采购总数 ${orderedTotal}。请输入供应商/采购申报已发数量（默认=采购总数）：`,
        '确认收货结束', { inputValue: String(orderedTotal), inputPattern: /^\d+$/, inputErrorMessage: '请输入非负整数' }
      )
      claimed = Number(r.value)
    } catch (e) {
      return
    }
    const r = await http.post(`/purchase/orders/${row.order.id}/finish-receiving`, { supplierClaimedQty: claimed })
    ElMessage.success(`操作成功，当前状态：${PO_STATUS[r.order.status]?.text || r.order.status}`)
    await load()
    return
  }
  try {
    await ElMessageBox.confirm(`确定对采购单 ${row.order.poNo} 执行「${title}」？`, title, { type: 'warning' })
  } catch (e) {
    return
  }
  const r = await http.post(`/purchase/orders/${row.order.id}/${action}`)
  ElMessage.success(`操作成功，当前状态：${PO_STATUS[r.order.status]?.text || r.order.status}`)
  await load()
}

onMounted(load)
</script>
