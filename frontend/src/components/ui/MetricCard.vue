<template>
  <article class="metric-item" :class="tone">
    <div class="metric-head">
      <span>{{ label }}</span>
      <div v-if="$slots.icon" class="metric-icon">
        <slot name="icon" />
      </div>
    </div>
    <strong><slot>{{ value }}</slot></strong>
    <small v-if="hint">{{ hint }}</small>
  </article>
</template>

<script setup>
defineProps({
  label: {
    type: String,
    required: true
  },
  value: {
    type: [String, Number],
    default: ''
  },
  tone: {
    type: String,
    default: ''
  },
  hint: {
    type: String,
    default: ''
  }
})
</script>
