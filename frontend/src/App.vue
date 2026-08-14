<template>
  <div :class="route.name === 'login' ? 'login-shell' : 'app-shell'">
    <aside v-if="route.name !== 'login'" class="sidebar">
      <RouterLink class="brand" to="/dashboard">
        <div class="brand-mark">米</div>
        <div>
          <strong>稻谷进销存</strong>
          <span>粮仓账本</span>
        </div>
      </RouterLink>

      <nav class="nav-list" aria-label="主导航">
        <section v-for="group in visibleNavGroups" :key="group.label" class="nav-group">
          <p class="nav-group-label">{{ group.label }}</p>
          <RouterLink v-for="item in group.items" :key="item.name" :to="item.to">
            <component :is="item.icon" :size="18" stroke-width="2" />
            <span>{{ item.label }}</span>
          </RouterLink>
        </section>
      </nav>
    </aside>

    <main :class="route.name === 'login' ? 'login-content' : 'content-shell'">
      <header class="topbar">
        <div>
          <p><span class="topbar-eyebrow">粮仓账本</span><span>{{ todayLabel }}</span></p>
          <h1>{{ route.meta.title }}</h1>
        </div>
        <div v-if="route.name !== 'login'" class="topbar-actions">
          <div class="topbar-badge"><span class="account-dot"></span>{{ auth.user?.username }} · {{ auth.roleLabel }}</div>
          <UiButton variant="secondary" @click="logout">
            <LogOut :size="17" />
            退出
          </UiButton>
        </div>
      </header>
      <RouterView v-slot="{ Component }">
        <Transition name="page" mode="out-in">
          <component :is="Component" />
        </Transition>
      </RouterView>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import { BarChart3, Boxes, Building2, ClipboardList, Home, LogOut, PackageSearch, PhoneCall, ShoppingBag, Tags, Truck } from 'lucide-vue-next'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const navGroups = [
  {
    label: '经营',
    items: [
      { name: 'dashboard', to: '/dashboard', label: '经营看板', icon: BarChart3 },
      { name: 'purchases', to: '/purchases', label: '采购入库', icon: Truck },
      { name: 'sales', to: '/sales', label: '销售出库', icon: ShoppingBag }
    ]
  },
  {
    label: '查询',
    items: [
      { name: 'phoneTransactions', to: '/phone-transactions', label: '手机号查询', icon: PhoneCall },
      { name: 'inventory', to: '/inventory', label: '库存汇总', icon: Boxes }
    ]
  },
  {
    label: '设置',
    items: [
      { name: 'warehouses', to: '/warehouses', label: '仓库管理', icon: Home },
      { name: 'customerCompanies', to: '/customer-companies', label: '客户管理', icon: Building2 },
      { name: 'products', to: '/products', label: '货品管理', icon: PackageSearch },
      { name: 'baseData', to: '/base-data', label: '基础数据', icon: Tags },
      { name: 'auditLogs', to: '/audit-logs', label: '操作日志', icon: ClipboardList, adminOnly: true }
    ]
  }
]

const visibleNavGroups = computed(() => navGroups
  .map((group) => ({
    ...group,
    items: group.items.filter((item) => !item.adminOnly || auth.isAdmin)
  }))
  .filter((group) => group.items.length > 0))

const todayLabel = new Intl.DateTimeFormat('zh-CN', {
  month: 'long',
  day: 'numeric',
  weekday: 'short'
}).format(new Date())

function logout() {
  auth.logout()
  router.push('/login')
}
</script>
