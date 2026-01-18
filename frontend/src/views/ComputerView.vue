<script setup>
import PCComponent from '../components/PCComponent.vue'
const props = defineProps(['pcId'])
</script>

<template>
  <PCComponent :pcId="props.pcId" />
</template>
