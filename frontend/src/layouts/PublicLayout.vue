<script setup lang="ts">
import { RouterView } from 'vue-router'
import AppFooter from '../components/common/AppFooter.vue'
import AppNavbar from '../components/common/AppNavbar.vue'

const publicNavigation = [{ label: 'Home', to: '/' }]
</script>

<template>
  <div class="flex min-h-screen flex-col bg-slate-50 text-ink-950">
    <AppNavbar
      section="Marketplace"
      :items="publicNavigation"
    />
    <main class="mx-auto w-full max-w-7xl flex-1 px-4 py-8 sm:px-6 sm:py-10 lg:px-8">
      <RouterView />
    </main>
    <AppFooter />
  </div>
</template>
