<template>
  <section class="page-stack">
    <section class="dashboard-brief">
      <div class="dashboard-brief-copy">
        <span class="brief-eyebrow">经营流水</span>
        <h2>{{ scopeLabel }}</h2>
        <p>每一笔粮食的来处与去向，都记在同一张账本里。</p>
      </div>
      <div class="ledger-flow" aria-label="采购入库、库存汇总、销售出库">
        <RouterLink class="ledger-step" to="/purchases">
          <Truck :size="20" />
          <span>采购入库</span>
        </RouterLink>
        <ArrowRight class="ledger-arrow" :size="18" />
        <RouterLink class="ledger-step" to="/inventory">
          <Boxes :size="20" />
          <span>库存汇总</span>
        </RouterLink>
        <ArrowRight class="ledger-arrow" :size="18" />
        <RouterLink class="ledger-step" to="/sales">
          <ShoppingBag :size="20" />
          <span>销售出库</span>
        </RouterLink>
      </div>
    </section>

    <UiToolbar>
      <UiField label="年份">
        <select v-model="year">
          <option v-for="item in yearOptions" :key="item" :value="item">{{ item }}</option>
        </select>
      </UiField>
      <UiField label="商品类型">
        <select v-model="productType">
          <option value="">全部品类</option>
          <option v-for="item in reference.productTypes" :key="item.value" :value="item.value">
            {{ item.label }}
          </option>
        </select>
      </UiField>
      <UiButton :disabled="loading" @click="loadTrend">
        <RefreshCcw :size="17" />
        刷新
      </UiButton>
      <ResultMessage :error="!!error">{{ error || statusText }}</ResultMessage>
    </UiToolbar>

    <MetricGrid>
      <MetricCard label="采购金额" hint="本年度累计" tone="grain">
        <template #icon><WalletCards :size="18" /></template>
        ¥{{ money(totals.purchaseAmount) }}
      </MetricCard>
      <MetricCard label="销售金额" hint="本年度累计" tone="success">
        <template #icon><TrendingUp :size="18" /></template>
        ¥{{ money(totals.saleAmount) }}
      </MetricCard>
      <MetricCard label="采购重量" hint="折合斤数" tone="info">
        <template #icon><Scale :size="18" /></template>
        {{ number(totals.purchaseWeight) }} 斤
      </MetricCard>
      <MetricCard label="销售重量" hint="折合斤数" tone="warning">
        <template #icon><PackageCheck :size="18" /></template>
        {{ number(totals.saleWeight) }} 斤
      </MetricCard>
    </MetricGrid>

    <div class="dashboard-charts">
      <UiPanel class="chart-panel amount-chart-panel" title="月度金额" :tag="productTypeLabel" tag-variant="blue">
        <div ref="amountChartRef" class="chart"></div>
      </UiPanel>

      <UiPanel class="chart-panel" title="同比 / 环比" tag="按销售金额计算" tag-variant="amber">
        <div ref="rateChartRef" class="chart"></div>
      </UiPanel>
    </div>

    <DataTable title="月度明细" min-width="760px">
      <thead>
        <tr>
          <th>月份</th>
          <th>采购重量</th>
          <th>采购金额</th>
          <th>销售重量</th>
          <th>销售金额</th>
          <th>同比</th>
          <th>环比</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="item in items" :key="item.month">
          <td>{{ item.month }}月</td>
          <td>{{ number(item.purchaseWeightJin) }} 斤</td>
          <td>¥{{ money(item.purchaseAmount) }}</td>
          <td>{{ number(item.saleWeightJin) }} 斤</td>
          <td>¥{{ money(item.saleAmount) }}</td>
          <td>{{ percent(item.saleYoYRate) }}</td>
          <td>{{ percent(item.saleMoMRate) }}</td>
        </tr>
      </tbody>
    </DataTable>
  </section>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { ArrowRight, Boxes, PackageCheck, RefreshCcw, Scale, ShoppingBag, TrendingUp, Truck, WalletCards } from 'lucide-vue-next'
import { RouterLink } from 'vue-router'
import { tradeApi } from '../api/trade'
import { useReferenceStore } from '../stores/reference'
import { extractError, money, number, percent } from '../utils/format'

const reference = useReferenceStore()
const currentYear = new Date().getFullYear()
const year = ref(currentYear)
const productType = ref('')
const trend = ref(null)
const loading = ref(false)
const error = ref('')
const amountChartRef = ref(null)
const rateChartRef = ref(null)

let amountChart = null
let rateChart = null

const yearOptions = Array.from({ length: 6 }, (_, index) => currentYear - 3 + index)
const items = computed(() => trend.value?.items || [])
const statusText = computed(() => (loading.value ? '加载中...' : ''))
const productTypeLabel = computed(() => {
  if (!productType.value) return '全部品类'
  return reference.productTypes.find((item) => item.value === productType.value)?.label || productType.value
})
const scopeLabel = computed(() => `${year.value} 年 · ${productTypeLabel.value}`)
const totals = computed(() => items.value.reduce((acc, item) => {
  acc.purchaseAmount += Number(item.purchaseAmount || 0)
  acc.saleAmount += Number(item.saleAmount || 0)
  acc.purchaseWeight += Number(item.purchaseWeightJin || 0)
  acc.saleWeight += Number(item.saleWeightJin || 0)
  return acc
}, {
  purchaseAmount: 0,
  saleAmount: 0,
  purchaseWeight: 0,
  saleWeight: 0
}))

async function loadTrend() {
  loading.value = true
  error.value = ''
  try {
    trend.value = await tradeApi.monthlyTrend({
      year: year.value,
      productType: productType.value || undefined
    })
    await nextTick()
    renderCharts()
  } catch (err) {
    error.value = extractError(err)
  } finally {
    loading.value = false
  }
}

function renderCharts() {
  const months = items.value.map((item) => `${item.month}月`)
  const purchaseAmount = items.value.map((item) => Number(item.purchaseAmount || 0))
  const saleAmount = items.value.map((item) => Number(item.saleAmount || 0))
  const yoy = items.value.map((item) => item.saleYoYRate == null ? null : Number(item.saleYoYRate))
  const mom = items.value.map((item) => item.saleMoMRate == null ? null : Number(item.saleMoMRate))

  amountChart ||= echarts.init(amountChartRef.value)
  rateChart ||= echarts.init(rateChartRef.value)

  amountChart.setOption({
    color: ['#d7a12f', '#20756a'],
    tooltip: {
      trigger: 'axis',
      backgroundColor: '#18332e',
      borderWidth: 0,
      textStyle: { color: '#ffffff' }
    },
    legend: { top: 0, itemWidth: 10, itemHeight: 10, textStyle: { color: '#667871' } },
    grid: { top: 46, left: 58, right: 18, bottom: 32 },
    xAxis: {
      type: 'category',
      data: months,
      axisLine: { lineStyle: { color: '#dfe8e3' } },
      axisTick: { show: false },
      axisLabel: { color: '#70817b' }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#70817b', formatter: '¥{value}' },
      splitLine: { lineStyle: { color: '#edf2ef', type: 'dashed' } }
    },
    series: [
      { name: '采购金额', type: 'bar', data: purchaseAmount, barMaxWidth: 30, itemStyle: { borderRadius: [5, 5, 0, 0] } },
      { name: '销售金额', type: 'line', smooth: true, data: saleAmount, symbol: 'circle', symbolSize: 7, lineStyle: { width: 3 } }
    ]
  })

  rateChart.setOption({
    color: ['#2e6db7', '#c75f43'],
    tooltip: {
      trigger: 'axis',
      valueFormatter: (value) => value == null ? '-' : `${value}%`,
      backgroundColor: '#18332e',
      borderWidth: 0,
      textStyle: { color: '#ffffff' }
    },
    legend: { top: 0, itemWidth: 10, itemHeight: 10, textStyle: { color: '#667871' } },
    grid: { top: 46, left: 48, right: 18, bottom: 32 },
    xAxis: {
      type: 'category',
      data: months,
      axisLine: { lineStyle: { color: '#dfe8e3' } },
      axisTick: { show: false },
      axisLabel: { color: '#70817b' }
    },
    yAxis: {
      type: 'value',
      axisLabel: { color: '#70817b', formatter: '{value}%' },
      splitLine: { lineStyle: { color: '#edf2ef', type: 'dashed' } }
    },
    series: [
      { name: '同比', type: 'line', smooth: true, data: yoy, symbolSize: 6, lineStyle: { width: 3 } },
      { name: '环比', type: 'line', smooth: true, data: mom, symbolSize: 6, lineStyle: { width: 3 } }
    ]
  })
}

function resizeCharts() {
  amountChart?.resize()
  rateChart?.resize()
}

watch([year, productType], loadTrend)

onMounted(async () => {
  await reference.loadAll()
  await loadTrend()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  amountChart?.dispose()
  rateChart?.dispose()
})
</script>
