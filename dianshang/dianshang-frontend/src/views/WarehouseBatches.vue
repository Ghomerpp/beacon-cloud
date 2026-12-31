<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>待收货订单（全部采购单；点击订单进入登记到货页，可勾选多单批量登记到货）</span>
          <div style="display: flex; gap: 8px; align-items: center">
            <el-select v-model="status" placeholder="全部状态" clearable size="small" style="width: 150px" @change="onFilterChange">
              <el-option v-for="opt in statusOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <span v-if="selectedRows.length > 0" style="color: #909399; font-size: 12px">已选 {{ selectedRows.length }} 单</span>
            <el-button v-if="selectedRows.length > 0 && ['WAREHOUSE', 'BOSS'].includes(auth.role)" type="primary" size="small" @click="openBatch">
              批量登记到货
            </el-button>
            <el-button size="small" @click="load">刷新</el-button>
          </div>
        </div>
      </template>
      <el-table
        ref="tableRef"
        :data="list"
        row-key="order.id"
        size="small"
        style="cursor: pointer"
        empty-text="暂无采购单"
        @row-click="handleRowClick"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="40" />
        <el-table-column prop="order.poNo" label="采购单号" width="190" />
        <el-table-column prop="shopName" label="供应商" min-width="140" />
        <el-table-column label="快递单号" width="150">
          <template #default="{ row }">{{ row.order.logisticsNo || '-' }}</template>
        </el-table-column>
        <el-table-column label="采购时间" width="170">
          <template #default="{ row }">{{ row.order.paidAt || row.order.orderedAt || '-' }}</template>
        </el-table-column>
        <el-table-column label="商品（剩余未到）" min-width="200">
          <template #default="{ row }">
            <span v-for="it in row.items" :key="it.id" style="margin-right: 10px">{{ it.skuName }} × {{ it.quantity - it.receivedQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="PENDING_PO_STATUS[row.order.status]?.type || PO_STATUS[row.order.status]?.type" size="small">{{ PENDING_PO_STATUS[row.order.status]?.text || PO_STATUS[row.order.status]?.text || row.order.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="待入库批次" width="150">
          <template #default="{ row }">
            <template v-if="pendingBatchOf(row)">
              <el-tag type="warning" size="small">{{ BATCH_STATUS[pendingBatchOf(row).batch.status]?.text }}</el-tag>
              <el-button link type="primary" style="margin-left: 6px" @click.stop="goBatch(pendingBatchOf(row).batch.id)">继续入库</el-button>
            </template>
            <span v-else style="color: #c0c4cc">-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110">
          <template #default="{ row }">
            <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && ['PAID', 'PARTIAL'].includes(row.order.status)" type="primary" size="small" @click.stop="goReceive(row)">登记到货</el-button>
            <el-button v-else-if="['WAREHOUSE', 'BOSS'].includes(auth.role)" link type="primary" @click.stop="goReceive(row)">查看</el-button>
          </template>
        </el-table-column>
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

    <el-dialog v-model="batchDialogVisible" title="批量登记到货（每单生成一个批次）" width="860px">
      <el-form label-width="90px">
        <el-form-item label="收货仓库">
          <el-select v-model="batchWarehouseId" style="width: 260px">
            <el-option v-for="w in warehouses" :key="w.id" :value="w.id" :label="w.name" />
          </el-select>
        </el-form-item>
      </el-form>
      <el-table :data="batchRows" size="small" border>
        <el-table-column label="采购单号" width="180">
          <template #default="{ row }">{{ row.poNo }}</template>
        </el-table-column>
        <el-table-column label="剩余未到" min-width="170">
          <template #default="{ row }">
            <span v-for="it in row.items" :key="it.poItemId" style="margin-right: 8px">{{ it.skuName }} × {{ it.remaining }}</span>
          </template>
        </el-table-column>
        <el-table-column label="本批快递单号" width="190">
          <template #default="{ row }">
            <el-input v-model="row.logisticsNo" size="small" :placeholder="row.firstBatch ? '默认采购单快递单号' : '手填本批快递单号'" />
          </template>
        </el-table-column>
        <el-table-column label="到货数量" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.arrivedQty" :min="0" :max="row.totalRemaining" size="small" style="width: 105px" />
          </template>
        </el-table-column>
        <el-table-column label="损耗数量" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.damagedQty" :min="0" :max="row.arrivedQty" size="small" style="width: 105px" />
          </template>
        </el-table-column>
        <el-table-column label="合格数（自动）" width="100">
          <template #default="{ row }">
            <span style="font-weight: 600; color: #67c23a">{{ (row.arrivedQty || 0) - (row.damagedQty || 0) }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div style="color: #909399; font-size: 12px; margin-top: 8px">
        只对勾选的「已支付 / 部分到货」采购单生效；到货数量默认填满剩余未到（可改小实现分批）；多商品的订单按行顺序分配本批数量与损耗。提交后每单生成一个「已质检」批次，之后点「继续入库」逐单确认入库。
      </div>
      <template #footer>
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="batchSubmitting" :disabled="!batchWarehouseId" @click="submitBatch">提交（{{ batchRows.length }} 单）</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS, PENDING_PO_STATUS, PO_STATUS } from '../utils/labels'

const auth = useAuthStore()
const router = useRouter()
const list = ref([])
const pendingBatches = ref([])
const page = ref(1)
const total = ref(0)
const size = 10
const status = ref('')
const selectedRows = ref([])
const batchDialogVisible = ref(false)
const batchSubmitting = ref(false)
const batchWarehouseId = ref(null)
const batchRows = ref([])

const statusOptions = computed(() =>
  Object.entries(PO_STATUS)
    .filter(([k]) => k !== 'CLOSED')
    .map(([k, v]) => ({ value: k, label: v.text }))
)

function pendingBatchOf(row) {
  return pendingBatches.value.find((b) => b.batch.poId === row.order.id)
}

function handleRowClick(row, column) {
  if (column && (column.type === 'selection' || column.type === 'expand')) {
    return
  }
  goReceive(row)
}

function goReceive(row) {
  router.push('/warehouse/receive/' + row.order.id)
}

function goBatch(batchId) {
  router.push('/warehouse/batches/' + batchId)
}

function onSelectionChange(rows) {
  selectedRows.value = rows
}

async function load() {
  const params = { page: page.value, size }
  if (status.value) params.status = status.value
  const [orders, batches] = await Promise.all([
    http.get('/purchase/orders', { params }),
    http.get('/warehouse/pending-inbound-batches')
  ])
  list.value = orders.records || []
  total.value = orders.total || 0
  pendingBatches.value = batches || []
}

function onFilterChange() {
  page.value = 1
  load()
}

async function openBatch() {
  const eligible = selectedRows.value.filter((r) => ['PAID', 'PARTIAL'].includes(r.order.status))
  if (eligible.length === 0) {
    ElMessage.warning('勾选的采购单里没有「已支付 / 部分到货」的单，无需登记到货')
    return
  }
  const [whs] = await Promise.all([http.get('/warehouse/warehouses')])
  batchWarehouseId.value = whs.length ? whs[0].id : null
  const rows = []
  for (const r of eligible) {
    const b = await http.get('/warehouse/batches', { params: { poId: r.order.id, page: 1, size: 1 } })
    const firstBatch = !(b.total > 0)
    const items = r.items
      .map((it) => ({ poItemId: it.id, skuName: it.skuName, remaining: Math.max(it.quantity - it.receivedQty, 0) }))
      .filter((it) => it.remaining > 0)
    const totalRemaining = items.reduce((s, it) => s + it.remaining, 0)
    rows.push({
      poId: r.order.id,
      poNo: r.order.poNo,
      items,
      totalRemaining,
      firstBatch,
      logisticsNo: firstBatch ? (r.order.logisticsNo || '') : '',
      arrivedQty: totalRemaining,
      damagedQty: 0
    })
  }
  batchRows.value = rows.filter((r) => r.totalRemaining > 0)
  if (batchRows.value.length === 0) {
    ElMessage.warning('勾选的采购单没有剩余未到数量')
    return
  }
  batchDialogVisible.value = true
}

function buildItems(row) {
  let arrivedLeft = Number(row.arrivedQty) || 0
  let damagedLeft = Number(row.damagedQty) || 0
  const items = []
  for (const it of row.items) {
    if (arrivedLeft <= 0) break
    const take = Math.min(it.remaining, arrivedLeft)
    const dTake = Math.min(damagedLeft, take)
    arrivedLeft -= take
    damagedLeft -= dTake
    if (take > 0) {
      items.push({ poItemId: it.poItemId, arrivedQty: take, damagedQty: dTake })
    }
  }
  return items
}

async function submitBatch() {
  let ok = 0
  let fail = 0
  let firstError = ''
  batchSubmitting.value = true
  try {
    for (const row of batchRows.value) {
      if (!row.arrivedQty || row.arrivedQty <= 0) continue
      if ((row.damagedQty || 0) > row.arrivedQty) {
        fail++
        firstError = firstError || `${row.poNo}: 损耗数量不能超过到货数量`
        continue
      }
      const items = buildItems(row)
      if (items.length === 0) continue
      try {
        await http.post('/warehouse/batches', {
          poId: row.poId,
          warehouseId: batchWarehouseId.value,
          logisticsNo: row.logisticsNo,
          items
        })
        ok++
      } catch (e) {
        fail++
        firstError = firstError || `${row.poNo}: ${e?.message || '登记失败'}`
      }
    }
    ElMessage.success(`批量登记完成：成功 ${ok} 单${fail > 0 ? `，失败 ${fail} 单（${firstError}）` : ''}`)
    batchDialogVisible.value = false
    selectedRows.value = []
    await load()
  } finally {
    batchSubmitting.value = false
  }
}

onMounted(load)
</script>
