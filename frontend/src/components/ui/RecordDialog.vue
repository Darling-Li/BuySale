<template>
  <Teleport to="body">
    <div class="record-dialog-backdrop" @click.self="emit('close')">
      <section class="record-dialog" role="dialog" aria-modal="true" :aria-labelledby="titleId">
        <header class="record-dialog-header">
          <div class="record-dialog-folio">{{ folio }}</div>
          <div class="record-dialog-heading">
            <p>{{ eyebrow }}</p>
            <h2 :id="titleId">{{ title }}</h2>
            <span v-if="subtitle">{{ subtitle }}</span>
          </div>
          <UiButton class="record-dialog-close" icon-only aria-label="关闭" @click="emit('close')">
            <X :size="19" />
          </UiButton>
        </header>
        <div class="record-dialog-body">
          <slot />
        </div>
      </section>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted } from 'vue'
import { X } from 'lucide-vue-next'
import UiButton from './UiButton.vue'

let openDialogCount = 0

const props = defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  eyebrow: { type: String, default: '粮仓单据' },
  folio: { type: String, default: '单' }
})
const emit = defineEmits(['close'])
const titleId = computed(() => `record-dialog-${Math.random().toString(36).slice(2)}`)

function handleKeydown(event) {
  if (event.key === 'Escape') emit('close')
}

onMounted(() => {
  openDialogCount += 1
  document.body.classList.add('record-dialog-open')
  window.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  openDialogCount = Math.max(0, openDialogCount - 1)
  if (openDialogCount === 0) document.body.classList.remove('record-dialog-open')
  window.removeEventListener('keydown', handleKeydown)
})
</script>
