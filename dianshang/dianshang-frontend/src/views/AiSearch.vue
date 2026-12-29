<template>
  <div>
    <el-card shadow="never" style="margin-bottom: 12px">
      <template #header>
        <div style="display: flex; justify-content: space-between; align-items: center">
          <span>以图搜品：上传商品图片，识别是哪个 SKU、该找哪家供应商采购</span>
          <el-button size="small" :loading="indexing" @click="rebuildIndex">重建图片索引</el-button>
        </div>
      </template>
      <div style="display: flex; gap: 16px; align-items: center">
        <input ref="fileInput" type="file" accept="image/*" style="display: none" @change="onFileChange" />
        <el-button type="primary" :loading="searching" @click="fileInput.click()">选择图片并搜索</el-button>
        <span style="color: #909399; font-size: 13px">支持 jpg/png，例如员工手机拍的商品照片（演示图片: data/images/staff/674035283676_query.jpg）</span>
      </div>
    </el-card>

    <template v-if="result">
      <el-card shadow="never" style="margin-bottom: 12px">
        <template #header><span>AI 识别结果</span></template>
        <div style="display: flex; gap: 16px">
          <el-image v-if="result.uploadedImagePath" :src="IMG(result.uploadedImagePath)" style="width: 140px; height: 140px" fit="cover" />
          <div>
            <div style="font-size: 16px; font-weight: 600; margin-bottom: 6px">{{ result.recognizedName }}</div>
            <div style="color: #606266; margin-bottom: 8px">{{ result.recognizedDescription }}</div>
            <el-tag v-for="k in result.keywords" :key="k" size="small" style="margin-right: 6px">{{ k }}</el-tag>
          </div>
        </div>
      </el-card>

      <el-card shadow="never">
        <template #header><span>匹配到的 SKU 与采购货源（Top {{ result.matches.length }}）</span></template>
        <el-table :data="result.matches" empty-text="没有匹配到 SKU">
          <el-table-column label="商品图" width="110">
            <template #default="{ row }">
              <el-image :src="IMG(row.imagePath)" style="width: 72px; height: 72px" fit="cover" />
            </template>
          </el-table-column>
          <el-table-column label="商品" min-width="200">
            <template #default="{ row }">
              <div style="font-weight: 600">{{ row.skuCode }} {{ row.skuName }}</div>
              <div style="color: #909399; font-size: 12px">{{ row.spec }} / {{ row.unit }}</div>
            </template>
          </el-table-column>
          <el-table-column label="相似度" width="160">
            <template #default="{ row }">
              <el-progress :percentage="Math.round(row.score * 100)" :stroke-width="10" />
            </template>
          </el-table-column>
          <el-table-column label="默认采购货源（供应商 / 1688 商品 / 单价）" min-width="320">
            <template #default="{ row }">
              <template v-if="row.defaultSource">
                <div style="font-weight: 600">{{ row.defaultSource.shopName }}</div>
                <div style="color: #909399; font-size: 12px; margin: 2px 0">{{ row.defaultSource.offerTitle }}</div>
                <el-tag type="success" size="small">采购价 {{ MONEY(row.defaultSource.purchasePrice) }}</el-tag>
                <span style="color: #909399; font-size: 12px; margin-left: 8px">offer {{ row.defaultSource.offerId }}</span>
              </template>
              <span v-else style="color: #c0c4cc">未配置货源</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { IMG, MONEY } from '../utils/labels'

const fileInput = ref(null)
const searching = ref(false)
const indexing = ref(false)
const result = ref(null)

async function onFileChange(e) {
  const file = e.target.files[0]
  e.target.value = ''
  if (!file) return
  searching.value = true
  try {
    const form = new FormData()
    form.append('file', file)
    result.value = await http.post('/ai/search-image', form, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  } finally {
    searching.value = false
  }
}

async function rebuildIndex() {
  indexing.value = true
  try {
    const r = await http.post('/ai/index-images')
    ElMessage.success(`索引构建完成：共 ${r.total} 张，新建 ${r.indexed}，跳过 ${r.skipped}，失败 ${r.failed}`)
  } finally {
    indexing.value = false
  }
}
</script>
