<script setup lang="ts">
import { computed } from 'vue'
import { tones } from '@/statusUi'

const props = defineProps<{ name: string; workspace?: boolean }>()
const palette = [tones.teal, tones.amber, tones.sky, tones.violet, tones.rose, tones.lime]

const tint = computed(() => {
  let hash = 0
  const user_name = props.name.trim().toLowerCase()
  for (const char of user_name) {
    hash = (Math.imul(hash, 31) ^ char.charCodeAt(0)) >>> 0
  }
  const index = hash % palette.length
  return palette[index]
})

const initials = computed(() => {
  const parts = props.name.trim().split(/\s+/)
  let letters = Array.from(parts[0] ?? '')[0] ?? ''
  if (parts.length > 1) {
    const lastName = parts[parts.length-1] ?? ''
    letters += Array.from(lastName)[0] ?? ''
  }
  return letters.toUpperCase()
})
</script>

<template>
  <span aria-hidden="true" class="inline-grid shrink-0 place-items-center font-semibold"
    :class="[tint, workspace ? 'size-10 rounded-md text-sm' : 'size-7 rounded-full text-xs']">
    {{ initials }}
  </span>
</template>
