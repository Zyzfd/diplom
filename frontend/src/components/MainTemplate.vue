<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import DataTable from 'primevue/datatable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import Select from 'primevue/select'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'

const content = ref()
const modalVisible = ref(false)

onMounted(() => {
  updateData()
})

function updateData() {
  axios.get('/resource/?userId=1').then((response) => {
    content.value = response.data
  })
}

function createResource() {
  axios
    .post('/resource/create', {
      name: newResourceName.value,
      url: newResourceUrl.value,
      userId: 1,
    })
    .then((response) => {
      console.log(response)
      modalVisible.value = false
      updateData()
    })
}

const selectedOption1 = ref()
const selectedOption2 = ref()
const newResourceName = ref()
const newResourceUrl = ref()
const props = defineProps({
  pageName: String,
  selectOptions1: Object,
  selectOptions2: Object,
  selectName1: String,
  selectName2: String,
  buttonName: String,
  showSelect1: String,
  showSelect2: String,
})
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">{{ props.pageName }}</h1>
    </div>
    <div class="main-content-body">
      <div class="main-content-body-button-group">
        <Select
          v-if="props.showSelect1 == 'true'"
          v-model="selectedOption1"
          :options="selectOptions1"
          filter
          optionLabel="name"
          :placeholder="props.selectName1"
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
          v-if="props.showSelect2 == 'true'"
          v-model="selectedOption2"
          :options="selectOptions2"
          filter
          optionLabel="name"
          :placeholder="props.selectName2"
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

        <Button class="add-button" @click="modalVisible = true" :label="props.buttonName" />
      </div>

      <div class="main-content-table-container">
        <DataTable
          :value="content"
          paginator
          :rows="5"
          :rowsPerPageOptions="[5, 10, 20, 50]"
          tableStyle="min-width: 50rem"
        >
          <Column field="name" header="Name"></Column>
          <Column field="url" header="URL"></Column>
        </DataTable>
      </div>
    </div>
  </div>

  <Dialog v-model:visible="modalVisible" modal header="Добавить ресурс" :style="{ width: '25rem' }">
    <div class="flex items-center gap-4 mb-4">
      <label for="name" class="font-semibold">Название</label>
      <InputText v-model="newResourceName" id="name" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="url">URL</label>
      <InputText v-model="newResourceUrl" id="url" autocomplete="off" />
    </div>
    <div class="flex justify-end gap-2">
      <Button
        type="button"
        label="Cancel"
        severity="secondary"
        @click="modalVisible = false"
      ></Button>
      <Button type="button" label="Save" @click="createResource"></Button>
    </div>
  </Dialog>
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
