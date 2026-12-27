import { createApp } from 'vue'
import PrimeVue from 'primevue/config'
import ConfirmationService from 'primevue/confirmationservice'
import ToastService from 'primevue/toastservice'
import { definePreset } from '@primevue/themes'
import Aura from '@primevue/themes/aura'
import './assets/main.css'
import App from './App.vue'
import { pinia } from './stores'
import { router } from './router'
import { installAuthInterceptors } from './services/authInterceptors'

const ShopSpherePreset = definePreset(Aura, {
  semantic: {
    primary: {
      50: '{blue.50}',
      500: '{blue.500}',
      950: '{blue.950}',
    },
  },
})

installAuthInterceptors()

createApp(App)
  .use(pinia)
  .use(router)
  .use(ToastService)
  .use(ConfirmationService)
  .use(PrimeVue, {
    theme: {
      preset: ShopSpherePreset,
      options: {
        darkModeSelector: 'none',
        cssLayer: {
          name: 'primevue',
          order: 'theme, base, primevue, components, utilities',
        },
      },
    },
  })
  .mount('#app')
