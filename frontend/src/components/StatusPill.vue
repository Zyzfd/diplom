<template>
  <span class="badge" :class="state.class">
    <span class="dot" :style="{ background: state.color }"></span>
    {{ state.text }}
  </span>
</template>

<script setup>
import { computed } from 'vue';

const props = defineProps({
  alive: { type: Boolean, default: false }
});

const state = computed(() =>
  props.alive
    ? { text: 'В сети', color: '#66e5a0', class: 'success' }
    : { text: 'Выключен', color: '#ff6b6b', class: 'danger' }
);
</script>

<style scoped>
.dot {
  width: 8px;
  height: 8px;
  border-radius: 999px;
}
.badge { gap: 8px; }
</style>
