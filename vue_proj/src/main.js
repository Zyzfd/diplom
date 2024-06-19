import { createApp } from 'vue'
import { createRouter, createWebHistory } from 'vue-router'
import App from './App.vue'
import print from 'vue3-print-nb'
import Index from './pages/Index.vue'
import Machines from './pages/Machines.vue'
import Machine from './pages/Machine.vue'
import StatisticTime from './pages/StatisticTime.vue'
import StatisticRegistration from './pages/StatisticRegistration.vue'
import Profile from './pages/Profile.vue'
import Login from './pages/Login.vue'
import Registration from './pages/Registration.vue'

const routes = [
    { path: '/', redirect: '/index' },
    { path: '/index', component: Index},
    { path: '/machines', component: Machines},
    { path: '/machine/:id', component: Machine},
    { path: '/stats-time', component: StatisticTime},
    { path: '/stats-reg', component: StatisticRegistration},
    { path: '/profile', component: Profile},
    { path: '/login', component: Login},
    { path: '/registration', component: Registration}
]

const router = createRouter({
    history: createWebHistory(),
    linkActiveClass: 'active',
    routes
})

const app = createApp(App)
app.use(print)
app.use(router)
app.mount('#app')
