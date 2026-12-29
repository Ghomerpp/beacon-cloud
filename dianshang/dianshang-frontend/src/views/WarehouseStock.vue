<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>库存余额</span>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </template>
      <el-table :data="stock" size="small">
        <el-table-column prop="skuCode" label="SKU 编码" width="110" />
        <el-table-column prop="skuName" label="商品名称" min-width="180" />
        <el-table-column prop="warehouseName" label="仓库" width="160" />
        <el-table-column prop="onHand" label="在库" width="80" />
        <el-table-column prop="available" label="可用（可卖）" width="110" />
        <el-table-column prop="inTransit" label="在途" width="80" />
      </el-table>
    </el-card>

    <el-card shadow="never">
      <template #header><span>库存流水（最近 200 条）</span></template>
      <el-table :data="movements" size="small">
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="row.changeType === 'INBOUND' ? 'success' : 'info'" size="small">{{ CHANGE_TYPE[row.changeType] || row.changeType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="变动数量" width="90">
          <template #default="{ row }">
            <span :style="{ color: row.quantity >= 0 ? '#67c23a' : '#f56c6c' }">{{ row.quantity > 0 ? '+' : '' }}{{ row.quantity }}</span>
          </template>
        </el-table-column>
        <el-table-column label="库存变化" width="110">
          <template #default="{ row }">{{ row.beforeQty }} → {{ row.afterQty }}</template>
        </el-table-column>
        <el-table-column prop="sourceNo" label="来源单号" width="200" />
        <el-table-column prop="remark" label="备注" min-width="200" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'
import { CHANGE_TYPE } from '../utils/labels'

const stock = ref([])
const movements = ref([])

async function load() {
  ;[stock.value, movements.value] = await Promise.all([
    http.get('/warehouse/stock'),
    http.get('/warehouse/movements')
  ])
}

onMounted(load)
</script>
