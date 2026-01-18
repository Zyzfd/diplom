<script setup>
import { RouterLink, RouterView } from 'vue-router'
import SideMenu from './components/SideMenu.vue'
</script>

<template>
  <div class="main-container">
    <header>
      <!-- <SideMenu /> -->
    </header>
    <main>
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.main-container {
  display: flex;
  flex-direction: row;
  min-height: 100vh;
}

header {
  line-height: 1.5;
  max-width: 10vh;
  display: flex;
  align-items: center;
}

main {
  width: 100%;
}
</style>
