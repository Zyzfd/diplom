<script setup>
import Menu from 'primevue/menu'
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import 'primeicons/primeicons.css'

const router = useRouter()
const items = ref([
  {
    label: 'Дашборд',
    icon: 'pi pi-home',
    command: () => {
      router.push('/dashboard')
    },
  },
  {
    label: 'Web-ресурсы',
    icon: 'pi pi-objects-column',
    command: () => {
      router.push('/web-resources')
    },
  },
  {
    label: 'Данные мониторинга',
    icon: 'pi pi-database',
    command: () => {
      router.push('/monitoring-data')
    },
  },
  {
    label: 'Правила оповещения',
    icon: 'pi pi-bell',
    command: () => {
      router.push('/alerting-rules')
    },
  },
  {
    label: 'Редактирование профиля',
    icon: 'pi pi-user-edit',
    command: () => {
      router.push('/user-edit')
    },
  },
  {
    label: 'Выход',
    icon: 'pi pi-sign-out',
    command: () => {
      localStorage.removeItem('userId')
      router.push('/login')
    },
  },
])
</script>

<template>
  <Menu
    :model="items"
    :style="{ 'min-width': '5vh', '--p-menu-list-gap': '2.5rem', 'min-height': '100vh' }"
  >
    <template #item="{ item, props }">
      <router-link v-if="item.route" v-slot="{ href, navigate }" :to="item.route" custom>
        <a v-ripple :href="href" v-bind="props.action" @click="navigate">
          <span :class="item.icon" :style="{ 'font-size': '2rem' }" />
        </a>
      </router-link>
      <a v-else v-ripple :href="item.url" :target="item.target" v-bind="props.action">
        <span :class="item.icon" :style="{ 'font-size': '2rem' }" />
      </a>
    </template>
  </Menu>
</template>

<style>
.p-menu-list {
  justify-content: center;
  height: 99vh;
}
</style>
