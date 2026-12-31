<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>采购对账（收货结束自动生成；按实收合格数出应付，破损/未发扣减）</span>
        <el-button size="small" @click="load">刷新</el-button>
      </div>
    </template>
    <el-table :data="list" size="small" style="cursor: pointer" @row-click="goDetail" empty-text="暂无对账单（采购单收货结束时会自动生成）">
      <el-table-column label="对账单号" width="190">
        <template #default="{ row }">
          <el-link type="primary" @click.stop="goDetail(row)">{{ row.reconciliation.reconNo }}</el-link>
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
    <div style="display: flex; justify-content: flex-end; margin-top: 12px">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next, jumper"
        @current-change="load"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../api/http'
import { MONEY, RECON_STATUS } from '../utils/labels'

const router = useRouter()
const list = ref([])
const page = ref(1)
const total = ref(0)
const size = 10

function goDetail(row) {
  router.push('/finance/reconciliations/' + row.reconciliation.id)
}

async function load() {
  const r = await http.get('/finance/reconciliations', { params: { page: page.value, size } })
  list.value = r.records || []
  total.value = r.total || 0
}

onMounted(load)
</script>
