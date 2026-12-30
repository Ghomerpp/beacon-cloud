<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px">
        <span>1688 货源池（真实采集商品，共 {{ total }} 个）</span>
        <div style="display: flex; gap: 8px; align-items: center; flex-wrap: wrap">
          <el-input v-model="keyword" placeholder="按标题搜商品，如：保温杯" size="small" style="width: 200px" clearable @keyup.enter="search" />
          <el-checkbox v-model="onlyUnbound" size="small" @change="search">仅未建档</el-checkbox>
          <el-button size="small" type="primary" @click="search">搜索</el-button>
          <template v-if="auth.role === 'PURCHASER'">
            <el-input-number v-model="batchCount" :min="1" :max="200" size="small" style="width: 110px" />
            <el-button size="small" type="warning" :loading="batching" @click="batchCreate">批量建档为 SKU</el-button>
          </template>
        </div>
      </div>
    </template>
    <el-table :data="records" size="small">
      <el-table-column label="主图" width="86">
        <template #default="{ row }">
          <el-image :src="row.localImage ? IMG(row.localImage) : row.mainImageUrl" style="width: 60px; height: 60px" fit="cover" />
        </template>
      </el-table-column>
      <el-table-column prop="offerId" label="1688 商品ID" width="130" />
      <el-table-column label="标题" min-width="240">
        <template #default="{ row }">
          <el-link :href="row.sourceUrl" target="_blank" type="primary">{{ row.title }}</el-link>
        </template>
      </el-table-column>
      <el-table-column label="价格" width="110">
        <template #default="{ row }">{{ MONEY(row.priceMin) }}<span v-if="row.priceMax && row.priceMax !== row.priceMin">~{{ MONEY(row.priceMax) }}</span></template>
      </el-table-column>
      <el-table-column label="起订" width="70">
        <template #default="{ row }">{{ row.moq ?? '-' }}{{ row.unit || '' }}</template>
      </el-table-column>
      <el-table-column label="类目" width="90">
        <template #default="{ row }"><el-tag size="small" type="info">{{ row.category || '-' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="供应商（1688 店铺）" min-width="200">
        <template #default="{ row }">
          <div style="font-weight: 600">{{ row.shopName || '-' }}</div>
          <div style="color: #909399; font-size: 12px">{{ row.companyName || '' }} {{ row.location || '' }}</div>
        </template>
      </el-table-column>
      <el-table-column label="建档状态" width="110">
        <template #default="{ row }">
          <el-tag v-if="row.bound" type="success" size="small">已建档 {{ row.boundSkuCode }}</el-tag>
          <el-tag v-else type="warning" size="small">未建档</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-button v-if="auth.role === 'PURCHASER' && !row.bound" type="primary" size="small" @click="createSku(row)">一键建档</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div style="display: flex; justify-content: flex-end; margin-top: 12px">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="load"
      />
    </div>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { IMG, MONEY } from '../utils/labels'

const auth = useAuthStore()
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const keyword = ref('')
const onlyUnbound = ref(false)
const batchCount = ref(50)
const batching = ref(false)

async function load() {
  const r = await http.get('/offer/pool', {
    params: { keyword: keyword.value || undefined, onlyUnbound: onlyUnbound.value, page: page.value, size }
  })
  records.value = r.records || []
  total.value = r.total || 0
}

function search() {
  page.value = 1
  load()
}

async function createSku(row) {
  try {
    await ElMessageBox.confirm(`把「${row.title.slice(0, 30)}…」建档为内部 SKU？\n将自动生成 SKU 编码、绑定供应商「${row.shopName}」为默认货源。`, '一键建档', { type: 'info' })
  } catch (e) {
    return
  }
  const sku = await http.post('/offer/pool/create-sku', { offerId: row.offerId })
  ElMessage.success(`已建档：${sku.skuCode} ${sku.name}`)
  await load()
}

async function batchCreate() {
  try {
    await ElMessageBox.confirm(`最多把 ${batchCount.value} 个未建档的 1688 商品批量建档为 SKU（名称取 1688 标题、绑定货源、默认安全库存 0 不触发预警），继续？`, '批量建档', { type: 'warning' })
  } catch (e) {
    return
  }
  batching.value = true
  try {
    const r = await http.post('/offer/pool/batch-create', { count: batchCount.value })
    ElMessage.success(`批量建档完成：成功 ${r.created} 个${r.failed > 0 ? '，失败 ' + r.failed + ' 个' : ''}`)
    await load()
  } finally {
    batching.value = false
  }
}

onMounted(load)
</script>
