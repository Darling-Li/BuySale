<template>
  <section class="page-stack record-workbench">
    <div v-if="!auth.isAdmin" class="readonly-note">普通角色仅可查询采购记录。</div>
    <UiToolbar>
      <div class="record-toolbar-intro"><strong>采购账本</strong><span>双击任意单据查看完整入库明细</span></div>
      <UiField label="商品类型"><select v-model="filters.productType"><option value="">全部品类</option><option v-for="item in reference.productTypes" :key="item.value" :value="item.value">{{ item.label }}</option></select></UiField>
      <UiField label="仓库"><select v-model="filters.warehouseId"><option value="">全部仓库</option><option v-for="item in reference.warehouses" :key="item.id" :value="item.id">{{ item.name }}</option></select></UiField>
      <UiField label="关键词"><input v-model.trim="filters.keyword" placeholder="商品、姓名、电话" @keyup.enter="loadPurchases" /></UiField>
      <UiButton @click="loadPurchases"><Search :size="17" />查询</UiButton>
      <UiButton v-if="auth.isAdmin" variant="primary" @click="openCreate"><Plus :size="17" />新增采购</UiButton>
      <ResultMessage :error="!!listError">{{ listError || pageMessage }}</ResultMessage>
    </UiToolbar>

    <DataTable title="采购记录" :tag="`${records.length} 张单据`" min-width="1280px">
      <thead><tr><th>单号</th><th>日期</th><th>仓库</th><th>客户</th><th>电话</th><th>货品摘要</th><th>采购金额</th><th>抵扣欠款</th><th>应付现金</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-if="records.length === 0"><td class="empty-row" colspan="10">暂无采购记录，可点击“新增采购”建立第一张入库单。</td></tr>
        <tr v-for="item in records" :key="item.id" class="record-row" tabindex="0" @dblclick="openDetails(item)" @keydown.enter.self="openDetails(item)">
          <td>#{{ item.id }}</td><td>{{ item.purchasedAt }}</td><td>{{ item.warehouseName }}</td><td>{{ item.counterpartyName }}</td><td>{{ item.counterpartyPhone || '-' }}</td><td>{{ itemSummary(item.items) }}</td><td>¥{{ money(item.totalAmount) }}</td><td>¥{{ money(item.offsetAmount) }}</td><td>¥{{ money(item.cashPayableAmount) }}</td>
          <td><div class="record-actions"><UiButton variant="ghost" @click.stop="openDetails(item)">查看</UiButton><UiButton v-if="auth.isSuperAdmin" variant="ghost" @click.stop="openEdit(item)">修改</UiButton></div></td>
        </tr>
      </tbody>
    </DataTable>

    <RecordDialog v-if="detailVisible && selectedRecord" title="采购单详情" :subtitle="`采购单 #${selectedRecord.id} · ${selectedRecord.purchasedAt}`" folio="入" @close="closeDetails">
      <div class="record-detail">
        <ResultMessage v-if="detailError" :error="true">{{ detailError }}</ResultMessage>
        <div class="record-detail-summary">
          <div class="record-detail-field"><span>入库仓库</span><strong>{{ selectedRecord.warehouseName }}</strong></div>
          <div class="record-detail-field"><span>客户</span><strong>{{ selectedRecord.counterpartyName }}</strong></div>
          <div class="record-detail-field"><span>电话</span><strong>{{ selectedRecord.counterpartyPhone || '-' }}</strong></div>
          <div class="record-detail-field"><span>采购日期</span><strong>{{ selectedRecord.purchasedAt }}</strong></div>
          <div class="record-detail-field"><span>采购金额</span><strong>¥{{ money(selectedRecord.totalAmount) }}</strong></div>
          <div class="record-detail-field"><span>抵扣欠款</span><strong>¥{{ money(selectedRecord.offsetAmount) }}</strong></div>
          <div class="record-detail-field"><span>应付现金</span><strong>¥{{ money(selectedRecord.cashPayableAmount) }}</strong></div>
          <div class="record-detail-field"><span>地址</span><strong>{{ selectedRecord.counterpartyAddressDisplay || purchaseAddress(selectedRecord) }}</strong></div>
        </div>
        <section class="record-detail-section">
          <h3>入库货品</h3>
          <div class="table-wrap"><table><thead><tr><th>品类</th><th>货品</th><th>数量</th><th>折合重量</th><th>每斤价格</th><th>金额</th></tr></thead><tbody><tr v-for="line in selectedRecord.items" :key="line.id"><td><UiTag>{{ line.productTypeLabel }}</UiTag></td><td>{{ line.productName }}</td><td>{{ number(line.quantity) }} {{ line.unitName }}</td><td>{{ number(line.weightJin) }} 斤</td><td>¥{{ money(line.pricePerJin) }}</td><td>¥{{ money(line.totalAmount) }}</td></tr></tbody></table></div>
        </section>
        <div class="record-detail-summary">
          <div class="record-detail-field"><span>备注</span><strong>{{ selectedRecord.remark || '-' }}</strong></div>
          <div class="record-detail-field"><span>创建时间</span><strong>{{ selectedRecord.createdAt || '-' }}</strong></div>
        </div>
        <div class="record-detail-footer"><div class="record-detail-total">采购合计<strong>¥{{ money(selectedRecord.totalAmount) }}</strong></div><UiButton v-if="auth.isSuperAdmin" variant="warning" @click="editFromDetails">修改单据</UiButton><UiButton @click="closeDetails">关闭</UiButton></div>
      </div>
    </RecordDialog>

    <RecordDialog v-if="formVisible" :title="formTitle" :subtitle="editingId ? `采购单 #${editingId}` : '建立新的采购入库单'" folio="入" @close="closeForm">
      <UiPanel as="form" class="form-panel" :title="formTitle" tag="多货品入库" @submit.prevent="submit">
        <p v-if="editingId && existingOffsetAmount" class="edit-permission-note">已抵扣 ¥{{ money(existingOffsetAmount) }}，修改时保留原抵扣记录，采购金额不能低于已抵扣金额。</p>
        <div class="form-grid">
          <UiField label="入库仓库"><select v-model="form.warehouseId" required><option value="" disabled>请选择仓库</option><option v-for="item in reference.warehouses" :key="item.id" :value="item.id">{{ item.name }}</option></select></UiField>
          <UiField label="采购日期"><input v-model="form.purchasedAt" type="date" required /></UiField>
          <UiField label="客户姓名"><input v-model.trim="form.counterpartyName" list="purchase-customer-names" required placeholder="输入或选择已有客户" @change="handleCustomerNameChange" @blur="handleCustomerNameChange" /><datalist id="purchase-customer-names"><option v-for="item in customerNameOptions" :key="item.key" :value="item.name">{{ item.detail }}</option></datalist></UiField>
          <UiField label="电话"><input v-model.trim="form.counterpartyPhone" inputmode="tel" @blur="handlePhoneBlur" /></UiField>
          <LocationAddressFields v-model:province="form.counterpartyProvince" v-model:city="form.counterpartyCity" v-model:county="form.counterpartyCounty" v-model:address-detail="form.counterpartyAddressDetail" />
          <UiField v-if="!editingId" label="二维码内容" full><div class="scan-input-row"><input v-model.trim="form.qrContent" placeholder="识别后填入第一项货品，可手动调整" /><QrScanButton @detected="handleQrDetected" /></div></UiField>
          <section class="trade-items" aria-label="采购货品">
            <div class="trade-items-heading"><div><strong>采购货品</strong><span>每项货品独立设置类型、数量、单位和单价</span></div><div class="trade-items-actions"><UiButton variant="secondary" @click="openBatchPicker"><ListPlus :size="16" />批量添加货品</UiButton><UiButton variant="secondary" @click="addItem"><Plus :size="16" />添加货品</UiButton></div></div>
            <article v-for="(item, index) in purchaseItems" :key="item.key" class="trade-item-card"><div class="trade-item-title"><span>货品 {{ index + 1 }}</span><UiButton v-if="purchaseItems.length > 1" variant="ghost" @click="removeItem(index)"><Trash2 :size="16" />移除</UiButton></div><div class="trade-item-grid">
              <UiField label="商品类型"><select v-model="item.productType" required @change="handleItemTypeChange(item)"><option v-for="option in purchaseProductTypes" :key="option.value" :value="option.value">{{ option.label }}</option></select></UiField>
              <UiField label="货品名称"><select v-model="item.productName" required><option value="" disabled>请选择已维护货品</option><option v-for="option in productsFor(item)" :key="option.id" :value="option.name">{{ option.name }}</option></select></UiField>
              <UiField label="数量"><input v-model.number="item.quantity" type="number" min="0.01" step="0.01" required @input="syncItemAmount(item)" /></UiField>
              <UiField label="单位"><select v-model="item.unitName" required @change="applyUnitPreset(item)"><option v-for="option in unitOptions" :key="option.label" :value="option.label">{{ option.label }}</option></select></UiField>
              <UiField label="每单位折合斤"><input :value="item.unitToJin" disabled /></UiField>
              <UiField label="单价模式"><select v-model="item.priceMode" @change="syncItemAmount(item)"><option value="YUAN_PER_JIN">一斤多少元</option><option value="MAO_PER_JIN">一斤多少毛</option></select></UiField>
              <UiField :label="item.priceMode === 'MAO_PER_JIN' ? '每斤毛价' : '每斤元价'"><input v-model.number="item.priceInput" type="number" min="0.0001" step="0.0001" required @input="syncItemAmount(item)" /></UiField>
              <UiField label="金额"><input v-model.number="item.totalAmount" type="number" min="0.01" step="0.01" required @input="item.manualAmount = true" /><small v-if="item.manualAmount" class="amount-hint">自动金额 ¥{{ money(calculatedItemTotal(item)) }}</small></UiField>
            </div></article>
            <div class="trade-total">采购合计 <strong>¥{{ money(purchaseTotalAmount) }}</strong> · {{ purchaseItems.length }} 项货品</div>
          </section>
          <section v-if="!editingId" class="purchase-offset" aria-label="销售欠款抵扣"><div class="purchase-offset-heading"><div><strong>销售欠款抵扣</strong><span>客户卖货时，可用本次采购金额抵扣此前欠款</span></div><div class="purchase-offset-actions"><UiButton :disabled="!form.counterpartyPhone || unsettledLoading" @click="loadUnsettledSales(false)">查询关联欠款</UiButton><UiButton :disabled="unsettledLoading" variant="ghost" @click="loadUnsettledSales(true)">手动选择单据</UiButton></div></div><p v-if="unsettledHint" class="purchase-offset-hint">{{ unsettledHint }}</p><div v-if="unsettledSales.length" class="offset-order-list"><label v-for="item in unsettledSales" :key="item.id" class="offset-order" :class="{ disabled: !canSelectSale(item) }"><input v-model="selectedSaleIds" type="checkbox" :value="item.id" :disabled="!canSelectSale(item)" @change="syncOffsetAmount" /><span class="offset-order-main"><strong>{{ item.soldAt }} · {{ item.buyerName }}</strong><small>{{ itemSummary(item.items) }} · 未结 ¥{{ money(item.unsettledAmount) }}</small></span><UiTag :variant="settlementStatusVariant(item.settlementStatus)">{{ item.settlementStatusLabel }}</UiTag></label></div><div v-if="selectedSaleIds.length" class="purchase-offset-summary"><span>已选 {{ selectedSaleIds.length }} 单，未结合计 ¥{{ money(selectedUnsettledAmount) }}</span><UiField label="本次抵扣金额"><input v-model.number="form.offsetAmount" type="number" min="0.01" step="0.01" :max="maxOffsetAmount" @blur="clampOffsetAmount" /></UiField><span>本次采购金额 ¥{{ money(purchaseTotalAmount) }}，最高可抵 ¥{{ money(maxOffsetAmount) }}</span></div></section>
          <UiField label="备注" full><input v-model.trim="form.remark" /></UiField>
        </div>
        <div class="actions"><UiButton variant="primary" type="submit" :disabled="saving"><Save :size="17" />{{ editingId ? '保存修改' : '保存采购' }}</UiButton><UiButton @click="resetForm"><RotateCcw :size="17" />重置</UiButton><UiButton @click="closeForm">取消</UiButton><ResultMessage :error="!!error">{{ error || message }}</ResultMessage></div>
      </UiPanel>
    </RecordDialog>
    <ProductBatchPicker v-if="batchPickerVisible" :products="batchProducts" :product-types="purchaseProductTypes" :existing-keys="existingProductKeys" :loading="batchLoading" :error="batchError" @close="closeBatchPicker" @confirm="addBatchProducts" />
  </section>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { ListPlus, Plus, RotateCcw, Save, Search, Trash2 } from 'lucide-vue-next'
import LocationAddressFields from '../components/LocationAddressFields.vue'
import ProductBatchPicker from '../components/ProductBatchPicker.vue'
import QrScanButton from '../components/QrScanButton.vue'
import { tradeApi } from '../api/trade'
import { useAuthStore } from '../stores/auth'
import { useReferenceStore } from '../stores/reference'
import { extractError, money, number, today } from '../utils/format'
import { convertedPricePerJin, convertedWeightJin, defaultUnit, fallbackUnitOptions, unitByLabel, unitOptionFromResponse, unitPriceFromJinPrice } from '../utils/units'

const reference = useReferenceStore()
const auth = useAuthStore()
const records = ref([])
const saving = ref(false)
const formVisible = ref(false)
const detailVisible = ref(false)
const batchPickerVisible = ref(false)
const batchProducts = ref([])
const batchLoading = ref(false)
const batchError = ref('')
const editingId = ref(null)
const selectedRecord = ref(null)
const existingOffsetAmount = ref(0)
const unsettledLoading = ref(false)
const message = ref('')
const error = ref('')
const pageMessage = ref('')
const listError = ref('')
const detailError = ref('')
const unsettledHint = ref('')
const unsettledSales = ref([])
const selectedSaleIds = ref([])
const filters = ref({ productType: '', warehouseId: '', keyword: '' })
const unitOptions = computed(() => reference.productUnits.length ? reference.productUnits.map(unitOptionFromResponse) : fallbackUnitOptions)
const purchaseProductTypes = computed(() => reference.productTypes.filter((item) => item.value !== 'OTHER'))
const purchaseItems = ref([defaultItem()])
const form = ref(defaultForm())
const formTitle = computed(() => editingId.value ? '修改采购单' : '新增采购')
const purchaseTotalAmount = computed(() => purchaseItems.value.reduce((total, item) => total + itemTotal(item), 0))
const existingProductKeys = computed(() => purchaseItems.value.filter((item) => item.productName).map(productKey))
const selectedSales = computed(() => unsettledSales.value.filter((item) => selectedSaleIds.value.includes(item.id)))
const selectedUnsettledAmount = computed(() => selectedSales.value.reduce((total, item) => total + Number(item.unsettledAmount || 0), 0))
const maxOffsetAmount = computed(() => Math.min(purchaseTotalAmount.value, selectedUnsettledAmount.value))
const customerNameOptions = computed(() => {
  const options = []
  const names = new Set()
  reference.customerCompanies.forEach((item) => { if (!names.has(item.companyName)) { names.add(item.companyName); options.push({ key: `customer-${item.id}`, name: item.companyName, detail: `${item.customerType === 'COMPANY' ? '企业' : '个人'} · ${item.contactName || item.contactPhone}` }) } })
  records.value.forEach((item) => { if (item.counterpartyName && !names.has(item.counterpartyName)) { names.add(item.counterpartyName); options.push({ key: `purchase-${item.id}`, name: item.counterpartyName, detail: `个人 · ${item.counterpartyPhone || '历史采购客户'}` }) } })
  return options
})

function defaultForm() { return { warehouseId: '', counterpartyName: '', counterpartyPhone: '', counterpartyProvince: '', counterpartyCity: '', counterpartyCounty: '', counterpartyAddressDetail: '', qrContent: '', purchasedAt: today(), offsetAmount: '', remark: '' } }
function defaultItem() { const unit = defaultUnit(unitOptions.value); const type = purchaseProductTypes.value[0]; return { key: crypto.randomUUID(), productType: type?.value || 'RICE', productName: '', quantity: '', unitName: unit.label, unitToJin: unit.unitToJin, priceMode: 'YUAN_PER_JIN', priceInput: '', totalAmount: '', manualAmount: false } }
function cleanParams(values) { return Object.fromEntries(Object.entries(values).filter(([, value]) => value !== '' && value !== null)) }
function addItem() { purchaseItems.value.push(defaultItem()) }
function removeItem(index) { purchaseItems.value.splice(index, 1) }
function productKey(item) { return `${item.productType}:${item.productName || item.name}` }
function isUntouchedItem(item) { return !item.productName && !item.quantity && !item.priceInput && !item.totalAmount }
async function openBatchPicker() { batchPickerVisible.value = true; batchLoading.value = true; batchError.value = ''; try { batchProducts.value = await tradeApi.products() } catch (err) { batchError.value = extractError(err) } finally { batchLoading.value = false } }
function closeBatchPicker() { batchPickerVisible.value = false; batchError.value = '' }
function addBatchProducts(products) { const retainedItems = purchaseItems.value.filter((item) => !isUntouchedItem(item)); const retainedKeys = new Set(retainedItems.filter((item) => item.productName).map(productKey)); const additions = products.filter((item) => !retainedKeys.has(productKey(item))).map((product) => ({ ...defaultItem(), productType: product.productType, productName: product.name })); purchaseItems.value = [...retainedItems, ...additions]; if (!purchaseItems.value.length) purchaseItems.value = [defaultItem()]; message.value = `已批量添加 ${additions.length} 项货品`; closeBatchPicker() }
function productsFor(item) { return reference.products.filter((product) => product.productType === item.productType) }
function handleItemTypeChange(item) { item.productName = ''; item.manualAmount = false; syncItemAmount(item) }
function applyUnitPreset(item) { item.unitToJin = unitByLabel(item.unitName, unitOptions.value).unitToJin; syncItemAmount(item) }
function itemWeight(item) { return convertedWeightJin(item.quantity, item.unitToJin) }
function itemUnitPrice(item) { return unitPriceFromJinPrice(item.priceInput, item.unitToJin, item.priceMode) }
function itemPricePerJin(item) { return convertedPricePerJin(itemUnitPrice(item), item.unitToJin) }
function calculatedItemTotal(item) { return Math.round(Number(item.quantity || 0) * Number(itemUnitPrice(item) || 0) * 100) / 100 }
function itemTotal(item) { return item.manualAmount ? Number(item.totalAmount || 0) : calculatedItemTotal(item) }
function syncItemAmount(item) { if (!item.manualAmount) item.totalAmount = calculatedItemTotal(item) }
function resetForm() { const warehouseId = editingId.value ? form.value.warehouseId : form.value.warehouseId || reference.warehouses[0]?.id || ''; form.value = { ...defaultForm(), warehouseId }; purchaseItems.value = [defaultItem()]; error.value = ''; message.value = ''; unsettledHint.value = ''; unsettledSales.value = []; selectedSaleIds.value = []; existingOffsetAmount.value = 0 }
async function loadPurchases() { listError.value = ''; try { records.value = await tradeApi.purchases(cleanParams(filters.value)) } catch (err) { listError.value = extractError(err) } }
function openCreate() { editingId.value = null; resetForm(); formVisible.value = true }
function closeForm() { if (saving.value) return; formVisible.value = false; editingId.value = null; resetForm() }
async function openDetails(item) { selectedRecord.value = item; detailVisible.value = true; detailError.value = ''; try { selectedRecord.value = await tradeApi.purchase(item.id) } catch (err) { detailError.value = extractError(err) } }
function closeDetails() { detailVisible.value = false; selectedRecord.value = null; detailError.value = '' }
async function openEdit(item) { if (!auth.isSuperAdmin) return; error.value = ''; let record = item; try { record = await tradeApi.purchase(item.id) } catch (err) { pageMessage.value = ''; listError.value = extractError(err); return }; editingId.value = record.id; existingOffsetAmount.value = Number(record.offsetAmount || 0); form.value = { warehouseId: record.warehouseId, counterpartyName: record.counterpartyName || '', counterpartyPhone: record.counterpartyPhone || '', counterpartyProvince: record.counterpartyProvince || '', counterpartyCity: record.counterpartyCity || '', counterpartyCounty: record.counterpartyCounty || '', counterpartyAddressDetail: record.counterpartyAddressDetail || '', qrContent: '', purchasedAt: record.purchasedAt, offsetAmount: '', remark: record.remark || '' }; purchaseItems.value = (record.items || []).map(itemFromRecord); if (!purchaseItems.value.length) purchaseItems.value = [defaultItem()]; formVisible.value = true }
function editFromDetails() { const record = selectedRecord.value; closeDetails(); if (record) openEdit(record) }
function itemFromRecord(item) { return { key: crypto.randomUUID(), productType: item.productType, productName: item.productName, quantity: Number(item.quantity), unitName: item.unitName, unitToJin: Number(item.unitToJin), priceMode: 'YUAN_PER_JIN', priceInput: Number(item.pricePerJin), totalAmount: Number(item.totalAmount), manualAmount: true } }
function applyPurchaseCustomerProfile(profile) { if (!profile) return; form.value.counterpartyName = profile.counterpartyName || form.value.counterpartyName; form.value.counterpartyPhone = profile.counterpartyPhone || ''; form.value.counterpartyProvince = profile.counterpartyProvince || ''; form.value.counterpartyCity = profile.counterpartyCity || ''; form.value.counterpartyCounty = profile.counterpartyCounty || ''; form.value.counterpartyAddressDetail = profile.counterpartyAddressDetail || '' }
async function handleCustomerNameChange() { const name = form.value.counterpartyName.trim(); if (!name) return; const customer = reference.customerCompanies.find((item) => item.companyName === name); if (customer) { applyPurchaseCustomerProfile({ counterpartyName: customer.companyName, counterpartyPhone: customer.contactPhone, counterpartyAddressDetail: customer.address }); return }; try { applyPurchaseCustomerProfile(await tradeApi.purchaseCustomerProfile({ name })) } catch (err) { error.value = extractError(err) } }
function handleQrDetected(value) { form.value.qrContent = value; const line = purchaseItems.value[0]; const data = parseQrContent(value); applyQrField(data, ['productType', 'type', 'category', '种类', '商品类型'], (matched) => { const option = reference.productTypes.find((item) => item.value === matched || item.label === matched); if (option) { line.productType = option.value; line.productName = option.label } }); applyQrField(data, ['productName', 'name', 'goodsName', '商品名称', '名称'], (matched) => { line.productName = matched }); applyQrField(data, ['quantity', '数量'], (matched) => { line.quantity = Number(matched) || line.quantity }); applyQrField(data, ['unitName', 'unit', '单位'], (matched) => { const option = unitOptions.value.find((item) => item.label === matched); if (option) { line.unitName = option.label; line.unitToJin = option.unitToJin } }); applyQrField(data, ['remark', '备注'], (matched) => { form.value.remark = matched }); if (!Object.keys(data).length && !form.value.remark) form.value.remark = `二维码：${value}` }
function parseQrContent(value) { const text = String(value || '').trim(); if (!text) return {}; try { const parsed = JSON.parse(text); return parsed && typeof parsed === 'object' ? parsed : {} } catch { const queryText = text.includes('?') ? text.slice(text.indexOf('?') + 1) : text; const separator = queryText.includes('&') ? '&' : queryText.includes(';') ? ';' : null; if (!separator || !queryText.includes('=')) return {}; return Object.fromEntries(queryText.split(separator).map((part) => { const [key, ...rest] = part.split('='); return [decodeURIComponent(key || '').trim(), decodeURIComponent(rest.join('=') || '').trim()] }).filter(([key]) => key)) } }
function applyQrField(data, keys, action) { const key = keys.find((item) => data[item] !== undefined && data[item] !== null && String(data[item]).trim() !== ''); if (key) action(String(data[key]).trim()) }
async function handlePhoneBlur() { if (!form.value.counterpartyPhone) { if (!editingId.value) await loadUnsettledSales(false); return }; try { applyPurchaseCustomerProfile(await tradeApi.purchaseCustomerProfile({ phone: form.value.counterpartyPhone })) } catch (err) { error.value = extractError(err) }; if (!editingId.value) await loadUnsettledSales(false) }
async function loadUnsettledSales(manual) { if (!manual && !form.value.counterpartyPhone) { unsettledSales.value = []; selectedSaleIds.value = []; unsettledHint.value = ''; return }; unsettledLoading.value = true; try { unsettledSales.value = await tradeApi.unsettledSales(manual ? {} : { phone: form.value.counterpartyPhone }); selectedSaleIds.value = selectedSaleIds.value.filter((id) => unsettledSales.value.some((item) => item.id === id && canSelectSale(item))); unsettledHint.value = manual ? '请选择与当前手机号一致的欠款销售单。' : unsettledSales.value.length ? `已带出手机号 ${form.value.counterpartyPhone} 的未结算销售单。` : '该手机号暂无未结算销售单。'; syncOffsetAmount() } catch (err) { error.value = extractError(err) } finally { unsettledLoading.value = false } }
function canSelectSale(item) { return Boolean(form.value.counterpartyPhone) && item.buyerPhone === form.value.counterpartyPhone }
function syncOffsetAmount() { const max = maxOffsetAmount.value; if (!selectedSaleIds.value.length || max <= 0) { form.value.offsetAmount = ''; return }; if (!form.value.offsetAmount || Number(form.value.offsetAmount) > max) form.value.offsetAmount = max }
function clampOffsetAmount() { const max = maxOffsetAmount.value; if (!max) { form.value.offsetAmount = ''; return }; form.value.offsetAmount = Math.min(Math.max(Number(form.value.offsetAmount || 0), 0.01), max) }
function purchasePayload() { return { warehouseId: Number(form.value.warehouseId), counterpartyName: form.value.counterpartyName, counterpartyPhone: form.value.counterpartyPhone, counterpartyProvince: form.value.counterpartyProvince, counterpartyCity: form.value.counterpartyCity, counterpartyCounty: form.value.counterpartyCounty, counterpartyAddressDetail: form.value.counterpartyAddressDetail, items: purchaseItems.value.map((item) => ({ productType: item.productType, productName: item.productName, quantity: item.quantity, unitName: item.unitName, unitToJin: item.unitToJin, unitPrice: itemUnitPrice(item), weightJin: itemWeight(item), pricePerJin: itemPricePerJin(item), totalAmount: itemTotal(item) })), purchasedAt: form.value.purchasedAt, saleOrderIds: editingId.value ? [] : selectedSaleIds.value, offsetAmount: editingId.value || !selectedSaleIds.value.length ? null : Number(form.value.offsetAmount), remark: form.value.remark } }
async function submit() { saving.value = true; error.value = ''; message.value = ''; try { const id = editingId.value; if (id) await tradeApi.updatePurchase(id, purchasePayload()); else await tradeApi.createPurchase(purchasePayload()); pageMessage.value = id ? `采购单 #${id} 已修改` : '采购已保存，货品已入库'; formVisible.value = false; editingId.value = null; resetForm(); await Promise.all([loadPurchases(), reference.loadWarehouses()]) } catch (err) { error.value = extractError(err) } finally { saving.value = false } }
function itemSummary(items = []) { return items.map((item) => item.productName).join('、') || '-' }
function purchaseAddress(item) { return [item.counterpartyProvince, item.counterpartyCity, item.counterpartyCounty, item.counterpartyAddressDetail].filter(Boolean).join('') || '-' }
function settlementStatusVariant(status) { if (status === 'SETTLED') return ''; if (status === 'PARTIALLY_SETTLED') return 'amber'; return 'red' }
watch(() => reference.warehouses, (warehouses) => { if (!form.value.warehouseId && warehouses.length) form.value.warehouseId = warehouses[0].id }, { deep: true })
watch(purchaseTotalAmount, clampOffsetAmount)
onMounted(async () => { try { await reference.loadAll(); if (!reference.productTypes.some((item) => item.value === purchaseItems.value[0].productType)) purchaseItems.value = [defaultItem()]; if (!form.value.warehouseId && reference.warehouses.length) form.value.warehouseId = reference.warehouses[0].id; await loadPurchases() } catch (err) { listError.value = extractError(err) } })
</script>
