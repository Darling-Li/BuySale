<template>
  <Teleport to="body">
    <div v-if="open" class="dialog-backdrop" @click.self="emit('cancel')">
      <section class="confirm-dialog" role="alertdialog" aria-modal="true" :aria-labelledby="titleId">
        <div class="confirm-dialog-mark">!</div>
        <div>
          <p class="confirm-dialog-eyebrow">请再次确认</p>
          <h2 :id="titleId">{{ title }}</h2>
          <p>{{ description }}</p>
        </div>
        <div class="confirm-dialog-actions">
          <UiButton :disabled="loading" @click="emit('cancel')">取消</UiButton>
          <UiButton variant="warning" :disabled="loading" @click="emit('confirm')">
            {{ loading ? '处理中…' : confirmText }}
          </UiButton>
        </div>
      </section>
    </div>
  </Teleport>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  open: Boolean,
  title: { type: String, default: '确认删除？' },
  description: { type: String, default: '删除后无法恢复，请确认操作。' },
  confirmText: { type: String, default: '确认删除' },
  loading: Boolean
})

const emit = defineEmits(['confirm', 'cancel'])
const titleId = computed(() => `confirm-dialog-${Math.random().toString(36).slice(2)}`)
</script>
