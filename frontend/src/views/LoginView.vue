<template>
  <section class="login-panel">
    <div class="login-story">
      <div class="login-story-brand">
        <div class="brand-mark">米</div>
        <span>稻谷进销存</span>
      </div>
      <div>
        <p class="login-story-kicker">粮仓账本</p>
        <h1>每一笔粮食，<br />都有清楚的去处。</h1>
      </div>
      <div class="login-journey" aria-label="采购入库、库存、销售出库">
        <span>采购入库</span>
        <i></i>
        <span>库存</span>
        <i></i>
        <span>销售出库</span>
      </div>
    </div>

    <UiPanel class="login-card">
      <div class="login-card-heading">
        <span>账号登录</span>
        <div>
          <h2>进入工作台</h2>
          <p>继续处理今天的业务</p>
        </div>
      </div>

      <form class="login-form" @submit.prevent="submit">
        <UiField label="用户名">
          <input v-model.trim="username" autocomplete="username" required />
        </UiField>
        <UiField label="密码">
          <input v-model="password" autocomplete="current-password" required type="password" />
        </UiField>
        <UiField label="管理员设备码">
          <input v-model.trim="adminDeviceToken" autocomplete="off" placeholder="普通用户可不填" type="password" />
        </UiField>
        <UiButton variant="primary" type="submit" :disabled="loading">
          <LogIn :size="17" />
          登录
        </UiButton>
        <ResultMessage :error="!!error">{{ error || '管理员：admin/admin123；普通角色：user/user123' }}</ResultMessage>
      </form>
    </UiPanel>
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { LogIn } from 'lucide-vue-next'
import { useAuthStore } from '../stores/auth'
import { extractError } from '../utils/format'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const username = ref('admin')
const password = ref('admin123')
const adminDeviceToken = ref(localStorage.getItem('rice_trade_admin_device_token') || '')
const loading = ref(false)
const error = ref('')

async function submit() {
  loading.value = true
  error.value = ''
  try {
    saveAdminDeviceToken()
    await auth.login(username.value, password.value)
    await router.push(route.query.redirect || '/dashboard')
  } catch (err) {
    auth.logout()
    error.value = extractError(err)
  } finally {
    loading.value = false
  }
}

function saveAdminDeviceToken() {
  if (adminDeviceToken.value) {
    localStorage.setItem('rice_trade_admin_device_token', adminDeviceToken.value)
  } else {
    localStorage.removeItem('rice_trade_admin_device_token')
  }
}
</script>
