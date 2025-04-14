import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/computerlist',
      name: 'computerlist',
      component: () => import('../views/ComputerList.vue'),
      alias: ['/'],
    },
    {
      path: '/login',
      name: 'login',
      component: () => import('../components/Login.vue'),
    },
    {
      path: '/register',
      name: 'register',
      component: () => import('../components/Register.vue'),
    },
    {
      path: '/user-edit',
      name: 'user-edit',
      component: () => import('../components/UserEdit.vue'),
    },
    // {
    //   path: '/web-resources',
    //   name: 'web-resources',
    //   component: () => import('../views/WebResources.vue'),
    // },
    {
      path: '/monitoring-data',
      name: 'monitoring-data',
      component: () => import('../views/MonData.vue'),
    },
    {
      path: '/alerting-rules',
      name: 'alerting-rules',
      component: () => import('../views/AlertingRules.vue'),
    },
  ],
})

export default router
