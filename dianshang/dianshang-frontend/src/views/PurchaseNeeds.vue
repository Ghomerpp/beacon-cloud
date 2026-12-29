<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>断货/低库存预警与采购需求</span>
        <div>
          <el-button v-if="auth.role === 'PURCHASER'" type="warning" :loading="scanning" @click="scan">扫描断货/低库存生成需求</el-button>
          <el-button size="small" @click="load">刷新</el-button>
        </div>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column prop="needNo" label="需求单号" width="190" />
      <el-table-column label="商品" min-width="170">
        <template #default="{ row }">
          <div style="font-weight: 600">{{ row.skuCode }} {{ row.skuName }}</div>
        </template>
      </el-table-column>
      <el-table-column label="触发原因" width="90">
        <template #default="{ row }">
          <el-tag :type="NEED_REASON[row.reason]?.type" size="small">{{ NEED_REASON[row.reason]?.text || row.reason }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="当前库存 / 安全库存" width="140">
        <template #default="{ row }">{{ row.currentStock }} / {{ row.safetyStock }}</template>
      </el-table-column>
      <el-table-column prop="suggestQty" label="建议采购量" width="90" />
      <el-table-column label="默认货源" min-width="230">
        <template #default="{ row }">
          <template v-if="row.defaultSource">
            <div style="font-weight: 600">{{ row.defaultSource.shopName }}</div>
            <div style="color: #909399; font-size: 12px">{{ row.defaultSource.offerTitle }}</div>
            <el-tag size="small" type="success">单价 {{ MONEY(row.defaultSource.purchasePrice) }}</el-tag>
          </template>
          <span v-else style="color: #c0c4cc">未配置货源</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="105">
        <template #default="{ row }">
          <el-tag :type="NEED_STATUS[row.status]?.type" size="small">{{ NEED_STATUS[row.status]?.text }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="auth.role === 'PURCHASER' && row.status === 'OPEN' && row.defaultSource"
            type="primary" size="small"
            @click="openCreate(row)">发起采购</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="生成采购单" width="480px">
      <el-form label-width="90px">
        <el-form-item label="商品">{{ current?.skuCode }} {{ current?.skuName }}</el-form-item>
        <el-form-item label="供应商">{{ current?.defaultSource?.shopName }}</el-form-item>
        <el-form-item label="1688 商品">{{ current?.defaultSource?.offerTitle }}</el-form-item>
        <el-form-item label="采购数量">
          <el-input-number v-model="form.quantity" :min="1" :step="10" />
          <span style="color: #909399; margin-left: 8px">单价 {{ MONEY(current?.defaultSource?.purchasePrice) }}，合计 {{ MONEY((current?.defaultSource?.purchasePrice || 0) * form.quantity) }}</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">创建采购单</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useAuthStore } from '../stores/auth'
import { MONEY, NEED_REASON, NEED_STATUS } from '../utils/labels'

const auth = useAuthStore()
const router = useRouter()
const list = ref([])
const scanning = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const current = ref(null)
const form = reactive({ quantity: 10, remark: '' })

async function load() {
  list.value = await http.get('/purchase/needs')
}

async function scan() {
  scanning.value = true
  try {
    const n = await http.post('/purchase/needs/scan')
    ElMessage.success(n > 0 ? `新生成 ${n} 条采购需求` : '没有新的断货/低库存商品')
    await load()
  } finally {
    scanning.value = false
  }
}

function openCreate(row) {
  current.value = row
  form.quantity = row.suggestQty || 1
  form.remark = ''
  dialogVisible.value = true
}

async function submit() {
  submitting.value = true
  try {
    const detail = await http.post('/purchase/orders', {
      supplierId: current.value.defaultSource.supplierId,
      needId: current.value.id,
      items: [{ skuId: current.value.skuId, quantity: form.quantity }],
      remark: form.remark
    })
    dialogVisible.value = false
    ElMessage.success('采购单已创建：' + detail.order.poNo)
    router.push('/purchase/orders/' + detail.order.id)
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>
