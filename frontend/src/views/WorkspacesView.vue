<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import { useAuthStore } from '@/stores/auth'
import type { ApiError } from '@/api/client'

const auth = useAuthStore()
const router = useRouter()
const pending = ref(false)
const error = ref('')

async function logout() {
  if (pending.value) return
  pending.value = true
  error.value = ''
  try {
    await auth.logout()
    await router.replace('/login')
  } catch (failure) {
    error.value = (failure as ApiError).message
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <main class="grid min-h-screen place-items-center bg-slate-50 p-6 text-sm text-slate-900">
    <div class="w-full max-w-sm rounded-lg border border-slate-200 bg-white p-6">
      <div class="flex items-center justify-between gap-4">
        <h1 class="min-w-0 text-xl font-semibold wrap-anywhere">{{ auth.user?.name }}</h1>
        <Button label="Logout" :loading="pending" :disabled="pending" @click="logout" />
      </div>
      <Message v-if="error" severity="error" class="mt-4">{{ error }}</Message>
    </div>
  </main>
</template>
