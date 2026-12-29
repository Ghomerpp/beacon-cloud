<template>
  <el-card shadow="never">
    <template #header>
      <div style="display: flex; justify-content: space-between; align-items: center">
        <span>商品与货源（{{ list.length }} 个 SKU）</span>
        <el-button size="small" @click="load">刷新</el-button>
      </div>
    </template>
    <el-table :data="list" size="small">
      <el-table-column label="商品图" width="90">
        <template #default="{ row }">
          <el-image v-if="row.imagePath" :src="IMG(row.imagePath)" style="width: 60px; height: 60px" fit="cover" />
        </template>
      </el-table-column>
      <el-table-column prop="skuCode" label="SKU 编码" width="110" />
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
  </el-card>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'
import { IMG, MONEY } from '../utils/labels'

const list = ref([])

async function load() {
  list.value = await http.get('/product/skus')
}

onMounted(load)
</script>
