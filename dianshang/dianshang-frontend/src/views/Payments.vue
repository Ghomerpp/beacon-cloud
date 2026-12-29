<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>付款记录</span>
        <el-button size="small" @click="load">刷新</el-button>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column prop="paymentNo" label="付款单号" width="210" />
      <el-table-column prop="poId" label="采购单ID" width="90" />
      <el-table-column label="付款金额" width="120">
        <template #default="{ row }">
          <span style="color: #67c23a; font-weight: 600">{{ MONEY(row.amount) }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90" />
      <el-table-column prop="paidAt" label="付款时间" width="180" />
      <el-table-column prop="remark" label="备注" />
    </el-table>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'
import { MONEY } from '../utils/labels'

const list = ref([])

async function load() {
  list.value = await http.get('/finance/payments')
}

onMounted(load)
</script>
