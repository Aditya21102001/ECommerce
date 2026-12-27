<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import Button from 'primevue/button'
import { useAuthStore } from '../../stores/authStore'
import { useAppToast } from '../../composables/useFeedback'
import type { NavigationItem } from '../../types/common'

withDefaults(
  defineProps<{
    items?: NavigationItem[]
    section?: string
  }>(),
  {
    items: () => [],
    section: 'Marketplace',
  },
)

const menuOpen = ref(false)
const authStore = useAuthStore()
const router = useRouter()
const toast = useAppToast()

function closeMenu(): void {
  menuOpen.value = false
}

function signOut(): void {
  authStore.logout()
  closeMenu()
  toast.info('You have been signed out.', 'Signed out')
  void router.replace({ name: 'home' }).catch((error: unknown) => {
    console.error('Unable to return to the home page after signing out.', error)
  })
}
</script>

<template>
  <header class="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur">
    <div
      class="mx-auto flex min-h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8"
    >
      <RouterLink
        class="shrink-0 text-xl font-bold tracking-tight text-ink-950"
        to="/"
      >
        ShopSphere
      </RouterLink>

      <div class="flex items-center gap-3">
        <span class="hidden rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-600 xl:inline-flex">
          {{ section }}
        </span>
        <div class="hidden items-center gap-3 md:flex">
          <template v-if="authStore.isAuthenticated">
            <span class="max-w-40 truncate text-sm font-medium text-slate-600">
              {{ authStore.user?.fullName }}
            </span>
            <Button
              type="button"
              label="Sign out"
              severity="secondary"
              variant="text"
              size="small"
              @click="signOut"
            />
          </template>
          <template v-else>
            <RouterLink
              to="/login"
              class="text-sm font-medium text-slate-600 hover:text-brand-700"
            >
              Sign in
            </RouterLink>
            <RouterLink
              to="/register/customer"
              class="rounded-lg bg-brand-600 px-3 py-2 text-sm font-semibold text-white transition hover:bg-brand-700"
            >
              Create account
            </RouterLink>
          </template>
        </div>
        <Button
          class="md:!hidden"
          type="button"
          :label="menuOpen ? 'Close' : 'Menu'"
          severity="secondary"
          variant="text"
          size="small"
          :aria-expanded="menuOpen"
          aria-controls="mobile-primary-navigation"
          @click="menuOpen = !menuOpen"
        />
      </div>
    </div>

    <nav
      v-if="menuOpen"
      id="mobile-primary-navigation"
      aria-label="Mobile primary navigation"
      class="max-h-[75vh] overflow-y-auto border-t border-slate-200 bg-white px-4 py-3 md:hidden"
    >
      <RouterLink
        v-for="item in items"
        :key="item.label"
        :to="item.to"
        class="block rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-100"
        exact-active-class="!text-brand-700"
        @click="closeMenu"
      >
        {{ item.label }}
      </RouterLink>
      <template v-if="authStore.isAuthenticated">
        <p class="mt-2 border-t border-slate-100 px-3 pt-3 text-sm text-slate-500">
          {{ authStore.user?.fullName }}
        </p>
        <Button
          type="button"
          label="Sign out"
          severity="secondary"
          variant="text"
          size="small"
          class="mt-1"
          @click="signOut"
        />
      </template>
      <template v-else>
        <RouterLink
          to="/login"
          class="block rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-100"
          @click="closeMenu"
        >
          Sign in
        </RouterLink>
        <RouterLink
          to="/register/customer"
          class="block rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-100"
          @click="closeMenu"
        >
          Customer registration
        </RouterLink>
        <RouterLink
          to="/register/seller"
          class="block rounded-lg px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-100"
          @click="closeMenu"
        >
          Seller registration
        </RouterLink>
      </template>
    </nav>
  </header>
</template>
