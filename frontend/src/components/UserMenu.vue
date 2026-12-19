<script setup lang="ts">
import UserAvatar from '@/components/UserAvatar.vue'
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import Button from 'primevue/button'
import Menu from 'primevue/menu'
import Message from 'primevue/message'
import { useAuthStore } from '@/stores/auth'
import type { ApiError } from '@/api/client'

const auth = useAuthStore()
const router = useRouter()
const menu = ref<InstanceType<typeof Menu>>()
const pending = ref(false)
const error = ref('')
const actions = [{ label: 'Logout', icon: 'pi pi-sign-out', command: logout }]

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
  <div class="relative">
    <Button
      severity="secondary"
      text
      aria-haspopup="menu"
      aria-controls="user-menu"
      title="User menu"
      :aria-label="`User menu for ${auth.user?.name}`"
      :loading="pending"
      :disabled="pending"
      @click="menu?.toggle($event)"
    >
      <UserAvatar :name="auth.user?.name ?? ''" />
      <span class="hidden max-w-40 truncate sm:inline">{{ auth.user?.name }}</span>
      <i class="pi pi-chevron-down text-xs text-muted-copy" aria-hidden="true"></i>
    </Button>
    <Menu id="user-menu" ref="menu" popup :model="actions" class="shadow-sm" />
    <Message v-if="error" class="absolute right-0 z-10 w-64" severity="error">{{ error }}</Message>
  </div>
</template>
