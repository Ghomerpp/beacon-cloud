<template>
  <div v-if="detail">
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>登记到货 · 采购单 {{ detail.order.poNo }}</span>
          <el-button size="small" @click="$router.push('/warehouse/batches')">返回到货收货</el-button>
        </div>
      </template>
      <el-descriptions :column="4" border size="small">
        <el-descriptions-item label="供应商">{{ detail.shopName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="PO_STATUS[detail.order.status]?.type" size="small">{{ PO_STATUS[detail.order.status]?.text || detail.order.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="采购快递单号">{{ detail.order.logisticsNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="采购时间">{{ detail.order.paidAt || detail.order.orderedAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="采购总数">{{ totals.ordered }}</el-descriptions-item>
        <el-descriptions-item label="累计到货">{{ totals.received }}</el-descriptions-item>
        <el-descriptions-item label="累计合格 / 破损">{{ totals.qualified }} / {{ totals.damaged }}</el-descriptions-item>
        <el-descriptions-item label="未到">{{ totals.missing }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div style="display: flex; gap: 10px; align-items: center; flex-wrap: wrap">
          <span>历史批次（共 {{ batches.length }} 批）</span>
          <el-select v-model="selected" size="small" style="width: 460px">
            <el-option value="new" label="＋ 登记新到货" :disabled="!canReceive" />
            <el-option v-for="b in batches" :key="b.batch.id" :value="b.batch.id"
              :label="`${b.batch.batchNo}｜快递 ${b.batch.logisticsNo || '-'}｜${BATCH_STATUS[b.batch.status]?.text}｜${b.batch.arrivedAt}`" />
          </el-select>
          <el-tag v-if="selected === 'new'" type="primary" size="small">登记表单（可编辑）</el-tag>
          <el-tag v-else type="info" size="small">历史登记记录（只读追溯）</el-tag>
        </div>
      </template>

      <!-- 登记新到货（可编辑表单） -->
      <div v-if="selected === 'new'">
        <el-form label-width="100px">
          <el-form-item label="收货仓库">
            <el-select v-model="form.warehouseId" style="width: 260px">
              <el-option v-for="w in warehouses" :key="w.id" :value="w.id" :label="w.name" />
            </el-select>
          </el-form-item>
          <el-form-item label="本批快递单号">
            <el-input v-model="form.logisticsNo" style="width: 360px"
              :placeholder="firstBatch ? '默认带出采购单快递单号，可修改' : '该采购单已有到货批次，请手填本批快递单号'" />
            <span v-if="!firstBatch" style="color: #e6a23c; font-size: 12px; margin-left: 8px">已是第 {{ batches.length + 1 }} 批：每批快递单号可以不同</span>
          </el-form-item>
          <el-form-item label="到货明细">
            <el-table :data="arrivals" size="small" border style="width: 100%">
              <el-table-column label="商品">
                <template #default="{ row }">{{ row.skuName }}</template>
              </el-table-column>
              <el-table-column label="采购数" width="70">
                <template #default="{ row }">{{ row.quantity }}</template>
              </el-table-column>
              <el-table-column label="已到" width="60">
                <template #default="{ row }">{{ row.receivedQty }}</template>
              </el-table-column>
              <el-table-column label="到货数量" width="140">
                <template #default="{ row }">
                  <el-input-number v-model="row.arrivedQty" :min="0" :max="row.quantity - row.receivedQty" size="small" style="width: 115px" />
                </template>
              </el-table-column>
              <el-table-column label="损耗数量" width="140">
                <template #default="{ row }">
                  <el-input-number v-model="row.damagedQty" :min="0" :max="row.arrivedQty" size="small" style="width: 115px" />
                </template>
              </el-table-column>
              <el-table-column label="合格数（自动）" width="100">
                <template #default="{ row }">
                  <span style="font-weight: 600; color: #67c23a">{{ (row.arrivedQty || 0) - (row.damagedQty || 0) }}</span>
                </template>
              </el-table-column>
            </el-table>
            <div style="color: #909399; font-size: 12px; margin-top: 6px">
              只填到货数量大于 0 的行才会登记到本批次；合格数 = 到货数量 − 损耗数量。提交后批次直接进入「已质检」，在上方下拉切到该批次可点「确认入库」。
            </div>
          </el-form-item>
        </el-form>
        <div style="text-align: right">
          <el-button type="primary" :loading="submitting" :disabled="!form.warehouseId" @click="submit">登记到货</el-button>
        </div>
      </div>

      <!-- 历史批次详情（只读） -->
      <div v-else-if="currentBatch">
        <el-descriptions :column="3" border size="small" style="margin-bottom: 12px">
          <el-descriptions-item label="批次号">{{ currentBatch.batch.batchNo }}</el-descriptions-item>
          <el-descriptions-item label="本批快递单号">{{ currentBatch.batch.logisticsNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="收货仓库">{{ currentBatch.warehouseName }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="BATCH_STATUS[currentBatch.batch.status]?.type" size="small">{{ BATCH_STATUS[currentBatch.batch.status]?.text }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="到货时间">{{ currentBatch.batch.arrivedAt }}</el-descriptions-item>
          <el-descriptions-item label="入库单号">
            {{ currentBatch.inbound ? currentBatch.inbound.inboundNo + '（' + (currentBatch.inbound.status === 'STORED' ? '已入库' : '待入库') + '）' : '-' }}
          </el-descriptions-item>
        </el-descriptions>
        <el-table :data="currentBatch.items" size="small" border>
          <el-table-column label="商品" min-width="180">
            <template #default="{ row }">{{ row.skuCode }} {{ row.skuName }}</template>
          </el-table-column>
          <el-table-column prop="arrivedQty" label="到货" width="80" />
          <el-table-column prop="qualifiedQty" label="合格" width="80" />
          <el-table-column label="损耗" width="80">
            <template #default="{ row }">
              <span :style="{ color: row.damagedQty > 0 ? '#f56c6c' : '' }">{{ row.damagedQty }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="remark" label="备注" />
          <el-table-column prop="checkedAt" label="清点时间" width="170" />
        </el-table>
        <div style="margin-top: 12px; text-align: right">
          <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && currentBatch.batch.status === 'CHECKED'" @click="openEditBatch">编辑本批</el-button>
          <el-button @click="$router.push('/warehouse/batches/' + currentBatch.batch.id)">去批次详情页</el-button>
          <el-button
            v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && currentBatch.batch.status === 'CHECKED'"
            type="success" :loading="inbounding" @click="doInbound">确认入库</el-button>
        </div>
      </div>
    </el-card>

    <el-dialog v-model="editVisible" title="修改批次（已质检未入库，入库前可改）" width="720px">
      <el-form label-width="100px">
        <el-form-item label="收货仓库">
          <el-select v-model="editForm.warehouseId" style="width: 260px">
            <el-option v-for="w in warehouses" :key="w.id" :value="w.id" :label="w.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="本批快递单号">
          <el-input v-model="editForm.logisticsNo" style="width: 360px" />
        </el-form-item>
        <el-form-item label="到货明细">
          <el-table :data="editForm.rows" size="small" border style="width: 100%">
            <el-table-column label="商品">
              <template #default="{ row }">{{ row.skuName }}</template>
            </el-table-column>
            <el-table-column label="到货数量" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.arrivedQty" :min="0" size="small" style="width: 115px" />
              </template>
            </el-table-column>
            <el-table-column label="损耗数量" width="140">
              <template #default="{ row }">
                <el-input-number v-model="row.damagedQty" :min="0" :max="row.arrivedQty" size="small" style="width: 115px" />
              </template>
            </el-table-column>
            <el-table-column label="合格数（自动）" width="100">
              <template #default="{ row }">
                <span style="font-weight: 600; color: #67c23a">{{ (row.arrivedQty || 0) - (row.damagedQty || 0) }}</span>
              </template>
            </el-table-column>
          </el-table>
          <div style="color: #909399; font-size: 12px; margin-top: 6px">
            未入库前都可以修改；到货数量不能超过该行剩余未到数量（已扣除其他未入库批次占用），损耗不能超过到货数。保存后待入库单的仓库与数量同步更新、单号不变；确认入库后不可再改。
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitEditBatch">保存修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS, PO_STATUS } from '../utils/labels'

const route = useRoute()
const auth = useAuthStore()
const detail = ref(null)
const batches = ref([])
const warehouses = ref([])
const selected = ref('new')
const submitting = ref(false)
const inbounding = ref(false)
const editVisible = ref(false)
const editSaving = ref(false)
const form = reactive({ warehouseId: null, logisticsNo: '' })
const arrivals = ref([])
const editForm = reactive({ warehouseId: null, logisticsNo: '', rows: [] })

const canReceive = computed(() => detail.value && ['PAID', 'PARTIAL'].includes(detail.value.order.status))
const firstBatch = computed(() => batches.value.length === 0)
const currentBatch = computed(() => (selected.value === 'new' ? null : batches.value.find((b) => b.batch.id === selected.value)))
const totals = computed(() => {
  const items = detail.value?.items || []
  const ordered = items.reduce((s, it) => s + it.quantity, 0)
  const received = items.reduce((s, it) => s + it.receivedQty, 0)
  const qualified = items.reduce((s, it) => s + it.qualifiedQty, 0)
  const damaged = items.reduce((s, it) => s + it.damagedQty, 0)
  return { ordered, received, qualified, damaged, missing: ordered - received }
})

function resetForm() {
  form.logisticsNo = firstBatch.value ? (detail.value?.order.logisticsNo || '') : ''
  arrivals.value = (detail.value?.items || []).map((it) => ({
    poItemId: it.id,
    skuName: `${it.skuCode} ${it.skuName}`,
    quantity: it.quantity,
    receivedQty: it.receivedQty,
    arrivedQty: 0,
    damagedQty: 0
  }))
}

async function load() {
  const poId = route.params.poId
  const [d, b, w] = await Promise.all([
    http.get('/purchase/orders/' + poId),
    http.get('/warehouse/batches', { params: { poId, page: 1, size: 100 } }),
    http.get('/warehouse/warehouses')
  ])
  detail.value = d
  batches.value = b.records || []
  warehouses.value = w
  if (!form.warehouseId && warehouses.value.length > 0) {
    form.warehouseId = warehouses.value[0].id
  }
  if (!canReceive.value && selected.value === 'new') {
    selected.value = batches.value[0]?.batch.id ?? 'new'
  }
  if (selected.value === 'new') {
    resetForm()
  }
}

watch(selected, (v) => {
  if (v === 'new') {
    resetForm()
  }
})

async function submit() {
  const rows = arrivals.value.filter((a) => a.arrivedQty > 0)
  if (rows.length === 0) {
    ElMessage.warning('请填写至少一行到货数量')
    return
  }
  for (const a of rows) {
    if ((a.damagedQty || 0) > a.arrivedQty) {
      ElMessage.error('损耗数量不能超过到货数量')
      return
    }
  }
  const items = rows.map((a) => ({ poItemId: a.poItemId, arrivedQty: a.arrivedQty, damagedQty: a.damagedQty || 0 }))
  submitting.value = true
  try {
    const detailResp = await http.post('/warehouse/batches', {
      poId: Number(route.params.poId),
      warehouseId: form.warehouseId,
      logisticsNo: form.logisticsNo,
      items
    })
    ElMessage.success('到货已登记并完成清点：' + detailResp.batch.batchNo)
    selected.value = detailResp.batch.id
    await load()
  } finally {
    submitting.value = false
  }
}

async function doInbound() {
  inbounding.value = true
  try {
    await http.post('/warehouse/batches/' + currentBatch.value.batch.id + '/inbound')
    ElMessage.success('入库成功，批次已入库')
    await load()
  } finally {
    inbounding.value = false
  }
}

function openEditBatch() {
  const b = currentBatch.value
  if (!b) return
  editForm.warehouseId = b.batch.warehouseId
  editForm.logisticsNo = b.batch.logisticsNo || ''
  editForm.rows = (b.items || []).map((it) => ({
    receiptItemId: it.id,
    skuName: `${it.skuCode || ''} ${it.skuName || ''}`.trim(),
    arrivedQty: it.arrivedQty,
    damagedQty: it.damagedQty
  }))
  editVisible.value = true
}

async function submitEditBatch() {
  for (const r of editForm.rows) {
    if ((r.arrivedQty || 0) < 0) {
      ElMessage.error('到货数量不能为负数')
      return
    }
    if ((r.damagedQty || 0) > (r.arrivedQty || 0)) {
      ElMessage.error('损耗数量不能超过到货数量')
      return
    }
  }
  editSaving.value = true
  try {
    await http.put('/warehouse/batches/' + currentBatch.value.batch.id, {
      warehouseId: editForm.warehouseId,
      logisticsNo: editForm.logisticsNo,
      items: editForm.rows.map((r) => ({
        receiptItemId: r.receiptItemId,
        arrivedQty: r.arrivedQty || 0,
        damagedQty: r.damagedQty || 0
      }))
    })
    ElMessage.success('批次修改已保存')
    editVisible.value = false
    await load()
  } finally {
    editSaving.value = false
  }
}

onMounted(load)
</script>
