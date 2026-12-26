<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import Message from 'primevue/message'
import Skeleton from 'primevue/skeleton'
import PageHeader from '@/components/PageHeader.vue'
import AuthLayout from '@/layouts/AuthLayout.vue'
import { apiError } from '@/api/client'
import { acceptInvitation, previewInvitation } from '@/api/invitations'
import { roleLabels } from '@/api/workspaces'
import type { ApiError } from '@/types/common'
import type { InvitationPreview } from '@/types/invitation'

const props = defineProps<{ token: string }>()
const router = useRouter()
const preview = ref<InvitationPreview | null>(null)
const pending = ref(false)
const error = ref<ApiError | null>(null)

async function load() {
  preview.value = null
  error.value = null
  try {
    preview.value = await previewInvitation(props.token)
  } catch (failure) {
    error.value = apiError(failure)
  }
}

async function accept() {
  if (pending.value) return
  pending.value = true
  try {
    const joined = await acceptInvitation(props.token)
    await router.replace(`/w/${joined.slug}`)
  } catch (failure) {
    error.value = apiError(failure)
  } finally {
    pending.value = false
  }
}

void load()
</script>

<template>
  <AuthLayout>
    <div class="flex flex-col gap-3">
      <template v-if="error">
        <PageHeader title="Invitation unavailable" subtitle="Check your invitation link or ask for a new one." />
        <Message severity="error">{{ error.fieldErrors.token ?? error.message }}</Message>
        <Button v-if="error.code === 'NETWORK_ERROR'" label="Try again" @click="load" />
      </template>
      <template v-else-if="preview">
        <PageHeader :title="`Join ${preview.workspaceName}?`" :subtitle="`You’ve been invited as an ${roleLabels[preview.role]}.`" />
        <Button label="Accept invitation" :loading="pending" :disabled="pending" @click="accept" />
      </template>
      <Skeleton v-else height="5rem" />
      <RouterLink v-if="!pending" replace to="/workspaces" class="text-center font-medium text-accent hover:text-accent-hover hover:underline">
        Back to workspaces
      </RouterLink>
    </div>
  </AuthLayout>
</template>
