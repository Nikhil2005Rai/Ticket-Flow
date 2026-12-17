<script setup lang="ts">
defineProps<{ title: string; subtitle?: string }>()
</script>

<template>
  <header class="mb-6 flex flex-wrap items-center justify-between gap-3">
    <div class="min-w-0">
      <h1 class="text-xl font-semibold wrap-anywhere">{{ title }}</h1>
      <p v-if="subtitle" class="mt-1 text-sm text-muted-copy">{{ subtitle }}</p>
      <slot />
    </div>
    <div v-if="$slots.actions" class="flex flex-wrap items-center gap-2">
      <slot name="actions" />
    </div>
  </header>
</template>
