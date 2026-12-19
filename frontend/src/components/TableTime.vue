<script setup lang="ts">
import { formatDate, formatDateTime } from '@/dates'

defineProps<{ value: string; overdue?: boolean; dateOnly?: boolean }>()
</script>

<template>
  <time :datetime="value" :title="formatDateTime(value)" class="block whitespace-nowrap tabular-nums"
    :class="{ 'font-medium text-overdue': overdue }">
    <i v-if="overdue" class="pi pi-clock mr-1 text-xs" aria-label="Overdue" title="Overdue"></i>
    {{ dateOnly ? formatDate(value) : formatDateTime(value) }}
  </time>
</template>
