<template>
  <section class="page-stack">
    <div v-if="!auth.isAdmin" class="readonly-note">普通角色仅可查询货品。</div>
    <UiToolbar>
      <UiField label="大类"><select v-model="filters.productType" @change="loadProducts"><option value="">全部大类</option><option v-for="item in reference.productTypes" :key="item.value" :value="item.value">{{ item.label }}</option></select></UiField>
      <UiButton v-if="auth.isAdmin" variant="primary" @click="openCreate"><Plus :size="17" />新增货品</UiButton>
      <UiButton v-if="auth.isAdmin" variant="warning" :disabled="!selectedIds.length" @click="deleteDialogOpen = true"><Trash2 :size="17" />批量删除</UiButton>
      <ResultMessage :error="!!error">{{ error || message }}</ResultMessage>
    </UiToolbar>
    <ConfirmDialog :open="deleteDialogOpen" :loading="deleting" title="确认删除货品？" :description="`将删除选中的 ${selectedIds.length} 条货品资料；已生成单据不会受影响。`" @cancel="deleteDialogOpen = false" @confirm="deleteSelected" />
    <UiPanel v-if="auth.isAdmin && formVisible" as="form" class="form-panel" :title="editingId ? '编辑货品' : '新增货品'" tag="货品库" tag-variant="blue" @submit.prevent="submit">
      <div class="form-grid"><UiField label="货品大类"><select v-model="form.productType" required><option value="" disabled>请选择大类</option><option v-for="item in reference.productTypes" :key="item.value" :value="item.value">{{ item.label }}</option></select></UiField><UiField label="货品名称" wide><input v-model.trim="form.name" required placeholder="如：杂交稻种、复合肥、过磅费" /></UiField><UiField label="状态"><select v-model="form.enabled"><option :value="true">启用</option><option :value="false">禁用</option></select></UiField></div>
      <div class="actions"><UiButton variant="primary" type="submit" :disabled="saving"><Save :size="17" />{{ editingId ? '保存修改' : '保存货品' }}</UiButton><UiButton @click="closeForm"><RotateCcw :size="17" />取消</UiButton></div>
    </UiPanel>
    <DataTable title="货品库" :tag="`${products.length} 个`" min-width="820px">
      <thead><tr><th v-if="auth.isAdmin"><input type="checkbox" :checked="allSelected" @change="toggleAll($event.target.checked)" /></th><th>大类</th><th>货品名称</th><th>状态</th><th>更新时间</th><th v-if="auth.isAdmin">操作</th></tr></thead>
      <tbody><tr v-if="!products.length"><td class="empty-row" :colspan="auth.isAdmin ? 6 : 5">暂无货品</td></tr><tr v-for="item in products" :key="item.id"><td v-if="auth.isAdmin"><input v-model="selectedIds" type="checkbox" :value="item.id" /></td><td><UiTag :variant="item.productType === 'OTHER' ? 'amber' : ''">{{ item.productTypeLabel }}</UiTag></td><td>{{ item.name }}</td><td><UiTag :variant="item.enabled ? '' : 'red'">{{ item.enabled ? '启用' : '禁用' }}</UiTag></td><td>{{ dateTime(item.updatedAt) }}</td><td v-if="auth.isAdmin"><UiButton variant="ghost" @click="edit(item)"><Pencil :size="16" />编辑</UiButton></td></tr></tbody>
    </DataTable>
  </section>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Pencil, Plus, RotateCcw, Save, Trash2 } from 'lucide-vue-next'
import { tradeApi } from '../api/trade'
import { useAuthStore } from '../stores/auth'
import { useReferenceStore } from '../stores/reference'
import { dateTime, extractError } from '../utils/format'

const auth = useAuthStore()
const reference = useReferenceStore()
const products = ref([])
const selectedIds = ref([])
const filters = ref({ productType: '' })
const formVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const deleting = ref(false)
const deleteDialogOpen = ref(false)
const message = ref('')
const error = ref('')
const form = ref(defaultForm())
const allSelected = computed(() => products.value.length > 0 && selectedIds.value.length === products.value.length)
function defaultForm() { return { productType: '', name: '', enabled: true } }
async function loadProducts() { products.value = await tradeApi.products(filters.value.productType ? filters.value : {}) }
function openCreate() { editingId.value = null; form.value = defaultForm(); formVisible.value = true; error.value = ''; message.value = '' }
function edit(item) { editingId.value = item.id; form.value = { productType: item.productType, name: item.name, enabled: item.enabled }; formVisible.value = true; error.value = ''; message.value = '' }
function closeForm() { formVisible.value = false; editingId.value = null }
async function submit() { saving.value = true; error.value = ''; message.value = ''; try { if (editingId.value) await tradeApi.updateProduct(editingId.value, form.value); else await tradeApi.createProduct(form.value); await Promise.all([loadProducts(), reference.loadProducts()]); closeForm(); message.value = '货品已保存' } catch (err) { error.value = extractError(err) } finally { saving.value = false } }
function toggleAll(checked) { selectedIds.value = checked ? products.value.map((item) => item.id) : [] }
async function deleteSelected() { if (!selectedIds.value.length) { deleteDialogOpen.value = false; return }; deleting.value = true; error.value = ''; message.value = ''; try { await tradeApi.deleteProducts(selectedIds.value); selectedIds.value = []; await Promise.all([loadProducts(), reference.loadProducts()]); deleteDialogOpen.value = false; message.value = '已删除货品' } catch (err) { error.value = extractError(err) } finally { deleting.value = false } }
onMounted(async () => { try { await reference.loadAll(); await loadProducts() } catch (err) { error.value = extractError(err) } })
</script>
