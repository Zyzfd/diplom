<template>
  <component
    :is="isAuth ? AuthLayout : MainLayout"
    v-bind="layoutProps"
    class="app-wrapper"
  >
    <RouterView />
  </component>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import MainLayout from '@/layouts/MainLayout.vue';
import AuthLayout from '@/layouts/AuthLayout.vue';

const route = useRoute();
const isAuth = computed(() => route.meta?.layout === 'auth');
const layoutProps = computed(() => ({
  title: route.meta?.title || 'Обзор',
  subtitle: route.meta?.subtitle || ''
}));
</script>

<style scoped>
.app-wrapper { min-height: 100vh; }
</style>
