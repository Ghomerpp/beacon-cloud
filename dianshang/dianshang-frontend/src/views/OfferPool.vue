<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px">
        <span>1688 货源池（真实采集商品，共 {{ total }} 个）</span>
        <div style="display: flex; gap: 8px; align-items: center; flex-wrap: wrap">
          <el-input v-model="keyword" placeholder="按标题搜商品，如：保温杯" size="small" style="width: 200px" clearable @keyup.enter="search" />
          <el-checkbox v-model="onlyUnbound" size="small" @change="search">仅未建档</el-checkbox>
          <el-button size="small" type="primary" @click="search">搜索</el-button>
          <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role)" size="small" type="warning" @click="openImageSearch">以图搜品</el-button>
          <template v-if="['PURCHASER', 'BOSS'].includes(auth.role)">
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
          <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role) && !row.bound" type="primary" size="small" @click="createSku(row)">一键建档</el-button>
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

    <ImageSearchDialog v-model="searchVisible" @result="onSearchResult">
      <template #default="{ result, reset }">
        <el-table v-if="result" :data="matchOffers" size="small">
          <el-table-column label="主图" width="80">
            <template #default="{ row }">
              <el-image :src="row.localImage ? IMG(row.localImage) : row.mainImageUrl" style="width: 50px; height: 50px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column prop="offerId" label="1688 商品ID" width="120" />
          <el-table-column label="标题" min-width="200">
            <template #default="{ row }">
              <el-link :href="row.sourceUrl" target="_blank" type="primary">{{ row.title }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="价格" width="90">
            <template #default="{ row }">{{ MONEY(row.priceMin) }}</template>
          </el-table-column>
          <el-table-column label="供应商" min-width="140">
            <template #default="{ row }">{{ row.shopName || '-' }}</template>
          </el-table-column>
          <el-table-column label="匹配来源" width="150">
            <template #default="{ row }">
              <template v-if="row.matchType === 'AI匹配'">
                <div>{{ row.matchSkuCode }} {{ row.matchSkuName }}</div>
                <el-tag size="small" type="info">相似 {{ Math.round((row.score || 0) * 100) }}%</el-tag>
              </template>
              <el-tag v-else size="small" type="warning">{{ row.matchType }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="建档状态" width="110">
            <template #default="{ row }">
              <el-tag v-if="row.bound" type="success" size="small">已建档 {{ row.boundSkuCode }}</el-tag>
              <el-tag v-else type="warning" size="small">未建档</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="160">
            <template #default="{ row }">
              <template v-if="['PURCHASER', 'BOSS'].includes(auth.role)">
                <el-button type="primary" size="small" @click="createSkuFromSearch(row)">一键建档</el-button>
                <el-button v-if="row.bound" link type="primary" style="margin-left: 4px" @click="goSku(row)">查看 SKU</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </template>
    </ImageSearchDialog>
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { IMG, MONEY } from '../utils/labels'
import ImageSearchDialog from '../components/ImageSearchDialog.vue'

const auth = useAuthStore()
const router = useRouter()
const records = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const keyword = ref('')
const onlyUnbound = ref(false)
const batchCount = ref(50)
const batching = ref(false)
const searchVisible = ref(false)
const matchOffers = ref([])

function openImageSearch() {
  matchOffers.value = []
  searchVisible.value = true
}

async function onSearchResult(r) {
  matchOffers.value = []
  const rows = []
  const seen = new Set()
  for (const m of r.matches || []) {
    const offerId = m.defaultSource?.offerId
    if (!offerId || seen.has(offerId)) continue
    const pool = await http.get('/offer/pool', { params: { offerId, page: 1, size: 1 } })
    const offer = (pool.records || [])[0]
    if (offer) {
      seen.add(offerId)
      rows.push({ ...offer, score: m.score, matchSkuCode: m.skuCode, matchSkuName: m.skuName, matchType: 'AI匹配' })
    }
  }
  // 用 AI 识别出的商品名/关键词，在货源池里补搜相关的未建档货源（可直接一键建档）
  const kws = []
  if (r.recognizedName) kws.push(r.recognizedName)
  for (const k of r.keywords || []) {
    if (k && !kws.includes(k)) kws.push(k)
  }
  for (const kw of kws.slice(0, 3)) {
    try {
      const res = await http.get('/offer/pool', { params: { keyword: kw, onlyUnbound: true, page: 1, size: 10 } })
      for (const offer of res.records || []) {
        if (seen.has(offer.offerId)) continue
        seen.add(offer.offerId)
        rows.push({ ...offer, score: null, matchSkuCode: '', matchSkuName: '', matchType: `关键词：${kw}` })
      }
    } catch (e) {
      // 单个关键词搜索失败不影响整体结果
    }
  }
  matchOffers.value = rows
}

function goSku(row) {
  searchVisible.value = false
  router.push({ path: '/skus', query: { keyword: row.boundSkuCode } })
}

async function createSkuFromSearch(row) {
  let force = false
  if (row.bound) {
    try {
      await ElMessageBox.confirm(`该货源已建档为 ${row.boundSkuCode}。继续将为同一货源再新建一个内部 SKU（同一货源可对应多个 SKU），是否继续？`, '一键建档', { type: 'warning' })
    } catch (e) {
      return
    }
    force = true
  } else {
    try {
      await ElMessageBox.confirm(`把「${row.title.slice(0, 30)}…」建档为内部 SKU？\n将自动生成 SKU 编码、绑定供应商「${row.shopName}」为默认货源。`, '一键建档', { type: 'info' })
    } catch (e) {
      return
    }
  }
  const sku = await http.post('/offer/pool/create-sku', force ? { offerId: row.offerId, force: true } : { offerId: row.offerId })
  ElMessage.success(`已建档：${sku.skuCode} ${sku.name}`)
  row.bound = true
  row.boundSkuCode = sku.skuCode
  await load()
}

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
