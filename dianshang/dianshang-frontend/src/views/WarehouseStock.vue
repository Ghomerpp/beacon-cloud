<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>库存余额（可卖状态由可用库存派生：总可用 &gt; 0 即可卖）</span>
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
        <el-table-column label="操作" width="130">
          <template #default="{ row }">
            <el-button
              v-if="['WAREHOUSE', 'BOSS'].includes(auth.role) && row.available > 0"
              size="small" type="warning"
              @click="openSalesOut(row)">模拟销售出库</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="display: flex; justify-content: flex-end; margin-top: 12px">
        <el-pagination
          v-model:current-page="stockPage"
          :page-size="size"
          :total="stockTotal"
          layout="total, prev, pager, next"
          @current-change="loadStock"
        />
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header><span>库存流水</span></template>
      <el-table :data="movements" size="small">
        <el-table-column prop="createdAt" label="时间" width="170" />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="tagType(row.changeType)" size="small">{{ CHANGE_TYPE[row.changeType] || row.changeType }}</el-tag>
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
      <div style="display: flex; justify-content: flex-end; margin-top: 12px">
        <el-pagination
          v-model:current-page="movPage"
          :page-size="size"
          :total="movTotal"
          layout="total, prev, pager, next, jumper"
          @current-change="loadMovements"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" title="模拟店铺销售出库" width="460px">
      <el-form label-width="90px">
        <el-form-item label="商品">{{ current?.skuCode }} {{ current?.skuName }}</el-form-item>
        <el-form-item label="出库仓库">{{ current?.warehouseName }}（可用 {{ current?.available }}）</el-form-item>
        <el-form-item label="出库数量">
          <el-input-number v-model="quantity" :min="1" :max="current?.available || 1" />
          <span style="color: #909399; margin-left: 8px">填满 {{ current?.available }} 会把该 SKU 卖到断货</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="remark" placeholder="如：模拟跨境店铺订单出库" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="warning" :loading="submitting" @click="submitSalesOut">确认出库</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { CHANGE_TYPE } from '../utils/labels'

const auth = useAuthStore()
const stock = ref([])
const movements = ref([])
const stockPage = ref(1)
const stockTotal = ref(0)
const movPage = ref(1)
const movTotal = ref(0)
const size = 10
const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref(null)
const quantity = ref(1)
const remark = ref('')

function tagType(type) {
  if (type === 'INBOUND') return 'success'
  if (type === 'SALES_OUT') return 'warning'
  return 'info'
}

async function loadStock() {
  const r = await http.get('/warehouse/stock', { params: { page: stockPage.value, size } })
  stock.value = r.records || []
  stockTotal.value = r.total || 0
}

async function loadMovements() {
  const r = await http.get('/warehouse/movements', { params: { page: movPage.value, size } })
  movements.value = r.records || []
  movTotal.value = r.total || 0
}

async function load() {
  await Promise.all([loadStock(), loadMovements()])
}

function openSalesOut(row) {
  current.value = row
  quantity.value = 1
  remark.value = ''
  dialogVisible.value = true
}

async function submitSalesOut() {
  submitting.value = true
  try {
    await http.post('/warehouse/sales-out', {
      skuId: current.value.skuId,
      warehouseId: current.value.warehouseId,
      quantity: quantity.value,
      remark: remark.value
    })
    ElMessage.success('销售出库成功')
    dialogVisible.value = false
    await load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
