<template>
  <el-dialog :model-value="modelValue" @update:model-value="$emit('update:modelValue', $event)" title="以图搜品" width="820px" @closed="reset">
    <div style="display: flex; gap: 14px; align-items: flex-end; margin-bottom: 10px">
      <div>
        <input ref="fileInput" type="file" accept="image/*" style="display: none" @change="onFile" />
        <el-button type="primary" :loading="searching" @click="fileInput.click()">选择图片并搜索</el-button>
      </div>
      <div v-if="previewUrl" style="display: flex; align-items: flex-end; gap: 8px">
        <img :src="previewUrl" alt="上传的图片" style="width: 110px; height: 110px; object-fit: cover; border-radius: 6px; border: 1px solid #dcdfe6" />
        <span style="color: #909399; font-size: 12px; padding-bottom: 4px">上传的图片</span>
      </div>
    </div>
    <slot :result="result" :loading="searching" :reset="reset" />
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import http from '../api/http'

defineProps({ modelValue: Boolean })
const emit = defineEmits(['update:modelValue', 'result'])

const fileInput = ref(null)
const searching = ref(false)
const result = ref(null)
const previewUrl = ref('')

function clearPreview() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

function reset() {
  result.value = null
  clearPreview()
}

async function onFile(e) {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  clearPreview()
  previewUrl.value = URL.createObjectURL(file)
  const fd = new FormData()
  fd.append('file', file)
  searching.value = true
  result.value = null
  try {
    const r = await http.post('/ai/search-image', fd)
    result.value = r
    emit('result', r)
  } finally {
    searching.value = false
  }
}
</script>
