<template>
  <div v-if="detail">
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>对账单 {{ detail.reconciliation.reconNo }}</span>
          <div style="display: flex; gap: 8px">
            <el-button v-if="auth.role === 'BOSS' && detail.reconciliation.status === 'PENDING'" type="primary" :loading="submitting" @click="confirmRecon">确认对账单</el-button>
            <el-button v-if="['FINANCE', 'BOSS'].includes(auth.role) && detail.reconciliation.status === 'CONFIRMED'" type="success" :loading="submitting" @click="payRecon">确认付款</el-button>
            <el-button size="small" @click="$router.push('/finance/reconciliations')">返回列表</el-button>
          </div>
        </div>
      </template>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="采购单号">{{ detail.poNo }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ detail.shopName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="RECON_STATUS[detail.reconciliation.status]?.type">{{ RECON_STATUS[detail.reconciliation.status]?.text }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="名义采购额">{{ MONEY(detail.reconciliation.purchasedAmount) }}</el-descriptions-item>
        <el-descriptions-item label="应付金额">
          <span style="color: #67c23a; font-weight: 600">{{ MONEY(detail.reconciliation.payableAmount) }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="扣减金额">
          <span style="color: #f56c6c">{{ MONEY(detail.reconciliation.deductionAmount) }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="生成时间">{{ detail.reconciliation.generatedAt }}</el-descriptions-item>
        <el-descriptions-item label="老板确认时间">{{ detail.reconciliation.confirmedAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="付款单号">{{ detail.payment ? `${detail.payment.paymentNo}（${MONEY(detail.payment.amount)}，${detail.payment.paidAt}）` : '-' }}</el-descriptions-item>
      </el-descriptions>
      <el-alert
        v-if="detail.reconciliation.deductionAmount > 0"
        style="margin-top: 10px"
        type="warning" :closable="false"
        :title="`三方口径：采购下单 ${detail.items.reduce((s, i) => s + i.orderedQty, 0)}，供应商/采购申报已发 ${detail.supplierClaimedQty ?? '-'}，仓库实收 ${detail.items.reduce((s, i) => s + i.receivedQty, 0)}（合格 ${detail.items.reduce((s, i) => s + i.qualifiedQty, 0)}，破损 ${detail.items.reduce((s, i) => s + i.damagedQty, 0)}），未发 ${detail.items.reduce((s, i) => s + i.missingQty, 0)}；收货结论：${PO_STATUS[detail.poStatus]?.text || detail.poStatus}；应付按合格数计算，破损+未发共扣减 ${MONEY(detail.reconciliation.deductionAmount)}`"
      />
    </el-card>

    <el-card shadow="never">
      <template #header><span>对账明细与差异</span></template>
      <el-table :data="detail.items" size="small">
        <el-table-column label="商品" min-width="170">
          <template #default="{ row }">{{ row.skuCode }} {{ row.skuName }}</template>
        </el-table-column>
        <el-table-column prop="orderedQty" label="采购数" width="75" />
        <el-table-column prop="receivedQty" label="实到" width="70" />
        <el-table-column prop="qualifiedQty" label="合格" width="70" />
        <el-table-column label="破损" width="70">
          <template #default="{ row }"><span :style="{ color: row.damagedQty > 0 ? '#f56c6c' : '' }">{{ row.damagedQty }}</span></template>
        </el-table-column>
        <el-table-column label="未发" width="70">
          <template #default="{ row }"><span :style="{ color: row.missingQty > 0 ? '#f56c6c' : '' }">{{ row.missingQty }}</span></template>
        </el-table-column>
        <el-table-column label="单价" width="85">
          <template #default="{ row }">{{ MONEY(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="应付" width="95">
          <template #default="{ row }">{{ MONEY(row.payableAmount) }}</template>
        </el-table-column>
        <el-table-column label="扣减" width="95">
          <template #default="{ row }">
            <span :style="{ color: row.deductionAmount > 0 ? '#f56c6c' : '' }">{{ MONEY(row.deductionAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="差异类型" width="110">
          <template #default="{ row }">
            <el-tag :type="DIFF_TYPE[row.diffType]?.type" size="small">{{ DIFF_TYPE[row.diffType]?.text || row.diffType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理方式" width="150">
          <template #default="{ row }">
            <el-select v-if="['FINANCE', 'BOSS'].includes(auth.role) && detail.reconciliation.status === 'PENDING' && row.diffType !== 'NONE'"
              :model-value="row.handleWay" size="small" style="width: 120px"
              @change="(v) => updateHandle(row, v)">
              <el-option label="扣减不付" value="DEDUCT" />
              <el-option label="标记索赔" value="CLAIM" />
            </el-select>
            <span v-else>{{ HANDLE_WAY[row.handleWay] || row.handleWay }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div style="color: #909399; font-size: 12px; margin-top: 8px">说明：处理方式是差异的跟进标记（扣减不付 / 标记索赔——仅记录，线下与供应商跟进），不影响应付金额：应付始终按仓库验收合格数量计算。</div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { DIFF_TYPE, HANDLE_WAY, MONEY, PO_STATUS, RECON_STATUS } from '../utils/labels'

const auth = useAuthStore()
const route = useRoute()
const detail = ref(null)
const submitting = ref(false)

async function load() {
  detail.value = await http.get('/finance/reconciliations/' + route.params.id)
}

async function updateHandle(row, handleWay) {
  await http.post(`/finance/reconciliations/${route.params.id}/items/${row.id}/handle`, { handleWay })
  ElMessage.success('处理方式已更新')
  await load()
}

async function confirmRecon() {
  try {
    await ElMessageBox.confirm('确认对账单的应付金额与差异处理方式，确认后不可修改，是否确认？', '老板确认对账单', { type: 'warning' })
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    await http.post(`/finance/reconciliations/${route.params.id}/confirm`)
    ElMessage.success('已确认，等待财务付款')
    await load()
  } finally {
    submitting.value = false
  }
}

async function payRecon() {
  try {
    await ElMessageBox.confirm(`确认向供应商付款 ${MONEY(detail.value.reconciliation.payableAmount)}？`, '确认付款', { type: 'warning' })
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const r = await http.post(`/finance/reconciliations/${route.params.id}/pay`)
    ElMessage.success('付款完成：' + r.payment.paymentNo)
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
