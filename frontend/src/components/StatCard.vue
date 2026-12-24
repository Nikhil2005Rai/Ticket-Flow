<script setup lang="ts">
defineProps<{ label: string; value: number | string; caption?: string; icon?: string; iconTone?: string }>()
</script>

<template>
  <section class="rounded-md border border-border bg-surface p-5">
    <h2 class="flex items-start justify-between gap-2 text-xs font-medium tracking-wide text-muted-copy uppercase">
      {{ label }}
      <span v-if="icon" class="inline-grid size-8 shrink-0 place-items-center rounded-md" :class="iconTone" aria-hidden="true">
        <i class="pi text-sm" :class="icon"></i>
      </span>
    </h2>
    <p class="mt-2 text-2xl font-semibold tabular-nums">{{ value }}</p>
    <p v-if="caption" class="mt-1 text-xs text-muted-copy">{{ caption }}</p>
  </section>
</template>
