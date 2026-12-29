<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>到货批次（分批到货 → 质检 → 入库）</span>
        <div>
          <el-button v-if="auth.role === 'WAREHOUSE'" type="primary" @click="openCreate">登记到货批次</el-button>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column label="批次号" width="200">
        <template #default="{ row }">
          <el-link type="primary" @click="$router.push('/warehouse/batches/' + row.batch.id)">{{ row.batch.batchNo }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="poNo" label="采购单号" width="190" />
      <el-table-column prop="shopName" label="供应商" min-width="150" />
      <el-table-column prop="warehouseName" label="收货仓库" width="140" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="BATCH_STATUS[row.batch.status]?.type" size="small">{{ BATCH_STATUS[row.batch.status]?.text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="明细（到货 / 合格 / 破损）" min-width="220">
        <template #default="{ row }">
          <span v-for="it in row.items" :key="it.id" style="margin-right: 10px">{{ it.skuName }}: {{ it.arrivedQty }} / {{ it.qualifiedQty }} / {{ it.damagedQty }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="batch.arrivedAt" label="到货时间" width="170" />
    </el-table>

    <el-dialog v-model="dialogVisible" title="登记到货批次" width="620px">
      <el-form label-width="100px">
        <el-form-item label="采购单">
          <el-select v-model="form.poId" placeholder="选择已支付/部分到货的采购单" style="width: 100%" @change="onPoChange">
            <el-option v-for="po in payableOrders" :key="po.order.id" :value="po.order.id"
              :label="`${po.order.poNo}｜${po.shopName}｜${PO_STATUS[po.order.status]?.text}`" />
          </el-select>
        </el-form-item>
        <el-form-item label="收货仓库">
          <el-select v-model="form.warehouseId" placeholder="选择仓库" style="width: 100%">
            <el-option v-for="w in warehouses" :key="w.id" :value="w.id" :label="w.name" />
          </el-select>
        </el-form-item>
        <el-form-item label="物流单号">
          <el-input v-model="form.logisticsNo" placeholder="选填，模拟物流单号" />
        </el-form-item>
        <template v-if="selectedOrder">
          <el-form-item label="到货明细">
            <el-table :data="arrivals" size="small" border style="width: 100%">
              <el-table-column label="商品">
                <template #default="{ row }">{{ row.skuName }}</template>
              </el-table-column>
              <el-table-column label="采购数" width="70">
                <template #default="{ row }">{{ row.quantity }}</template>
              </el-table-column>
              <el-table-column label="已到" width="70">
                <template #default="{ row }">{{ row.receivedQty }}</template>
              </el-table-column>
              <el-table-column label="本批到货数" width="150">
                <template #default="{ row }">
                  <el-input-number v-model="row.arrivedQty" :min="0" :max="row.quantity - row.receivedQty" size="small" style="width: 120px" />
                </template>
              </el-table-column>
            </el-table>
            <div style="color: #909399; font-size: 12px; margin-top: 6px">只填 0 以上的行才会登记到本批次（支持分批到货，本批到货数不能超过剩余未到数）</div>
          </el-form-item>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="!form.poId || !form.warehouseId" @click="submit">登记到货</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { BATCH_STATUS, PO_STATUS } from '../utils/labels'

const auth = useAuthStore()
const router = useRouter()
const list = ref([])
const warehouses = ref([])
const allOrders = ref([])
const dialogVisible = ref(false)
const submitting = ref(false)
const form = reactive({ poId: null, warehouseId: null, logisticsNo: '' })
const arrivals = ref([])

const payableOrders = computed(() => allOrders.value.filter((po) => ['PAID', 'PARTIAL'].includes(po.order.status)))
const selectedOrder = computed(() => allOrders.value.find((po) => po.order.id === form.poId))

async function load() {
  list.value = await http.get('/warehouse/batches')
}

async function openCreate() {
  form.poId = null
  form.warehouseId = null
  form.logisticsNo = ''
  arrivals.value = []
  ;[warehouses.value, allOrders.value] = await Promise.all([
    http.get('/warehouse/warehouses'),
    http.get('/purchase/orders')
  ])
  if (warehouses.value.length > 0) {
    form.warehouseId = warehouses.value[0].id
  }
  dialogVisible.value = true
}

function onPoChange() {
  const po = selectedOrder.value
  arrivals.value = (po?.items || []).map((it) => ({
    poItemId: it.id,
    skuName: `${it.skuCode} ${it.skuName}`,
    quantity: it.quantity,
    receivedQty: it.receivedQty,
    arrivedQty: 0
  }))
}

async function submit() {
  const items = arrivals.value.filter((a) => a.arrivedQty > 0).map((a) => ({ poItemId: a.poItemId, arrivedQty: a.arrivedQty }))
  if (items.length === 0) {
    ElMessage.warning('请填写至少一行到货数量')
    return
  }
  submitting.value = true
  try {
    const detail = await http.post('/warehouse/batches', { ...form, items })
    dialogVisible.value = false
    ElMessage.success('到货批次已登记：' + detail.batch.batchNo)
    router.push('/warehouse/batches/' + detail.batch.id)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
