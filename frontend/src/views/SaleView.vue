<template>
  <section class="page-stack record-workbench">
    <div v-if="!auth.isAdmin" class="readonly-note">普通角色仅可查询销售记录。</div>
    <UiToolbar>
      <div class="record-toolbar-intro"><strong>销售账本</strong><span>双击任意单据查看出库与结算详情</span></div>
      <UiField label="商品类型"><select v-model="filters.productType"><option value="">全部品类</option><option v-for="item in reference.productTypes" :key="item.value" :value="item.value">{{ item.label }}</option></select></UiField>
      <UiField label="仓库"><select v-model="filters.warehouseId"><option value="">全部仓库</option><option v-for="item in reference.warehouses" :key="item.id" :value="item.id">{{ item.name }}</option></select></UiField>
      <UiField label="关键词"><input v-model.trim="filters.keyword" placeholder="商品、姓名、电话" @keyup.enter="loadSales" /></UiField>
      <UiButton @click="loadSales"><Search :size="17" />查询</UiButton>
      <UiButton v-if="auth.isAdmin" variant="primary" @click="openCreate"><Plus :size="17" />新增销售</UiButton>
      <ResultMessage :error="!!listError">{{ listError || pageMessage }}</ResultMessage>
    </UiToolbar>

    <DataTable title="销售记录" :tag="`${records.length} 张单据`" min-width="1400px">
      <thead><tr><th>单号</th><th>日期</th><th>仓库</th><th>客户类型</th><th>客户</th><th>电话</th><th>货品摘要</th><th>销售金额</th><th>已结算</th><th>未结算</th><th>状态</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-if="records.length === 0"><td class="empty-row" colspan="12">暂无销售记录，可点击“新增销售”建立第一张出库单。</td></tr>
        <tr v-for="item in records" :key="item.id" class="record-row" tabindex="0" @dblclick="openDetails(item)" @keydown.enter.self="openDetails(item)">
          <td>#{{ item.id }}</td><td>{{ item.soldAt }}</td><td>{{ item.warehouseName }}</td><td><UiTag :variant="item.buyerType === 'COMPANY' ? 'blue' : ''">{{ item.buyerType === 'COMPANY' ? '公司' : '个人' }}</UiTag></td><td>{{ item.buyerName }}</td><td>{{ item.buyerPhone || '-' }}</td><td>{{ itemSummary(item.items) }}</td><td>¥{{ money(item.totalAmount) }}</td><td>¥{{ money(item.settledAmount) }}</td><td>¥{{ money(item.unsettledAmount) }}</td><td><UiTag :variant="settlementStatusVariant(item.settlementStatus)">{{ item.settlementStatusLabel }}</UiTag></td>
          <td><div class="record-actions"><UiButton variant="ghost" @click.stop="openDetails(item)">查看</UiButton><UiButton v-if="auth.isAdmin" variant="ghost" :disabled="Number(item.unsettledAmount || 0) <= 0" @click.stop="startSettlement(item)">结账</UiButton><UiButton v-if="auth.isSuperAdmin" variant="ghost" @click.stop="openEdit(item)">修改</UiButton></div></td>
        </tr>
      </tbody>
    </DataTable>

    <RecordDialog v-if="detailVisible && selectedRecord" title="销售单详情" :subtitle="`销售单 #${selectedRecord.id} · ${selectedRecord.soldAt}`" folio="出" @close="closeDetails">
      <div class="record-detail">
        <ResultMessage v-if="detailError" :error="true">{{ detailError }}</ResultMessage>
        <div class="record-detail-summary">
          <div class="record-detail-field"><span>出库仓库</span><strong>{{ selectedRecord.warehouseName }}</strong></div><div class="record-detail-field"><span>客户类型</span><strong>{{ selectedRecord.buyerType === 'COMPANY' ? '公司客户' : '个人客户' }}</strong></div><div class="record-detail-field"><span>客户</span><strong>{{ selectedRecord.buyerName }}</strong></div><div class="record-detail-field"><span>联系人</span><strong>{{ selectedRecord.buyerContactName || '-' }}</strong></div><div class="record-detail-field"><span>手机号</span><strong>{{ selectedRecord.buyerPhone || '-' }}</strong></div><div class="record-detail-field"><span>销售日期</span><strong>{{ selectedRecord.soldAt }}</strong></div><div class="record-detail-field"><span>结算状态</span><strong>{{ selectedRecord.settlementStatusLabel }}</strong></div><div class="record-detail-field"><span>地址</span><strong>{{ selectedRecord.buyerAddressDisplay || saleAddress(selectedRecord) }}</strong></div>
        </div>
        <section class="record-detail-section"><h3>出库货品</h3><div class="table-wrap"><table><thead><tr><th>品类</th><th>货品</th><th>数量</th><th>折合重量</th><th>每斤价格</th><th>金额</th></tr></thead><tbody><tr v-for="line in selectedRecord.items" :key="line.id"><td><UiTag>{{ line.productTypeLabel }}</UiTag></td><td>{{ line.productName }}</td><td>{{ number(line.quantity) }} {{ line.unitName }}</td><td>{{ number(line.weightJin) }} 斤</td><td>¥{{ money(line.pricePerJin) }}</td><td>¥{{ money(line.totalAmount) }}</td></tr></tbody></table></div></section>
        <section v-if="selectedRecord.settlements?.length" class="record-detail-section"><h3>结账记录</h3><div class="table-wrap"><table><thead><tr><th>时间</th><th>渠道</th><th>金额</th><th>备注</th></tr></thead><tbody><tr v-for="line in selectedRecord.settlements" :key="line.id"><td>{{ line.settledAt }}</td><td>{{ line.channelLabel }}</td><td>¥{{ money(line.amount) }}</td><td>{{ line.remark || '-' }}</td></tr></tbody></table></div></section>
        <div class="record-detail-summary"><div class="record-detail-field"><span>销售金额</span><strong>¥{{ money(selectedRecord.totalAmount) }}</strong></div><div class="record-detail-field"><span>已结算</span><strong>¥{{ money(selectedRecord.settledAmount) }}</strong></div><div class="record-detail-field"><span>未结算</span><strong>¥{{ money(selectedRecord.unsettledAmount) }}</strong></div><div class="record-detail-field"><span>备注</span><strong>{{ selectedRecord.remark || '-' }}</strong></div></div>
        <div class="record-detail-footer"><div class="record-detail-total">销售合计<strong>¥{{ money(selectedRecord.totalAmount) }}</strong></div><UiButton v-if="auth.isAdmin" :disabled="Number(selectedRecord.unsettledAmount || 0) <= 0" variant="warning" @click="settleFromDetails">登记结账</UiButton><UiButton v-if="auth.isSuperAdmin" variant="warning" @click="editFromDetails">修改单据</UiButton><UiButton @click="closeDetails">关闭</UiButton></div>
      </div>
    </RecordDialog>

    <RecordDialog v-if="formVisible" :title="formTitle" :subtitle="editingId ? `销售单 #${editingId}` : '建立新的销售出库单'" folio="出" @close="closeForm">
      <UiPanel as="form" class="form-panel" :title="formTitle" tag="多货品出库" tag-variant="amber" @submit.prevent="submit">
        <p v-if="editingId && existingSettledAmount" class="edit-permission-note">已结算 ¥{{ money(existingSettledAmount) }}，修改时保留结账记录，销售金额不能低于已结算金额。</p>
        <div class="form-grid">
          <UiField label="出库仓库"><select v-model="form.warehouseId" required @change="handleWarehouseChange"><option value="" disabled>请选择出库仓库</option><option v-for="item in reference.warehouses" :key="item.id" :value="item.id">{{ item.name }}</option></select></UiField>
          <UiField label="销售日期"><input v-model="form.soldAt" type="date" required /></UiField>
          <UiField label="客户类型"><select v-model="form.buyerType" required @change="handleBuyerTypeChange"><option value="PERSONAL">个人</option><option value="COMPANY">公司</option></select></UiField>
          <UiField v-if="form.buyerType === 'COMPANY'" label="公司名称"><select v-model="form.customerCompanyId" required @change="applyCompanySelection"><option value="" disabled>请选择已维护的企业客户</option><option v-for="item in companyCustomers" :key="item.id" :value="item.id">{{ item.companyName }}{{ item.contactPhone ? ` / ${item.contactPhone}` : '' }}</option></select></UiField>
          <UiField v-else label="客户姓名"><input v-model.trim="form.buyerName" list="sale-customer-names" required placeholder="输入或选择已有客户" @change="fillPersonalCustomerProfileByName" @blur="fillPersonalCustomerProfileByName" /><datalist id="sale-customer-names"><option v-for="item in personalCustomerNameOptions" :key="item.key" :value="item.name">{{ item.detail }}</option></datalist></UiField><UiField v-if="form.buyerType === 'COMPANY'" label="联系人"><input v-model.trim="form.buyerContactName" /></UiField><UiField label="手机号"><input v-model.trim="form.buyerPhone" inputmode="tel" @blur="fillPersonalCustomerProfileByPhone" /></UiField>
          <LocationAddressFields v-model:province="form.buyerProvince" v-model:city="form.buyerCity" v-model:county="form.buyerCounty" v-model:address-detail="form.buyerAddressDetail" />
          <section class="trade-items" aria-label="销售货品"><div class="trade-items-heading"><div><strong>销售货品</strong><span>货品从库存出库；“其他”类用于录入负数扣减项</span></div><div class="trade-items-actions"><UiButton variant="secondary" :disabled="!form.warehouseId" @click="openBatchPicker"><ListPlus :size="16" />批量添加货品</UiButton><UiButton variant="secondary" @click="addItem"><Plus :size="16" />添加货品</UiButton></div></div>
            <article v-for="(item, index) in saleItems" :key="item.key" class="trade-item-card"><div class="trade-item-title"><span>货品 {{ index + 1 }}</span><UiButton v-if="saleItems.length > 1" variant="ghost" @click="removeItem(index)"><Trash2 :size="16" />移除</UiButton></div><div class="trade-item-grid">
              <UiField label="商品类型"><select v-model="item.productType" required @change="handleItemTypeChange(item)"><option v-for="option in saleProductTypes" :key="option.value" :value="option.value">{{ option.label }}</option></select></UiField>
              <UiField v-if="item.productType !== 'OTHER'" label="库存来源"><select v-model="item.inventoryItemId" required @change="applyInventorySelection(item)"><option value="" disabled>请选择库存来源</option><option v-for="option in inventoryOptionsFor(item)" :key="option.id" :value="option.id">{{ option.productName }} / 库存 {{ number(option.quantityJin) }} 斤</option></select></UiField>
              <UiField v-else label="货品名称"><select v-model="item.productName" required><option value="" disabled>请选择已维护货品</option><option v-for="option in productsFor(item)" :key="option.id" :value="option.name">{{ option.name }}</option></select></UiField>
              <UiField label="数量"><input v-model.number="item.quantity" type="number" min="0.01" step="0.01" required @input="syncItemAmount(item)" /></UiField><UiField label="单位"><select v-model="item.unitName" required @change="applyUnitPreset(item)"><option v-for="option in unitOptions" :key="option.label" :value="option.label">{{ option.label }}</option></select></UiField><UiField label="每单位折合斤"><input :value="item.unitToJin" disabled /></UiField><UiField :label="item.productType === 'OTHER' ? '单位价格（负数）' : '单位价格'"><input v-model.number="item.unitPrice" type="number" :min="item.productType === 'OTHER' ? undefined : '0.0001'" step="0.0001" required @input="syncItemAmount(item)" /></UiField><UiField label="换算结果" wide><input :value="`${number(itemWeight(item))} 斤 / ¥${money(itemPricePerJin(item))} 每斤`" disabled /></UiField><UiField label="金额"><input v-model.number="item.totalAmount" type="number" :min="item.productType === 'OTHER' ? undefined : '0.01'" step="0.01" required @input="item.manualAmount = true" /><small v-if="item.manualAmount" class="amount-hint">自动金额 ¥{{ money(calculatedItemTotal(item)) }}</small></UiField>
            </div></article><div class="trade-total">销售合计 <strong>¥{{ money(saleTotalAmount) }}</strong> · {{ saleItems.length }} 项货品</div>
          </section>
          <UiField label="备注" full><input v-model.trim="form.remark" /></UiField>
        </div>
        <div class="actions"><UiButton variant="primary" type="submit" :disabled="saving"><Save :size="17" />{{ editingId ? '保存修改' : '保存销售' }}</UiButton><UiButton @click="resetForm"><RotateCcw :size="17" />重置</UiButton><UiButton @click="closeForm">取消</UiButton><ResultMessage :error="!!error">{{ error || message }}</ResultMessage></div>
      </UiPanel>
    </RecordDialog>

    <ProductBatchPicker v-if="batchPickerVisible" title="批量选择出库货品" subtitle="从当前仓库库存中勾选，可一次加入多项销售货品" scope-label="出库" document-label="销售单" :products="saleBatchProducts" :product-types="saleInventoryProductTypes" :existing-keys="existingProductKeys" @close="closeBatchPicker" @confirm="addBatchProducts" />

    <RecordDialog v-if="settlementForm.saleId" title="登记结账" :subtitle="settlementForm.saleLabel" folio="结" @close="resetSettlement">
      <UiPanel as="form" class="form-panel" title="登记结账" :tag="settlementForm.saleLabel" tag-variant="amber" @submit.prevent="submitSettlement"><div class="form-grid"><UiField label="结账金额"><input v-model.number="settlementForm.amount" type="number" min="0.01" step="0.01" required /></UiField><UiField label="结账渠道"><select v-model="settlementForm.channel" required><option v-for="item in settlementChannels" :key="item.value" :value="item.value">{{ item.label }}</option></select></UiField><UiField label="结账时间"><input v-model="settlementForm.settledAt" type="datetime-local" required /></UiField><UiField label="备注" wide><input v-model.trim="settlementForm.remark" /></UiField></div><div class="actions"><UiButton variant="primary" type="submit" :disabled="settlementSaving"><Save :size="17" />保存结账</UiButton><UiButton @click="resetSettlement">取消</UiButton><ResultMessage :error="!!settlementError">{{ settlementError || settlementMessage }}</ResultMessage></div></UiPanel>
    </RecordDialog>
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ListPlus, Plus, RotateCcw, Save, Search, Trash2 } from 'lucide-vue-next'
import LocationAddressFields from '../components/LocationAddressFields.vue'
import ProductBatchPicker from '../components/ProductBatchPicker.vue'
import { tradeApi } from '../api/trade'
import { useAuthStore } from '../stores/auth'
import { useReferenceStore } from '../stores/reference'
import { extractError, money, number, today } from '../utils/format'
import { convertedPricePerJin, convertedWeightJin, defaultUnit, fallbackUnitOptions, unitByLabel, unitOptionFromResponse } from '../utils/units'

const reference = useReferenceStore()
const auth = useAuthStore()
const records = ref([])
const inventoryOptions = ref([])
const saving = ref(false)
const formVisible = ref(false)
const detailVisible = ref(false)
const batchPickerVisible = ref(false)
const editingId = ref(null)
const selectedRecord = ref(null)
const existingSettledAmount = ref(0)
const settlementSaving = ref(false)
const message = ref('')
const error = ref('')
const pageMessage = ref('')
const listError = ref('')
const detailError = ref('')
const settlementMessage = ref('')
const settlementError = ref('')
const filters = ref({ productType: '', warehouseId: '', keyword: '' })
const settlementChannels = [{ value: 'BANK_CARD', label: '银行卡' }, { value: 'TRANSFER', label: '微信/支付宝转账' }, { value: 'CASH', label: '现金' }]
const unitOptions = computed(() => reference.productUnits.length ? reference.productUnits.map(unitOptionFromResponse) : fallbackUnitOptions)
const saleProductTypes = computed(() => reference.productTypes)
const saleItems = ref([defaultItem()])
const form = ref(defaultForm())
const formTitle = computed(() => editingId.value ? '修改销售单' : '新增销售')
const settlementForm = ref(defaultSettlementForm())
const saleTotalAmount = computed(() => saleItems.value.reduce((total, item) => total + itemTotal(item), 0))
const companyCustomers = computed(() => reference.customerCompanies.filter((item) => item.customerType === 'COMPANY'))
const saleInventoryProductTypes = computed(() => saleProductTypes.value.filter((item) => item.value !== 'OTHER'))
const saleBatchProducts = computed(() => inventoryOptions.value.filter((item) => Number(item.quantityJin || 0) > 0).map((item) => ({ id: `inventory-${item.id}`, sourceId: item.id, productType: item.productType, productTypeLabel: item.productTypeLabel, name: item.productName, enabled: true, statusText: `库存 ${number(item.quantityJin)} 斤` })))
const existingProductKeys = computed(() => saleItems.value.filter((item) => item.productName).map(productKey))
const personalCustomerNameOptions = computed(() => { const options = []; const names = new Set(); reference.customerCompanies.filter((item) => item.customerType === 'PERSONAL').forEach((item) => { names.add(item.companyName); options.push({ key: `customer-${item.id}`, name: item.companyName, detail: item.contactPhone }) }); records.value.filter((item) => item.buyerType === 'PERSONAL' && item.buyerName && !names.has(item.buyerName)).forEach((item) => { names.add(item.buyerName); options.push({ key: `sale-${item.id}`, name: item.buyerName, detail: item.buyerPhone || '历史个人客户' }) }); return options })

function defaultForm() { return { warehouseId: '', buyerType: 'PERSONAL', customerCompanyId: '', buyerName: '', buyerContactName: '', buyerPhone: '', buyerProvince: '', buyerCity: '', buyerCounty: '', buyerAddressDetail: '', soldAt: today(), remark: '' } }
function defaultItem() { const unit = defaultUnit(unitOptions.value); const type = saleProductTypes.value.find((item) => item.value !== 'OTHER'); return { key: crypto.randomUUID(), productType: type?.value || 'RICE', inventoryItemId: '', productName: '', quantity: '', unitName: unit.label, unitToJin: unit.unitToJin, unitPrice: '', totalAmount: '', manualAmount: false } }
function defaultSettlementForm() { return { saleId: null, saleLabel: '', amount: '', channel: 'TRANSFER', settledAt: nowDateTimeLocal(), remark: '' } }
function cleanParams(values) { return Object.fromEntries(Object.entries(values).filter(([, value]) => value !== '' && value !== null)) }
function addItem() { saleItems.value.push(defaultItem()) }
function removeItem(index) { saleItems.value.splice(index, 1) }
function productKey(item) { return `${item.productType}:${item.productName || item.name}` }
function isUntouchedItem(item) { return !item.productName && !item.inventoryItemId && !item.quantity && !item.unitPrice && !item.totalAmount }
function openBatchPicker() { batchPickerVisible.value = true }
function closeBatchPicker() { batchPickerVisible.value = false }
function addBatchProducts(products) { const retainedItems = saleItems.value.filter((item) => !isUntouchedItem(item)); const retainedKeys = new Set(retainedItems.filter((item) => item.productName).map(productKey)); const additions = products.filter((item) => !retainedKeys.has(productKey(item))).map((product) => ({ ...defaultItem(), productType: product.productType, inventoryItemId: product.sourceId, productName: product.name })); saleItems.value = [...retainedItems, ...additions]; if (!saleItems.value.length) saleItems.value = [defaultItem()]; message.value = `已批量添加 ${additions.length} 项货品`; closeBatchPicker() }
function productsFor(item) { return reference.products.filter((product) => product.productType === item.productType) }
function applyUnitPreset(item) { item.unitToJin = unitByLabel(item.unitName, unitOptions.value).unitToJin; syncItemAmount(item) }
function itemWeight(item) { return convertedWeightJin(item.quantity, item.unitToJin) }
function itemPricePerJin(item) { return convertedPricePerJin(item.unitPrice, item.unitToJin) }
function calculatedItemTotal(item) { return Math.round(Number(item.quantity || 0) * Number(item.unitPrice || 0) * 100) / 100 }
function itemTotal(item) { return item.manualAmount ? Number(item.totalAmount || 0) : calculatedItemTotal(item) }
function syncItemAmount(item) { if (!item.manualAmount) item.totalAmount = calculatedItemTotal(item) }
function inventoryOptionsFor(item) { return inventoryOptions.value.filter((option) => option.productType === item.productType && (Number(option.quantityJin || 0) > 0 || option.id === Number(item.inventoryItemId))) }
function handleItemTypeChange(item) { item.inventoryItemId = ''; item.productName = ''; item.unitPrice = ''; item.manualAmount = false; if (item.productType === 'OTHER') { const unit = unitByLabel('项', unitOptions.value); item.quantity = 1; item.unitName = unit.label; item.unitToJin = unit.unitToJin }; syncItemAmount(item) }
function applyInventorySelection(item) { const selected = inventoryOptions.value.find((option) => option.id === Number(item.inventoryItemId)); if (!selected) { item.productName = ''; return }; item.productName = selected.productName; item.productType = selected.productType }
async function loadInventoryOptions() { if (!form.value.warehouseId) { inventoryOptions.value = []; return }; inventoryOptions.value = await tradeApi.inventory({ warehouseId: form.value.warehouseId }) }
async function handleWarehouseChange() { closeBatchPicker(); saleItems.value.forEach((item) => { item.inventoryItemId = ''; item.productName = '' }); await loadInventoryOptions() }
function handleBuyerTypeChange() { form.value.customerCompanyId = ''; form.value.buyerName = ''; form.value.buyerContactName = ''; form.value.buyerPhone = ''; form.value.buyerProvince = ''; form.value.buyerCity = ''; form.value.buyerCounty = ''; form.value.buyerAddressDetail = '' }
function applyCompanySelection() { const company = reference.customerCompanies.find((item) => item.id === Number(form.value.customerCompanyId)); if (!company) return; form.value.buyerName = company.companyName; form.value.buyerContactName = company.contactName || ''; form.value.buyerPhone = company.contactPhone || ''; form.value.buyerProvince = ''; form.value.buyerCity = ''; form.value.buyerCounty = ''; form.value.buyerAddressDetail = company.address || '' }
function applyPersonalCustomerProfile(profile) { if (!profile) return; form.value.buyerName = profile.buyerName || form.value.buyerName; form.value.buyerContactName = profile.buyerContactName || ''; form.value.buyerPhone = profile.buyerPhone || ''; form.value.buyerProvince = profile.buyerProvince || ''; form.value.buyerCity = profile.buyerCity || ''; form.value.buyerCounty = profile.buyerCounty || ''; form.value.buyerAddressDetail = profile.buyerAddressDetail || '' }
async function fillPersonalCustomerProfileByName() { if (form.value.buyerType !== 'PERSONAL' || !form.value.buyerName) return; const customer = reference.customerCompanies.find((item) => item.customerType === 'PERSONAL' && item.companyName === form.value.buyerName); if (customer) { applyPersonalCustomerProfile({ buyerName: customer.companyName, buyerContactName: customer.contactName, buyerPhone: customer.contactPhone, buyerAddressDetail: customer.address }); return }; try { applyPersonalCustomerProfile(await tradeApi.saleCustomerProfile({ name: form.value.buyerName })) } catch (err) { error.value = extractError(err) } }
async function fillPersonalCustomerProfileByPhone() { if (form.value.buyerType !== 'PERSONAL' || !form.value.buyerPhone) return; try { applyPersonalCustomerProfile(await tradeApi.saleCustomerProfile({ phone: form.value.buyerPhone })) } catch (err) { error.value = extractError(err) } }
async function resetForm() { closeBatchPicker(); const warehouseId = form.value.warehouseId || reference.warehouses[0]?.id || ''; form.value = { ...defaultForm(), warehouseId }; saleItems.value = [defaultItem()]; error.value = ''; message.value = ''; existingSettledAmount.value = 0; await loadInventoryOptions() }
async function loadSales() { listError.value = ''; try { records.value = await tradeApi.sales(cleanParams(filters.value)) } catch (err) { listError.value = extractError(err) } }
async function openCreate() { editingId.value = null; await resetForm(); formVisible.value = true }
async function closeForm() { if (saving.value) return; formVisible.value = false; editingId.value = null; await resetForm() }
async function openDetails(item) { selectedRecord.value = item; detailVisible.value = true; detailError.value = ''; try { selectedRecord.value = await tradeApi.sale(item.id) } catch (err) { detailError.value = extractError(err) } }
function closeDetails() { detailVisible.value = false; selectedRecord.value = null; detailError.value = '' }
async function openEdit(item) { if (!auth.isSuperAdmin) return; error.value = ''; let record = item; try { record = await tradeApi.sale(item.id) } catch (err) { pageMessage.value = ''; listError.value = extractError(err); return }; editingId.value = record.id; existingSettledAmount.value = Number(record.settledAmount || 0); const company = record.buyerType === 'COMPANY' ? reference.customerCompanies.find((item) => item.companyName === record.buyerName || item.contactPhone === record.buyerPhone) : null; form.value = { warehouseId: record.warehouseId, buyerType: record.buyerType || 'PERSONAL', customerCompanyId: company?.id || '', buyerName: record.buyerName || '', buyerContactName: record.buyerContactName || '', buyerPhone: record.buyerPhone || '', buyerProvince: record.buyerProvince || '', buyerCity: record.buyerCity || '', buyerCounty: record.buyerCounty || '', buyerAddressDetail: record.buyerAddressDetail || '', soldAt: record.soldAt, remark: record.remark || '' }; await loadInventoryOptions(); saleItems.value = (record.items || []).map(itemFromRecord); if (!saleItems.value.length) saleItems.value = [defaultItem()]; formVisible.value = true }
function itemFromRecord(item) { return { key: crypto.randomUUID(), productType: item.productType, inventoryItemId: item.inventoryItemId || '', productName: item.productName, quantity: Number(item.quantity), unitName: item.unitName, unitToJin: Number(item.unitToJin), unitPrice: Number(item.unitPrice), totalAmount: Number(item.totalAmount), manualAmount: true } }
function editFromDetails() { const record = selectedRecord.value; closeDetails(); if (record) openEdit(record) }
function startSettlement(item) { settlementForm.value = { saleId: item.id, saleLabel: `${item.buyerName} / ${itemSummary(item.items)}`, amount: Number(item.unsettledAmount || 0), channel: 'TRANSFER', settledAt: nowDateTimeLocal(), remark: '' }; settlementError.value = ''; settlementMessage.value = '' }
function settleFromDetails() { const record = selectedRecord.value; closeDetails(); if (record) startSettlement(record) }
function resetSettlement() { settlementForm.value = defaultSettlementForm(); settlementError.value = ''; settlementMessage.value = '' }
function salePayload() { const { customerCompanyId: _customerCompanyId, ...payload } = form.value; return { ...payload, warehouseId: Number(payload.warehouseId), items: saleItems.value.map((item) => ({ productType: item.productType, inventoryItemId: item.productType === 'OTHER' ? null : Number(item.inventoryItemId), productName: item.productName, quantity: item.quantity, unitName: item.unitName, unitToJin: item.unitToJin, unitPrice: item.unitPrice, weightJin: itemWeight(item), pricePerJin: itemPricePerJin(item), totalAmount: itemTotal(item) })) } }
async function submit() { saving.value = true; error.value = ''; message.value = ''; try { const id = editingId.value; if (id) await tradeApi.updateSale(id, salePayload()); else await tradeApi.createSale(salePayload()); pageMessage.value = id ? `销售单 #${id} 已修改` : '销售已保存，货品已出库'; formVisible.value = false; editingId.value = null; await resetForm(); await Promise.all([loadSales(), loadInventoryOptions()]) } catch (err) { error.value = extractError(err) } finally { saving.value = false } }
async function submitSettlement() { settlementSaving.value = true; settlementError.value = ''; settlementMessage.value = ''; try { const updated = await tradeApi.createSaleSettlement(settlementForm.value.saleId, { amount: settlementForm.value.amount, channel: settlementForm.value.channel, settledAt: settlementForm.value.settledAt, remark: settlementForm.value.remark }); const index = records.value.findIndex((item) => item.id === updated.id); if (index >= 0) records.value[index] = updated; pageMessage.value = `销售单 #${updated.id} 已登记结账`; resetSettlement() } catch (err) { settlementError.value = extractError(err) } finally { settlementSaving.value = false } }
function nowDateTimeLocal() { const date = new Date(); date.setMinutes(date.getMinutes() - date.getTimezoneOffset()); return date.toISOString().slice(0, 16) }
function itemSummary(items = []) { return items.map((item) => item.productName).join('、') || '-' }
function saleAddress(item) { return [item.buyerProvince, item.buyerCity, item.buyerCounty, item.buyerAddressDetail].filter(Boolean).join('') || '-' }
function settlementStatusVariant(status) { if (status === 'SETTLED') return ''; if (status === 'PARTIALLY_SETTLED') return 'amber'; return 'red' }
watch(() => reference.warehouses, (warehouses) => { if (!form.value.warehouseId && warehouses.length) form.value.warehouseId = warehouses[0].id }, { deep: true })
onMounted(async () => { try { await reference.loadAll(); if (!form.value.warehouseId && reference.warehouses.length) form.value.warehouseId = reference.warehouses[0].id; if (!reference.productTypes.some((item) => item.value === saleItems.value[0].productType)) saleItems.value = [defaultItem()]; await loadInventoryOptions(); await loadSales() } catch (err) { listError.value = extractError(err) } })
</script>
