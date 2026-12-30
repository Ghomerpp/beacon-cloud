<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>采购对账（按实收合格数出应付，破损/未发扣减）</span>
        <div>
          <el-button v-if="auth.role === 'FINANCE'" type="primary" @click="openGenerate">生成对账单</el-button>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column label="对账单号" width="190">
        <template #default="{ row }">
          <el-link type="primary" @click="$router.push('/finance/reconciliations/' + row.reconciliation.id)">{{ row.reconciliation.reconNo }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="poNo" label="采购单号" width="190" />
      <el-table-column prop="shopName" label="供应商" min-width="150" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="RECON_STATUS[row.reconciliation.status]?.type" size="small">{{ RECON_STATUS[row.reconciliation.status]?.text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="名义采购额" width="110">
        <template #default="{ row }">{{ MONEY(row.reconciliation.purchasedAmount) }}</template>
      </el-table-column>
      <el-table-column label="应付金额" width="110">
        <template #default="{ row }">
          <span style="color: #67c23a; font-weight: 600">{{ MONEY(row.reconciliation.payableAmount) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="扣减金额" width="110">
        <template #default="{ row }">
          <span :style="{ color: row.reconciliation.deductionAmount > 0 ? '#f56c6c' : '' }">{{ MONEY(row.reconciliation.deductionAmount) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="reconciliation.generatedAt" label="生成时间" width="170" />
    </el-table>

    <el-dialog v-model="dialogVisible" title="生成对账单" width="520px">
      <el-form label-width="90px">
        <el-form-item label="采购单">
          <el-select v-model="poId" placeholder="选择收货已结束的采购单" style="width: 100%">
            <el-option v-for="po in receivedOrders" :key="po.order.id" :value="po.order.id"
              :label="`${po.order.poNo}｜${po.shopName}｜${PO_STATUS[po.order.status]?.text || po.order.status}｜采购额 ${MONEY(po.order.totalAmount)}`" />
          </el-select>
        </el-form-item>
        <div style="color: #909399; font-size: 12px">只有收货已结束（已收齐 / 短收结束）的采购单可以生成对账单；一单一账单。</div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="!poId" @click="submit">生成</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { MONEY, PO_STATUS, RECON_STATUS } from '../utils/labels'

const auth = useAuthStore()
const router = useRouter()
const list = ref([])
const dialogVisible = ref(false)
const submitting = ref(false)
const poId = ref(null)
const receivedOrders = ref([])

async function load() {
  list.value = await http.get('/finance/reconciliations')
}

async function openGenerate() {
  poId.value = null
  const all = await http.get('/purchase/orders')
  receivedOrders.value = all.filter((po) => ['RECEIVED', 'SHORT_CLOSED'].includes(po.order.status))
  if (receivedOrders.value.length === 0) {
    ElMessage.warning('没有收货已结束（已收齐/短收结束）的采购单，先去完成收货')
    return
  }
  dialogVisible.value = true
}

async function submit() {
  submitting.value = true
  try {
    const detail = await http.post('/finance/reconciliations', { poId: poId.value })
    dialogVisible.value = false
    ElMessage.success('对账单已生成：' + detail.reconciliation.reconNo)
    router.push('/finance/reconciliations/' + detail.reconciliation.id)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
