<template>
  <section class="page-stack">
    <div v-if="!auth.isAdmin" class="readonly-note">普通角色仅可查询客户资料。</div>

    <UiToolbar>
      <UiButton v-if="auth.isAdmin" variant="primary" @click="openCreate">
        <Plus :size="17" />
        新增客户
      </UiButton>
      <UiButton v-if="auth.isAdmin" variant="warning" :disabled="selectedIds.length === 0" @click="deleteDialogOpen = true">
        <Trash2 :size="17" />
        批量删除
      </UiButton>
      <ResultMessage :error="!!error">{{ error || message }}</ResultMessage>
    </UiToolbar>

    <ConfirmDialog
      :open="deleteDialogOpen"
      :loading="deleting"
      title="确认删除客户？"
      :description="`将删除选中的 ${selectedIds.length} 条客户资料；已生成的单据不会受影响。`"
      @cancel="deleteDialogOpen = false"
      @confirm="deleteSelected"
    />

    <UiPanel v-if="auth.isAdmin && formVisible" as="form" class="form-panel" :title="editingId ? '编辑客户' : '新增客户'" tag="客户资料" tag-variant="blue" @submit.prevent="submit">
      <div class="form-grid">
        <UiField label="客户类型">
          <select v-model="form.customerType" required><option value="COMPANY">企业</option><option value="PERSONAL">个人</option></select>
        </UiField>
        <UiField :label="form.customerType === 'COMPANY' ? '企业名称' : '客户姓名'" wide>
          <input v-model.trim="form.companyName" required :placeholder="form.customerType === 'COMPANY' ? '如：丰收粮食有限公司' : '请输入客户姓名'" />
        </UiField>
        <UiField label="联系人">
          <input v-model.trim="form.contactName" required placeholder="联系人姓名（必填）" />
        </UiField>
        <UiField label="手机号">
          <input v-model.trim="form.contactPhone" required inputmode="tel" placeholder="手机号全系统唯一" />
        </UiField>
        <UiField label="地址" full>
          <input v-model.trim="form.address" placeholder="联系地址（选填）" />
        </UiField>
      </div>
      <div class="actions">
        <UiButton variant="primary" type="submit" :disabled="saving">
          <Save :size="17" />
          {{ editingId ? '保存修改' : '保存客户' }}
        </UiButton>
        <UiButton @click="closeForm">
          <RotateCcw :size="17" />
          取消
        </UiButton>
      </div>
    </UiPanel>

    <DataTable title="客户资料" :tag="`${companies.length} 个`" min-width="980px">
      <thead>
        <tr>
          <th v-if="auth.isAdmin"><input type="checkbox" :checked="allSelected" @change="toggleAll($event.target.checked)" /></th>
          <th>类型</th>
          <th>客户名称</th>
          <th>联系人</th>
          <th>手机号</th>
          <th>地址</th>
          <th>更新时间</th>
          <th v-if="auth.isAdmin">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-if="companies.length === 0">
          <td class="empty-row" :colspan="auth.isAdmin ? 8 : 7">暂无客户资料</td>
        </tr>
        <tr v-for="item in companies" :key="item.id">
          <td v-if="auth.isAdmin"><input v-model="selectedIds" type="checkbox" :value="item.id" /></td>
          <td><UiTag :variant="item.customerType === 'COMPANY' ? 'blue' : ''">{{ item.customerType === 'COMPANY' ? '企业' : '个人' }}</UiTag></td>
          <td>{{ item.companyName }}</td>
          <td>{{ item.contactName || '-' }}</td>
          <td>{{ item.contactPhone || '-' }}</td>
          <td>{{ item.address || '-' }}</td>
          <td>{{ dateTime(item.updatedAt) }}</td>
          <td v-if="auth.isAdmin">
            <UiButton variant="ghost" @click="edit(item)">
              <Pencil :size="16" />
              编辑
            </UiButton>
          </td>
        </tr>
      </tbody>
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
const companies = ref([])
const selectedIds = ref([])
const formVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const deleting = ref(false)
const deleteDialogOpen = ref(false)
const message = ref('')
const error = ref('')
const form = ref(defaultForm())
const allSelected = computed(() => companies.value.length > 0 && selectedIds.value.length === companies.value.length)

function defaultForm() {
  return { customerType: 'COMPANY', companyName: '', contactName: '', contactPhone: '', address: '' }
}

async function loadCompanies() {
  companies.value = await tradeApi.customerCompanies()
}

function openCreate() {
  editingId.value = null
  form.value = defaultForm()
  formVisible.value = true
  message.value = ''
  error.value = ''
}

function edit(item) {
  editingId.value = item.id
  form.value = {
    customerType: item.customerType || 'COMPANY',
    companyName: item.companyName || '',
    contactName: item.contactName || '',
    contactPhone: item.contactPhone || '',
    address: item.address || ''
  }
  formVisible.value = true
  message.value = ''
  error.value = ''
}

function closeForm() {
  formVisible.value = false
  editingId.value = null
}

async function submit() {
  saving.value = true
  error.value = ''
  message.value = ''
  try {
    if (editingId.value) {
      await tradeApi.updateCustomerCompany(editingId.value, form.value)
    } else {
      await tradeApi.createCustomerCompany(form.value)
    }
    await Promise.all([loadCompanies(), reference.loadCustomerCompanies()])
    closeForm()
    message.value = '客户资料已保存'
  } catch (err) {
    error.value = extractError(err)
  } finally {
    saving.value = false
  }
}

function toggleAll(checked) {
  selectedIds.value = checked ? companies.value.map((item) => item.id) : []
}

async function deleteSelected() {
  if (!selectedIds.value.length) {
    deleteDialogOpen.value = false
    return
  }
  deleting.value = true
  error.value = ''
  message.value = ''
  try {
    await tradeApi.deleteCustomerCompanies(selectedIds.value)
    await Promise.all([loadCompanies(), reference.loadCustomerCompanies()])
    selectedIds.value = []
    deleteDialogOpen.value = false
    message.value = '已删除客户资料'
  } catch (err) {
    error.value = extractError(err)
  } finally {
    deleting.value = false
  }
}

onMounted(async () => {
  try {
    await loadCompanies()
  } catch (err) {
    error.value = extractError(err)
  }
})
</script>
