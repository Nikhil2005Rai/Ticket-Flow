import { computed, ref, watchEffect } from 'vue'
import type { Theme } from '@/types/common'

const root = document.documentElement
const initial = root.dataset.theme
const theme = ref<Theme>(initial === 'light' || initial === 'dark' ? initial : 'system')
const system = window.matchMedia('(prefers-color-scheme: dark)')
const systemDark = ref(system.matches)
const isDark = computed(() => theme.value === 'system' ? systemDark.value : theme.value === 'dark')

system.addEventListener('change', (event) => {
  systemDark.value = event.matches
})

watchEffect(() => {
  root.dataset.theme = theme.value
  root.classList.toggle('app-dark', isDark.value)
})

function setTheme(choice: Theme) {
  theme.value = choice
  localStorage.setItem('tf-theme', choice)
}

export function useTheme() {
  return { theme, isDark, setTheme }
}
