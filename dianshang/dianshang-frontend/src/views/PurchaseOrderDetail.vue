<template>
  <div v-if="detail">
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>采购单 {{ detail.order.poNo }}</span>
          <div style="display: flex; gap: 8px">
            <el-button v-if="auth.role === 'PURCHASER' && detail.order.status === 'DRAFT'" type="primary" size="small" @click="act('place', '1688 模拟下单')">1688 下单</el-button>
            <el-button v-if="auth.role === 'PURCHASER' && detail.order.status === 'ORDERED'" type="warning" size="small" @click="act('sync', '同步 1688 订单（视为已支付）')">同步 1688 订单</el-button>
            <el-button v-if="['PURCHASER', 'WAREHOUSE'].includes(auth.role) && ['PAID', 'PARTIAL'].includes(detail.order.status)" type="success" size="small" @click="act('finish-receiving', '确认收货结束')">确认收货结束</el-button>
            <el-button size="small" @click="$router.push('/purchase/orders')">返回列表</el-button>
          </div>
        </div>
      </template>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="供应商">{{ detail.shopName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="PO_STATUS[detail.order.status]?.type">{{ PO_STATUS[detail.order.status]?.text || detail.order.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="1688 订单号">{{ detail.order.platformOrderNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="采购金额">{{ MONEY(detail.order.totalAmount) }}</el-descriptions-item>
        <el-descriptions-item label="1688 已付金额">{{ MONEY(detail.order.paidAmount) }}</el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detail.order.createdAt }}</el-descriptions-item>
        <el-descriptions-item label="下单时间">{{ detail.order.orderedAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="支付时间">{{ detail.order.paidAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="供应商申报已发">{{ detail.order.supplierClaimedQty ?? '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detail.order.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header><span>采购明细</span></template>
      <el-table :data="detail.items" size="small">
        <el-table-column label="商品" min-width="180">
          <template #default="{ row }">{{ row.skuCode }} {{ row.skuName }}</template>
        </el-table-column>
        <el-table-column prop="offerId" label="1688 商品ID" width="130" />
        <el-table-column prop="quantity" label="采购数" width="80" />
        <el-table-column label="单价" width="90">
          <template #default="{ row }">{{ MONEY(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="100">
          <template #default="{ row }">{{ MONEY(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="receivedQty" label="累计到货" width="90" />
        <el-table-column prop="qualifiedQty" label="累计合格" width="90" />
        <el-table-column label="累计破损" width="90">
          <template #default="{ row }">
            <span :style="{ color: row.damagedQty > 0 ? '#f56c6c' : '' }">{{ row.damagedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="未发" width="80">
          <template #default="{ row }">
            <span :style="{ color: row.quantity - row.receivedQty > 0 ? '#e6a23c' : '' }">{{ row.quantity - row.receivedQty }}</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header><span>到货批次（{{ batches.length }}）</span></template>
      <el-table :data="batches" size="small" empty-text="还没有到货">
        <el-table-column prop="batch.batchNo" label="批次号" width="200" />
        <el-table-column prop="warehouseName" label="收货仓库" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="BATCH_STATUS[row.batch.status]?.type" size="small">{{ BATCH_STATUS[row.batch.status]?.text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="batch.logisticsNo" label="物流单号" width="160" />
        <el-table-column prop="batch.arrivedAt" label="到货时间" width="180" />
        <el-table-column label="明细（到货/合格/破损）">
          <template #default="{ row }">
            <span v-for="it in row.items" :key="it.id" style="margin-right: 12px">{{ it.skuName }}: {{ it.arrivedQty }}/{{ it.qualifiedQty }}/{{ it.damagedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ row }">
            <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role)" link type="primary" @click="$router.push('/warehouse/batches/' + row.batch.id)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS, MONEY, PO_STATUS } from '../utils/labels'

const auth = useAuthStore()
const route = useRoute()
const detail = ref(null)
const batches = ref([])

async function load() {
  const id = route.params.id
  detail.value = await http.get('/purchase/orders/' + id)
  batches.value = await http.get('/warehouse/batches', { params: { poId: id } })
}

async function act(action, title) {
  if (action === 'finish-receiving') {
    const items = detail.value.items
    const orderedTotal = items.reduce((s, it) => s + it.quantity, 0)
    const receivedTotal = items.reduce((s, it) => s + it.receivedQty, 0)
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
    const r = await http.post(`/purchase/orders/${detail.value.order.id}/finish-receiving`, { supplierClaimedQty: claimed })
    ElMessage.success(`操作成功，当前状态：${PO_STATUS[r.order.status]?.text || r.order.status}`)
    await load()
    return
  }
  try {
    await ElMessageBox.confirm(`确定执行「${title}」？`, title, { type: 'warning' })
  } catch (e) {
    return
  }
  const r = await http.post(`/purchase/orders/${detail.value.order.id}/${action}`)
  ElMessage.success(`操作成功，当前状态：${PO_STATUS[r.order.status]?.text || r.order.status}`)
  await load()
}

onMounted(load)
</script>
