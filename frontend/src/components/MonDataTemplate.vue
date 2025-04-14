<script setup>
import { ref, onMounted } from 'vue'
import router from '../router'
import axios from 'axios'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import Select from 'primevue/select'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'

const content = ref()
const userId = ref(localStorage.getItem('userId'))

onMounted(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  updateData()
  getSelector1Data()
})

function updateData() {
  axios.get('/mondata/?userId=' + userId.value).then((response) => {
    content.value = response.data
  })
}

function filterMondata() {
  let resourceId = selectedOption1.value == null ? '' : selectedOption1.value.id
  let status = selectedOption2.value == null ? '' : selectedOption2.value.value
  axios
    .get(
      '/mondata/filter?userId=' + userId.value + '&resourceId=' + resourceId + '&status=' + status,
    )
    .then((response) => {
      content.value = response.data
    })
}

function getSelector1Data() {
  axios.get('/resource/?userId=' + userId.value).then((response) => {
    selectOptions1.value = response.data
  })
}

const digitDataFormat = (value) => {
  return Number(value) < 10 ? '0' + value : value
}

const selectOptions1 = ref()
const selectedOption1 = ref()
const selectOptions2 = ref([
  {
    name: 'UP',
    value: true,
  },
  {
    name: 'DOWN',
    value: false,
  },
])
const selectedOption2 = ref()
const newResourceName = ref()
const newResourceUrl = ref()
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">Данные мониторинга</h1>
    </div>
    <div class="main-content-body">
      <div class="main-content-body-button-group">
        <Select
          v-model="selectedOption1"
          :options="selectOptions1"
          filter
          optionLabel="name"
          placeholder="Web-ресурс"
        >
          <template #value="slotProps">
            <div v-if="slotProps.value" class="flex items-center">
              <div>{{ slotProps.value.name }}</div>
            </div>
            <span v-else>
              {{ slotProps.placeholder }}
            </span>
          </template>
          <template #option="slotProps">
            <div class="flex items-center">
              <div>{{ slotProps.option.name }}</div>
            </div>
          </template>
        </Select>

        <Select
          v-model="selectedOption2"
          :options="selectOptions2"
          filter
          optionLabel="name"
          placeholder="Статус"
        >
          <template #value="slotProps">
            <div v-if="slotProps.value" class="flex items-center">
              <div>{{ slotProps.value.name }}</div>
            </div>
            <span v-else>
              {{ slotProps.placeholder }}
            </span>
          </template>
          <template #option="slotProps">
            <div class="flex items-center">
              <div>{{ slotProps.option.name }}</div>
            </div>
          </template>
        </Select>

        <Button class="add-button" @click="filterMondata" label="Отфильтровать" />
      </div>

      <div class="main-content-table-container">
        <DataTable
          :value="content"
          paginator
          :rows="5"
          :rowsPerPageOptions="[5, 10, 20, 50]"
          tableStyle="min-width: 50rem"
        >
          <Column header="Дата" style="width: 20%">
            <template #body="slotProps">
              {{ digitDataFormat(slotProps.data.date[2]) }}.{{
                digitDataFormat(slotProps.data.date[1])
              }}.{{ digitDataFormat(slotProps.data.date[0]) }}
              {{ digitDataFormat(slotProps.data.date[3]) }}:{{
                digitDataFormat(slotProps.data.date[4])
              }}:{{ digitDataFormat(slotProps.data.date[5]) }}
            </template>
          </Column>
          <Column field="resource.name" header="Название" style="width: 25%"></Column>
          <Column header="Статус" style="width: 20%">
            <template #body="slotProps">
              <p v-if="slotProps.data.status">UP</p>
              <p v-else>DOWN</p>
            </template>
          </Column>
          <Column header="Скорость ответа (ms)" style="width: 15%">
            <template #body="slotProps">
              <p v-if="slotProps.data.speed < 999999999">{{ slotProps.data.speed }}</p>
              <p v-else>∞</p>
            </template>
          </Column>
          <Column field="tls" header="TLS сертификат" style="width: 20%"></Column>
        </DataTable>
      </div>
    </div>
  </div>
</template>

<style scoped>
.main-content {
  margin: 5rem;
}

.main-content-title {
  font-size: 2.5rem;
}

.main-content-body {
  margin: 2.5rem;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.main-content-table-container {
  width: 100%;
}

.add-button {
  max-width: 10rem;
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
</style>
