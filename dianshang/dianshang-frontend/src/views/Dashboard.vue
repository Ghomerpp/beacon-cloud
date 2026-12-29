<template>
  <div>
    <el-row :gutter="12">
      <el-col :span="6" v-for="c in cards" :key="c.label">
        <el-card shadow="never" style="margin-bottom: 12px">
          <div style="color: #909399; font-size: 13px">{{ c.label }}</div>
          <div :style="{ fontSize: '24px', fontWeight: 600, color: c.color || '#303133', marginTop: '6px' }">{{ c.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <span>断货记录（{{ data.shortageOpen }}）</span>
      </template>
      <el-table :data="data.shortages" size="small" empty-text="暂无断货">
        <el-table-column prop="skuCode" label="SKU 编码" width="120" />
        <el-table-column prop="skuName" label="商品名称" />
        <el-table-column prop="startAt" label="断货开始时间" width="180" />
        <el-table-column label="已断货" width="120">
          <template #default="{ row }">
            <el-tag type="danger">{{ row.days }} 天</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span>在途采购单（{{ data.inTransitOrders }}）</span></template>
          <el-table :data="data.inTransitOrderList" size="small" empty-text="暂无在途采购">
            <el-table-column prop="poNo" label="采购单号" width="180" />
            <el-table-column prop="shopName" label="供应商" show-overflow-tooltip />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="PO_STATUS[row.status]?.type">{{ PO_STATUS[row.status]?.text || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="金额" width="100">
              <template #default="{ row }">{{ MONEY(row.totalAmount) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span>待处理对账（{{ data.pendingRecons }}）</span></template>
          <el-table :data="data.pendingReconList" size="small" empty-text="暂无待处理对账">
            <el-table-column prop="reconNo" label="对账单号" width="180" />
            <el-table-column prop="poNo" label="采购单号" width="180" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="RECON_STATUS[row.status]?.type">{{ RECON_STATUS[row.status]?.text || row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="应付" width="100">
              <template #default="{ row }">{{ MONEY(row.payableAmount) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="80">
              <template #default="{ row }">
                <el-button v-if="['BOSS', 'FINANCE'].includes(auth.role)" link type="primary" @click="$router.push('/finance/reconciliations/' + row.id)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { MONEY, PO_STATUS, RECON_STATUS } from '../utils/labels'

const auth = useAuthStore()
const data = ref({
  skuTotal: 0, lowStockSkus: 0, shortageOpen: 0, shortages: [],
  openNeeds: 0, inTransitOrders: 0, inTransitOrderList: [],
  pendingRecons: 0, pendingReconList: [], payablePendingTotal: 0, paidTotal: 0
})

const cards = computed(() => [
  { label: '商品 SKU 总数', value: data.value.skuTotal },
  { label: '断货中 SKU', value: data.value.shortageOpen, color: data.value.shortageOpen > 0 ? '#f56c6c' : '' },
  { label: '低库存 SKU', value: data.value.lowStockSkus, color: data.value.lowStockSkus > 0 ? '#e6a23c' : '' },
  { label: '待处理采购需求', value: data.value.openNeeds },
  { label: '在途采购单', value: data.value.inTransitOrders },
  { label: '待处理对账', value: data.value.pendingRecons },
  { label: '待付款金额', value: MONEY(data.value.payablePendingTotal), color: '#e6a23c' },
  { label: '已付款总额', value: MONEY(data.value.paidTotal), color: '#67c23a' }
])

async function load() {
  data.value = await http.get('/dashboard/overview')
}

onMounted(load)
</script>
