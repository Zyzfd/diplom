<script setup>
import { ref, onBeforeMount } from 'vue'
import router from '../router'
import axios from 'axios'
import Button from 'primevue/button'
import InputText from 'primevue/inputtext'
import ScrollPanel from 'primevue/scrollpanel'

const props = defineProps(['pcId'])

const userId = ref(localStorage.getItem('userId'))

const visible = ref(true)
const programList = ref('')
const customCommand = ref()
const Pc = ref()

onBeforeMount(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  updateData()
})

function updateData() {
  axios.get('/statistic/' + props.pcId).then((response) => {
    Pc.value = response.data
    console.log(response.data)
  })
}

async function powerOffPc() {
  let payload = {
    command: 'poweroff',
    pcIds: props.pcId,
  }
  axios({
    url: '/command/?command=poweroff&pcId=' + props.pcId,
    method: 'get',
    data: payload,
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      updateData()
    })
}

async function powerOnPc() {
  axios({
    url: '/command/?command=poweron&pcId=' + props.pcId,
    method: 'get',
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      updateData()
    })
}

async function getProgramList() {
  axios({
    url: '/command/?command=getApplications&pcId=' + props.pcId,
    method: 'get',
  })
    .then((response) => {
      console.log(response)
      programList.value = response.data.result
    })
    .finally(() => {
      updateData()
    })
}

async function customCommandPc() {
  axios({
    url:
      '/command/custom?command=' +
      customCommand.value +
      '&pcId=' +
      props.pcId +
      '&userId=' +
      userId.value,
    method: 'get',
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      updateData()
    })
}
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">Компьютер {{ Pc.name }}</h1>
    </div>
    <div class="main-content-body">
      <div>
        <p>IP адресс: {{ Pc.ip }}</p>
        <p>MAC адресс: {{ Pc.mac }}</p>
        <p>Операционная система: {{ Pc.os }}</p>
        <div v-if="Pc.alive" class="pcPowerStatus">
          <p>Статус: Включен</p>
          <span class="pi pi-power-off" style="color: var(--p-primary-color)"></span>
        </div>
        <div v-else class="pcPowerStatus">
          <p>Статус: Выключен</p>
          <span class="pi pi-power-off"></span>
        </div>
      </div>
      <div class="main-content-body-button-group">
        <Button class="poweronButton" @click="powerOnPc" label="Включить" />
        <Button class="poweroffButton" @click="powerOffPc" severity="danger" label="Выключить" />
      </div>
      <div class="customCommandBlock">
        <label for="customCommandInput" class="font-semibold">Произвольная команда</label>
        <InputText
          id="customCommandInput"
          class="flex-end"
          autocomplete="off"
          v-model="customCommand"
        />
        <Button class="customCommandSendButton" @click="customCommandPc" label="Отправить" />
      </div>
      <div class="programListBlock">
        <Button class="getProgramListButton" @click="getProgramList" label="Получить список ПО" />
        <ScrollPanel style="width: 100%; height: 90%">
          <p style="white-space: pre-line">
            {{ programList }}
          </p>
        </ScrollPanel>
      </div>
    </div>
  </div>
</template>

<style scoped>
.main-content {
  justify-items: center;
}

.main-content-title {
  font-size: 2.5rem;
  margin: 5rem;
}

.main-content-body {
  margin: 2.5rem;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1.5rem;
}

.main-content-table-container {
  width: 100%;
}

.grouptask-button {
  max-width: 15rem;
}

.main-content-body-button-group {
  display: flex;
  gap: 20px;
  margin-bottom: 1rem;
}

.flex {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.flex-direction-column {
  flex-direction: column;
}

.pcPowerStatus {
  display: flex;
  align-items: center;
  gap: 10px;
  justify-items: flex-start;
}

.customCommandBlock {
  display: flex;
  align-items: center;
  gap: 10px;
}

.programListBlock {
  display: flex;
  height: 40rem;
  width: 35rem;
  flex-direction: column;
}

.getProgramListButton {
  width: 100%;
  height: 3rem;
}
</style>
