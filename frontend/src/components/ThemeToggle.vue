<script setup lang="ts">
import { computed } from 'vue'
import Button from 'primevue/button'
import { useTheme } from '@/composables/useTheme'

const { theme, setTheme } = useTheme()
const cycle = { light: 'dark', dark: 'system', system: 'light' } as const
const icons = { light: 'pi pi-sun', dark: 'pi pi-moon', system: 'pi pi-desktop' }
const label = computed(() => 'Theme: ' + theme.value + '. Switch to ' + cycle[theme.value])
</script>

<template>
  <Button
    text severity="secondary" :icon="icons[theme]"
    :aria-label="label" :title="label" @click="setTheme(cycle[theme])"
  />
</template>
