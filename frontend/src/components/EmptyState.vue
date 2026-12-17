<script setup lang="ts">
defineProps<{ icon: string; title: string; description: string }>()
</script>

<template>
  <div class="grid justify-items-center gap-1 py-8 text-center text-sm">
    <span class="mb-2 grid size-10 place-items-center rounded-md bg-subtle text-muted-copy">
      <i class="pi" :class="icon" aria-hidden="true"></i>
    </span>
    <p class="font-medium text-text">{{ title }}</p>
    <p class="text-muted-copy">{{ description }}</p>
    <div v-if="$slots.default" class="mt-3"><slot /></div>
  </div>
</template>
