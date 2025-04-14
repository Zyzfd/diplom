import './assets/base.css'

import { createApp } from 'vue'
import axios from 'axios'
import App from './App.vue'
import router from './router'
import PrimeVue from 'primevue/config'
import Aura from '@primevue/themes/aura'

const app = createApp(App)

app.use(router)
app.use(PrimeVue, {
  theme: {
    preset: Aura,
  },
})

axios.defaults.baseURL = import.meta.env.VITE_API_URL
app.mount('#app')
