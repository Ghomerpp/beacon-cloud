<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>商品与货源（共 {{ total }} 个 SKU）</span>
        <div style="display: flex; gap: 8px; align-items: center">
          <el-input v-model="keyword" placeholder="搜商品名称 / SKU 编码" size="small" style="width: 220px" clearable @keyup.enter="search" @clear="search" />
          <el-button size="small" type="primary" @click="search">搜索</el-button>
          <el-button v-if="['PURCHASER', 'BOSS'].includes(auth.role)" size="small" type="warning" @click="openImageSearch">以图搜品</el-button>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" size="small" style="cursor: pointer" @row-click="handleRowClick">
      <el-table-column label="商品图" width="90">
        <template #default="{ row }">
          <el-image v-if="row.imagePath" :src="IMG(row.imagePath)" style="width: 60px; height: 60px" fit="cover" />
        </template>
      </el-table-column>
      <el-table-column prop="skuCode" label="SKU 编码" width="110" />
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">{{ row.status === 'ACTIVE' ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="商品名称" min-width="170" />
      <el-table-column label="规格" min-width="130">
        <template #default="{ row }">
          <div>{{ row.spec }}</div>
          <el-tag v-if="row.customFlag" size="small" type="warning">定制品</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="库存 / 安全库存" width="130">
        <template #default="{ row }">
          <span :style="{ color: row.availableStock < row.safetyStock ? '#f56c6c' : '#67c23a', fontWeight: 600 }">{{ row.availableStock }}</span>
          <span style="color: #909399"> / {{ row.safetyStock }}</span>
        </template>
      </el-table-column>
      <el-table-column label="店铺可卖" width="90">
        <template #default="{ row }">
          <el-tag :type="row.sellable ? 'success' : 'danger'" size="small">{{ row.sellable ? '可卖' : '缺货下架' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="参考售价" width="100">
        <template #default="{ row }">{{ MONEY(row.referencePrice) }}</template>
      </el-table-column>
      <el-table-column label="默认货源：供应商 / 采购价 / 1688 商品" min-width="280">
        <template #default="{ row }">
          <template v-if="row.defaultSource">
            <div style="font-weight: 600">{{ row.defaultSource.shopName }} <el-tag size="small" type="success" style="margin-left: 4px">{{ MONEY(row.defaultSource.purchasePrice) }}</el-tag></div>
            <div style="color: #909399; font-size: 12px">{{ row.defaultSource.offerTitle }}</div>
          </template>
          <span v-else style="color: #c0c4cc">未配置货源</span>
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

    <ImageSearchDialog v-model="searchVisible">
      <template #default="{ result, reset }">
        <el-table v-if="result" :data="result.matches" size="small" style="cursor: pointer" @row-click="(row) => pickMatch(row, reset)">
          <el-table-column label="商品图" width="80">
            <template #default="{ row }">
              <el-image v-if="row.imagePath" :src="IMG(row.imagePath)" style="width: 50px; height: 50px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column prop="skuCode" label="SKU 编码" width="100" />
          <el-table-column prop="skuName" label="商品名称" min-width="150" />
          <el-table-column label="相似度" width="80">
            <template #default="{ row }">{{ Math.round((row.score || 0) * 100) }}%</template>
          </el-table-column>
          <el-table-column label="默认货源（供应商 / 采购价）" min-width="200">
            <template #default="{ row }">
              <template v-if="row.defaultSource">
                <div style="font-weight: 600">{{ row.defaultSource.shopName }} <el-tag size="small" type="success">{{ MONEY(row.defaultSource.purchasePrice) }}</el-tag></div>
                <div style="color: #909399; font-size: 12px">{{ row.defaultSource.offerTitle }}</div>
              </template>
              <span v-else style="color: #c0c4cc">未配置货源</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button v-if="['WAREHOUSE', 'BOSS'].includes(auth.role)" type="primary" size="small" @click.stop="pickMatch(row, reset)">编辑</el-button>
              <span v-else style="color: #c0c4cc; font-size: 12px">仅查看</span>
            </template>
          </el-table-column>
        </el-table>
      </template>
    </ImageSearchDialog>

    <el-dialog v-model="dialogVisible" :title="`编辑 SKU：${form.skuCode}`" width="520px">
      <el-form label-width="90px">
        <el-form-item label="商品名称" required>
          <el-input v-model="form.name" maxlength="200" />
        </el-form-item>
        <el-form-item label="类目">
          <el-input v-model="form.category" placeholder="如：保温杯" />
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="form.spec" placeholder="如：750ml 304不锈钢" />
        </el-form-item>
        <el-form-item label="安全库存" required>
          <el-input-number v-model="form.safetyStock" :min="0" :step="1" step-strictly />
          <span style="color: #909399; margin-left: 8px">低于此值扫描预警会生成采购需求</span>
        </el-form-item>
        <el-form-item label="库存数量" required>
          <el-input-number v-model="form.availableStock" :min="0" :step="1" step-strictly />
          <span style="color: #909399; margin-left: 8px">总可用库存；修改后按差额记一条库存调整流水（记入默认仓）</span>
        </el-form-item>
        <el-form-item v-if="stockChanged" label="二级密码" required>
          <el-input v-model="form.secondaryPassword" type="password" show-password placeholder="修改库存需输入二级密码" />
          <div style="color: #e6a23c; font-size: 12px">库存已修改（{{ originalStock }} → {{ form.availableStock }}），保存时必须校验二级密码</div>
        </el-form-item>
        <el-form-item label="参考售价">
          <el-input-number v-model="form.referencePrice" :min="0" :precision="2" :step="1" />
          <span style="color: #909399; margin-left: 8px">可留空</span>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status" style="width: 160px">
            <el-option label="启用" value="ACTIVE" />
            <el-option label="停用（不参与预警扫描）" value="DISABLED" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { IMG, MONEY } from '../utils/labels'
import ImageSearchDialog from '../components/ImageSearchDialog.vue'

const auth = useAuthStore()
const route = useRoute()
const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 20
const keyword = ref('')
const dialogVisible = ref(false)
const searchVisible = ref(false)
const saving = ref(false)
const originalStock = ref(0)
const form = reactive({
  id: null, skuCode: '', name: '', category: '', spec: '', safetyStock: 0, referencePrice: null, status: 'ACTIVE',
  availableStock: 0, secondaryPassword: ''
})
const stockChanged = computed(() => Number(form.availableStock) !== Number(originalStock.value))

async function load() {
  const r = await http.get('/product/skus', {
    params: { keyword: keyword.value || undefined, page: page.value, size }
  })
  list.value = r.records || []
  total.value = r.total || 0
}

function search() {
  page.value = 1
  load()
}

function openImageSearch() {
  searchVisible.value = true
}

async function pickMatch(match, reset) {
  if (!['WAREHOUSE', 'BOSS'].includes(auth.role)) {
    ElMessage.warning('当前角色无编辑权限（仓管 / 老板可编辑）')
    return
  }
  searchVisible.value = false
  if (reset) reset()
  const r = await http.get('/product/skus', { params: { keyword: match.skuCode, page: 1, size: 5 } })
  const rec = (r.records || []).find((x) => x.id === match.skuId) || (r.records || [])[0]
  if (!rec) {
    ElMessage.error('未在商品列表中找到该 SKU')
    return
  }
  openEdit(rec)
}

function handleRowClick(row) {
  if (!['WAREHOUSE', 'BOSS'].includes(auth.role)) {
    ElMessage.warning('当前角色无编辑权限（仓管 / 老板可编辑）')
    return
  }
  openEdit(row)
}

function openEdit(row) {
  form.id = row.id
  form.skuCode = row.skuCode
  form.name = row.name
  form.category = row.category || ''
  form.spec = row.spec || ''
  form.safetyStock = row.safetyStock ?? 0
  form.referencePrice = row.referencePrice ?? null
  form.status = row.status || 'ACTIVE'
  originalStock.value = row.availableStock ?? 0
  form.availableStock = row.availableStock ?? 0
  form.secondaryPassword = ''
  dialogVisible.value = true
}

async function submitEdit() {
  if (!form.name || !form.name.trim()) {
    ElMessage.error('商品名称不能为空')
    return
  }
  if (form.safetyStock === null || form.safetyStock === undefined || form.safetyStock < 0) {
    ElMessage.error('安全库存必须是大于等于 0 的整数')
    return
  }
  if (stockChanged.value) {
    if (form.availableStock === null || form.availableStock === undefined || form.availableStock < 0) {
      ElMessage.error('库存数量必须是大于等于 0 的整数')
      return
    }
    if (!form.secondaryPassword) {
      ElMessage.error('修改库存必须输入二级密码')
      return
    }
  }
  saving.value = true
  try {
    const payload = {
      name: form.name,
      category: form.category,
      spec: form.spec,
      safetyStock: form.safetyStock,
      referencePrice: form.referencePrice === '' ? null : form.referencePrice,
      status: form.status,
      availableStock: form.availableStock
    }
    if (stockChanged.value) {
      payload.secondaryPassword = form.secondaryPassword
    }
    await http.put(`/product/skus/${form.id}`, payload)
    ElMessage.success('保存成功')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  if (route.query.keyword) {
    keyword.value = String(route.query.keyword)
  }
  load()
})
</script>
