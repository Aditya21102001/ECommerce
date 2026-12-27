<script setup lang="ts">
import { RouterView } from 'vue-router'
import AppFooter from '../components/common/AppFooter.vue'
import AppNavbar from '../components/common/AppNavbar.vue'
import AppSidebar from '../components/common/AppSidebar.vue'
import type { NavigationItem, WorkspaceRole } from '../types/common'

defineProps<{
  workspace: WorkspaceRole
  sidebarItems: NavigationItem[]
}>()
</script>

<template>
  <div class="flex min-h-screen flex-col bg-slate-50 text-ink-950">
    <AppNavbar
      :section="`${workspace} workspace`"
      :items="sidebarItems"
    />
    <div
      class="mx-auto flex w-full max-w-7xl flex-1 flex-col gap-5 px-4 py-6 sm:px-6 md:flex-row md:gap-8 lg:px-8 lg:py-8"
    >
      <AppSidebar
        :heading="`${workspace} navigation`"
        :items="sidebarItems"
      />
      <main class="min-w-0 flex-1">
        <RouterView />
      </main>
    </div>
    <AppFooter />
  </div>
</template>
