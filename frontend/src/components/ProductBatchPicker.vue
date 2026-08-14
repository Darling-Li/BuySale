<template>
  <RecordDialog :title="title" :subtitle="subtitle" eyebrow="货品库" folio="选" @close="emit('close')">
    <section class="product-picker" :aria-label="title">
      <div class="product-picker-toolbar">
        <UiField label="货品大类">
          <select v-model="typeFilter">
            <option value="">全部{{ scopeLabel }}品类</option>
            <option v-for="item in productTypes" :key="item.value" :value="item.value">{{ item.label }}</option>
          </select>
        </UiField>
        <UiField label="搜索货品" wide>
          <input v-model.trim="keyword" placeholder="输入货品名称" />
        </UiField>
        <div class="product-picker-count"><span>本页 {{ visibleProducts.length }} 项</span><strong>已选 {{ selectedIds.length }} 项</strong></div>
      </div>

      <ResultMessage v-if="error" :error="true">{{ error }}</ResultMessage>
      <div class="product-picker-table-wrap">
        <table class="product-picker-table">
          <thead><tr><th class="product-picker-check"><input type="checkbox" :checked="allVisibleSelected" :disabled="!selectableVisibleProducts.length" aria-label="全选当前货品" @change="toggleVisible($event.target.checked)" /></th><th>大类</th><th>货品名称</th><th>状态</th></tr></thead>
          <tbody>
            <tr v-if="loading"><td colspan="4" class="empty-row">正在读取货品管理数据…</td></tr>
            <tr v-else-if="!visibleProducts.length"><td colspan="4" class="empty-row">没有符合条件的{{ scopeLabel }}货品</td></tr>
            <tr v-for="item in visibleProducts" v-else :key="item.id" :class="{ 'product-picker-row-disabled': isUnavailable(item) }">
              <td class="product-picker-check"><input v-model="selectedIds" type="checkbox" :value="item.id" :disabled="isUnavailable(item)" :aria-label="`选择${item.name}`" /></td>
              <td><UiTag>{{ item.productTypeLabel }}</UiTag></td>
              <td><strong class="product-picker-name">{{ item.name }}</strong></td>
              <td><span v-if="isExisting(item)" class="product-picker-status existing">已在单据</span><span v-else-if="!item.enabled" class="product-picker-status disabled">已停用</span><span v-else class="product-picker-status">{{ item.statusText || '可添加' }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>

      <div class="product-picker-selection">
        <div><span>待加入{{ documentLabel }}</span><strong>{{ selectedProducts.length ? selectedProducts.map((item) => item.name).join('、') : '尚未选择货品' }}</strong></div>
        <button v-if="selectedIds.length" type="button" @click="selectedIds = []">清空选择</button>
      </div>
      <div class="product-picker-actions">
        <UiButton @click="emit('close')">取消</UiButton>
        <UiButton variant="primary" :disabled="!selectedProducts.length" @click="confirmSelection">确定添加 {{ selectedProducts.length ? `(${selectedProducts.length})` : '' }}</UiButton>
      </div>
    </section>
  </RecordDialog>
</template>

<script setup>
import { computed, ref } from 'vue'

const props = defineProps({
  title: { type: String, default: '批量选择采购货品' },
  subtitle: { type: String, default: '从货品管理中勾选，可一次加入多项采购货品' },
  scopeLabel: { type: String, default: '采购' },
  documentLabel: { type: String, default: '采购单' },
  products: { type: Array, default: () => [] },
  productTypes: { type: Array, default: () => [] },
  existingKeys: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  error: { type: String, default: '' },
  excludeOther: { type: Boolean, default: true }
})
const emit = defineEmits(['close', 'confirm'])
const typeFilter = ref('')
const keyword = ref('')
const selectedIds = ref([])
const existingKeySet = computed(() => new Set(props.existingKeys))
const visibleProducts = computed(() => props.products.filter((item) => (!props.excludeOther || item.productType !== 'OTHER') && (!typeFilter.value || item.productType === typeFilter.value) && (!keyword.value || item.name.toLowerCase().includes(keyword.value.toLowerCase()))))
const selectableVisibleProducts = computed(() => visibleProducts.value.filter((item) => !isUnavailable(item)))
const selectedProducts = computed(() => props.products.filter((item) => selectedIds.value.includes(item.id) && !isUnavailable(item)))
const allVisibleSelected = computed(() => selectableVisibleProducts.value.length > 0 && selectableVisibleProducts.value.every((item) => selectedIds.value.includes(item.id)))

function productKey(item) { return `${item.productType}:${item.name}` }
function isExisting(item) { return existingKeySet.value.has(productKey(item)) }
function isUnavailable(item) { return !item.enabled || isExisting(item) }
function toggleVisible(checked) {
  const visibleIds = selectableVisibleProducts.value.map((item) => item.id)
  selectedIds.value = checked ? [...new Set([...selectedIds.value, ...visibleIds])] : selectedIds.value.filter((id) => !visibleIds.includes(id))
}
function confirmSelection() { emit('confirm', selectedProducts.value) }
</script>
