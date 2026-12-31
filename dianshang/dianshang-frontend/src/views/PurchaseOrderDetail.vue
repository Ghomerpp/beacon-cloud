<template>
  <div v-if="detail">
    <el-alert v-if="['RECEIVED', 'SHORT_CLOSED'].includes(detail.order.status)" type="warning" :closable="false" style="margin-bottom: 12px">
      <template #title>
        <span>收货已结束（{{ PO_STATUS[detail.order.status]?.text }}），对账单已自动生成（待老板确认）→ 老板到「采购对账」确认后，财务付款，采购单会自动变为「已对账结算」。</span>
        <el-button v-if="auth.role === 'BOSS'" size="small" type="primary" style="margin-left: 8px" @click="$router.push('/finance/reconciliations')">去采购对账</el-button>
        <span v-if="auth.role === 'PURCHASER'" style="color: #909399; margin-left: 8px">（待老板确认后财务付款）</span>
      </template>
    </el-alert>
    <el-alert v-if="detail.order.status === 'SETTLED'" type="success" :closable="false" style="margin-bottom: 12px"
      title="已对账结算完成：财务已按实收合格数付款，本采购单流程已结案。" />

    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>采购单 {{ detail.order.poNo }}</span>
          <div style="display: flex; gap: 8px">
            <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role) && detail.order.status === 'DRAFT'" size="small" @click="openEdit">编辑采购单</el-button>
            <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role) && detail.order.status === 'DRAFT'" type="primary" size="small" @click="act('place', '1688 模拟下单')">1688 下单</el-button>
            <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role) && detail.order.status === 'ORDERED'" type="warning" size="small" @click="act('sync', '同步 1688 订单（视为已支付）')">同步 1688 订单</el-button>
            <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role) && ['DRAFT', 'ORDERED'].includes(detail.order.status)" type="danger" plain size="small" @click="cancelOrder">取消采购单</el-button>
            <el-button v-if="['PURCHASER', 'WAREHOUSE', 'BOSS'].includes(auth.role) && ['PAID', 'PARTIAL'].includes(detail.order.status)" type="success" size="small" @click="act('finish-receiving', '确认收货结束')">确认收货结束</el-button>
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
        <el-descriptions-item label="快递单号">{{ detail.order.logisticsNo || '-' }}</el-descriptions-item>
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

    <el-dialog v-model="editVisible" title="编辑采购单（待下单）" width="760px">
      <el-table :data="editRows" size="small" border>
        <el-table-column label="商品" min-width="170">
          <template #default="{ row }">{{ row.skuCode }} {{ row.skuName }}</template>
        </el-table-column>
        <el-table-column label="数量" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.quantity" :min="1" :step="1" step-strictly size="small" style="width: 110px" @change="onQtyChange(row)" />
          </template>
        </el-table-column>
        <el-table-column label="单价（改它算金额）" width="170">
          <template #default="{ row }">
            <el-input-number v-model="row.unitPrice" :min="0" :precision="2" :step="0.5" size="small" style="width: 140px" @change="onUnitChange(row)" />
          </template>
        </el-table-column>
        <el-table-column label="行金额/总价（改它算单价）" width="180">
          <template #default="{ row }">
            <el-input-number v-model="row.amount" :min="0" :precision="2" :step="1" size="small" style="width: 150px" @change="onAmountChange(row)" />
          </template>
        </el-table-column>
      </el-table>
      <div style="text-align: right; margin-top: 10px; font-weight: 600">
        采购单总金额：<span style="color: #67c23a">{{ MONEY(editTotal) }}</span>
      </div>
      <el-form label-width="60px" style="margin-top: 12px">
        <el-form-item label="备注">
          <el-input v-model="editRemark" placeholder="选填" />
        </el-form-item>
      </el-form>
      <div style="color: #909399; font-size: 12px">
        联动规则：改单价或数量 → 自动算行金额；直接改行金额（总价）→ 按数量反推单价（四舍五入到分）；总金额 = 各行金额之和。
      </div>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS, MONEY, PO_STATUS } from '../utils/labels'

const auth = useAuthStore()
const route = useRoute()
const detail = ref(null)
const batches = ref([])
const editVisible = ref(false)
const saving = ref(false)
const editRows = ref([])
const editRemark = ref('')

const editTotal = computed(() => editRows.value.reduce((s, r) => s + (Number(r.amount) || 0), 0))

const round2 = (n) => Math.round((Number(n) + Number.EPSILON) * 100) / 100
function onQtyChange(row) {
  row.quantity = row.quantity || 1
  row.amount = round2((Number(row.unitPrice) || 0) * row.quantity)
}
function onUnitChange(row) {
  row.unitPrice = Number(row.unitPrice) || 0
  row.amount = round2(row.unitPrice * (row.quantity || 1))
}
function onAmountChange(row) {
  if (!row.quantity) return
  const a = Number(row.amount) || 0
  row.unitPrice = round2(a / row.quantity)
  row.amount = round2(row.unitPrice * row.quantity)
}

function openEdit() {
  editRows.value = detail.value.items.map((it) => ({
    id: it.id,
    skuCode: it.skuCode,
    skuName: it.skuName,
    quantity: it.quantity,
    unitPrice: Number(it.unitPrice),
    amount: Number(it.amount)
  }))
  editRemark.value = detail.value.order.remark || ''
  editVisible.value = true
}

async function submitEdit() {
  for (const r of editRows.value) {
    if (!r.quantity || r.quantity < 1) {
      ElMessage.error('采购数量必须大于 0')
      return
    }
  }
  saving.value = true
  try {
    await http.put('/purchase/orders/' + detail.value.order.id, {
      remark: editRemark.value,
      items: editRows.value.map((r) => ({ id: r.id, quantity: r.quantity, unitPrice: r.unitPrice }))
    })
    ElMessage.success('采购单已保存')
    editVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function load() {
  const id = route.params.id
  detail.value = await http.get('/purchase/orders/' + id)
  const r = await http.get('/warehouse/batches', { params: { poId: id, page: 1, size: 100 } })
  batches.value = r.records || []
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

async function cancelOrder() {
  try {
    await ElMessageBox.confirm('确定取消该采购单？取消后状态变为「已关闭」，已下单未支付的会退回在途量。', '取消采购单', { type: 'warning' })
  } catch (e) {
    return
  }
  await http.post(`/purchase/orders/${detail.value.order.id}/cancel`)
  ElMessage.success('采购单已取消')
  await load()
}

onMounted(load)
</script>
