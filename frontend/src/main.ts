import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { definePreset } from '@primeuix/themes'
import Aura from '@primeuix/themes/aura'
import PrimeVue from 'primevue/config'
import ConfirmationService from 'primevue/confirmationservice'
import ToastService from 'primevue/toastservice'
import '@fontsource-variable/geist'
import 'primeicons/primeicons.css'
import App from './App.vue'
import router, { setupAuth } from './router'

const focusRing = { width: '2px', style: 'solid', color: '{primary.color}', offset: '2px', shadow: 'none' }

const shades = [50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 950]

const preset = definePreset(Aura, {
  semantic: {
    primary: {
      ...Object.fromEntries(shades.map(n => [n, 'light-dark({teal.' + n + '}, {stone.' + n + '})'])),
      color: 'var(--color-accent)',
      hoverColor: 'var(--color-accent-hover)',
      activeColor: 'var(--color-accent-active)',
      contrastColor: 'var(--color-accent-contrast)',
    },
    surface: {
      0: 'var(--surface-zero)',
      ...Object.fromEntries(shades.map(n => [n, 'light-dark(var(--sand-' + n + '), {stone.' + n + '})'])),
    },
    text: { color: 'var(--color-text)', mutedColor: 'var(--color-muted-copy)' },
    content: {
      background: 'var(--color-surface)', borderColor: 'var(--color-border)',
      hoverBackground: 'var(--color-row-hover)',
    },
    highlight: {
      background: 'var(--color-accent-soft)', color: 'var(--color-accent)',
      focusBackground: 'light-dark(var(--color-accent-soft), var(--color-border))', focusColor: 'var(--color-accent)',
    },
    focusRing,
    formField: { focusRing, color: 'var(--color-text)', placeholderColor: 'var(--color-muted-copy)', borderRadius: '6px' },
    overlay: { modal: { borderRadius: '6px', borderColor: 'var(--color-border)', shadow: 'none' } },
  },
  components: {
    progressspinner: { root: {
      colorOne: '{primary.color}', colorTwo: '{primary.color}',
      colorThree: '{primary.color}', colorFour: '{primary.color}',
    } },
    toast: {
      info: {
        ...Aura.components?.toast?.secondary,
        color: 'light-dark(var(--color-accent), {surface.300})',
        background: 'var(--color-accent-soft)',
      },
    },
    tag: { root: { fontWeight: '600' } },
  },
})

const app = createApp(App)
app.use(createPinia())
setupAuth()
app.use(router)
app.use(PrimeVue, {
  license: import.meta.env.VITE_PRIMEVUE_LICENSE,
  theme: {
    preset,
    options: {
      darkModeSelector: '.app-dark',
      cssLayer: { name: 'primevue', order: 'theme, base, primevue, components, utilities' },
    },
  },
})
app.use(ConfirmationService)
app.use(ToastService)
app.mount('#app')
