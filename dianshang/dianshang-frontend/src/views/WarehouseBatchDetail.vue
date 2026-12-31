<template>
  <div v-if="detail">
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>到货批次 {{ detail.batch.batchNo }}</span>
          <el-button size="small" @click="$router.push('/warehouse/batches')">返回列表</el-button>
        </div>
      </template>
      <el-descriptions :column="3" border size="small">
        <el-descriptions-item label="采购单号">{{ detail.poNo }}</el-descriptions-item>
        <el-descriptions-item label="供应商">{{ detail.shopName }}</el-descriptions-item>
        <el-descriptions-item label="收货仓库">{{ detail.warehouseName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="BATCH_STATUS[detail.batch.status]?.type">{{ BATCH_STATUS[detail.batch.status]?.text }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="物流单号">{{ detail.batch.logisticsNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="到货时间">{{ detail.batch.arrivedAt }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.inbound" label="入库单号">{{ detail.inbound.inboundNo }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.inbound" label="入库总数">{{ detail.inbound.totalQty }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.inbound" label="入库时间">{{ detail.inbound.createdAt }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>{{ detail.batch.status === 'ARRIVED' ? '质检：填写本批合格数 / 破损数（合格 + 破损 = 到货数）' : '收货质检明细' }}</span>
          <div>
            <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && detail.batch.status === 'ARRIVED'" type="primary" :loading="submitting" @click="submitCheck">提交质检</el-button>
            <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && detail.batch.status === 'CHECKED'" type="success" :loading="submitting" @click="doInbound">确认入库</el-button>
          </div>
        </div>
      </template>
      <el-table :data="rows" size="small">
        <el-table-column label="商品" min-width="170">
          <template #default="{ row }">{{ row.skuCode }} {{ row.skuName }}</template>
        </el-table-column>
        <el-table-column prop="orderedQty" label="采购数" width="80" />
        <el-table-column prop="arrivedQty" label="本批到货" width="90" />
        <el-table-column label="合格数" width="150">
          <template #default="{ row }">
            <el-input-number v-if="editable" v-model="row.qualifiedQty" :min="0" :max="row.arrivedQty" size="small" style="width: 120px" />
            <span v-else>{{ row.qualifiedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="破损数" width="150">
          <template #default="{ row }">
            <el-input-number v-if="editable" v-model="row.damagedQty" :min="0" :max="row.arrivedQty" size="small" style="width: 120px" />
            <span v-else :style="{ color: row.damagedQty > 0 ? '#f56c6c' : '' }">{{ row.damagedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="校验" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.qualifiedQty + row.damagedQty === row.arrivedQty" type="success" size="small">对得上</el-tag>
            <el-tag v-else type="danger" size="small">不算平</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备注" min-width="160">
          <template #default="{ row }">
            <el-input v-if="editable" v-model="row.remark" size="small" placeholder="如：3 个破损" />
            <span v-else>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="checkedAt" label="质检时间" width="170" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS } from '../utils/labels'

const auth = useAuthStore()
const route = useRoute()
const detail = ref(null)
const rows = ref([])
const submitting = ref(false)

const editable = computed(() => ['WAREHOUSE', 'BOSS'].includes(auth.role) && detail.value?.batch.status === 'ARRIVED')

async function load() {
  detail.value = await http.get('/warehouse/batches/' + route.params.id)
  rows.value = detail.value.items.map((it) => ({
    ...it,
    qualifiedQty: detail.value.batch.status === 'ARRIVED' ? it.arrivedQty : it.qualifiedQty,
    damagedQty: detail.value.batch.status === 'ARRIVED' ? 0 : it.damagedQty,
    remark: it.remark || ''
  }))
}

async function submitCheck() {
  const bad = rows.value.find((r) => r.qualifiedQty + r.damagedQty !== r.arrivedQty)
  if (bad) {
    ElMessage.warning(`「${bad.skuName}」合格数 + 破损数 必须等于到货数 ${bad.arrivedQty}`)
    return
  }
  submitting.value = true
  try {
    await http.post(`/warehouse/batches/${route.params.id}/check`, {
      items: rows.value.map((r) => ({
        receiptItemId: r.id,
        qualifiedQty: r.qualifiedQty,
        damagedQty: r.damagedQty,
        remark: r.remark
      }))
    })
    ElMessage.success('质检提交成功')
    await load()
  } finally {
    submitting.value = false
  }
}

async function doInbound() {
  try {
    await ElMessageBox.confirm('质检合格的货物将入系统库存并变为可卖，确定入库？', '确认入库', { type: 'warning' })
  } catch (e) {
    return
  }
  submitting.value = true
  try {
    const r = await http.post(`/warehouse/batches/${route.params.id}/inbound`)
    ElMessage.success(`入库成功：入库单 ${r.inbound.inboundNo}，共入库 ${r.inbound.totalQty} 件`)
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
