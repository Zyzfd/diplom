<script setup>
import { ref, onMounted } from 'vue'
import router from '../router'
import axios from 'axios'
import TreeTable from 'primevue/treetable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import Select from 'primevue/select'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import { Computers } from '@/dev/Computers'

const content = ref()
const modalVisible = ref(false)
const modalVisibleEdit = ref(false)
const userId = ref(localStorage.getItem('userId'))

onMounted(() => {
  //if (localStorage.getItem('userId') == null) {
  //  router.push('/login')
  //}
  updateData()
})

function updateData() {
  //axios.get('/resource/?userId=' + userId.value).then((response) => {
  //  content.value = response.data
  //})
  Computers.getTreeNodes().then(
    (data) => (content.value = rawComputerDataToTreeTableConverter(data)),
  )
}

function rawComputerDataToTreeTableConverter(data) {
  if (data.lenght == 0 || data == null) {
    return null
  }

  let convertedData = []
  for (let catNum = 0; catNum < data.length; catNum++) {
    convertedData.push({
      key: catNum,
      data: {
        name: data[catNum].category,
        ip: '',
        os: '',
        alive: '',
      },
      children: [],
    })
    for (let pcNum = 0; pcNum < data[catNum].items.length; pcNum++) {
      convertedData[catNum].children.push({
        key: catNum + '-' + pcNum,
        data: {
          name: data[catNum].items[pcNum].name,
          ip: data[catNum].items[pcNum].name,
          os: data[catNum].items[pcNum].os,
          alive: data[catNum].items[pcNum].alive,
        },
      })
    }
  }
  return convertedData
}

function createResource() {
  axios
    .post('/resource/create', {
      name: newResourceName.value,
      url: newResourceUrl.value,
      userId: userId.value,
    })
    .then((response) => {
      console.log(response)
      modalVisible.value = false
      updateData()
    })
}

function openUpdateModal(id) {
  axios.get('/resource/' + id).then((response) => {
    resource.value = response.data
    editResourceName.value = resource.value.name
    editResourceUrl.value = resource.value.url
    modalVisibleEdit.value = true
  })
}

function updateResource() {
  axios
    .put('/resource/', {
      id: resource.value.id,
      name: editResourceName.value,
      url: editResourceUrl.value,
      userId: userId.value,
    })
    .then((response) => {
      console.log(response)
      modalVisibleEdit.value = false
      updateData()
    })
}

function deleteResource() {
  axios
    .delete('/resource/delete', {
      data: {
        id: resource.value.id,
        name: editResourceName.value,
        url: editResourceUrl.value,
        userId: userId.value,
      },
    })
    .then((response) => {
      console.log(response)
      modalVisibleEdit.value = false
      updateData()
    })
}

const newResourceName = ref()
const newResourceUrl = ref()
const editResourceName = ref()
const editResourceUrl = ref()
const resource = ref()
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">Компьютеры</h1>
    </div>
    <div class="main-content-body">
      <div class="main-content-body-button-group">
        <Button class="grouptask-button" @click="modalVisible = true" label="Групповое действие" />
      </div>

      <div class="main-content-table-container">
        <TreeTable v-model:selectionKeys="selectedKey" :value="content" selectionMode="checkbox"
          tableStyle="min-width: 50rem">
          <Column field="name" header="Name" expander></Column>
          <Column field="ip" header="IP"></Column>
          <Column field="os" header="OS"></Column>
          <Column field="alive" header="Alive"></Column>
        </TreeTable>
      </div>
    </div>
  </div>

  <Dialog v-model:visible="modalVisible" modal header="Групповое действие" :style="{ width: '25rem' }">
    <div class="flex items-center gap-4 mb-4">
      <Button type="button" label="Включить" @click="false"></Button>
      <Button type="button" label="Выключить" @click="false"></Button>
    </div>
  </Dialog>

  <Dialog v-model:visible="modalVisibleEdit" modal header="Изменить ресурс" :style="{ width: '25rem' }">
    <div class="flex items-center gap-4 mb-4">
      <label for="nameEdit" class="font-semibold">Название</label>
      <InputText v-model="editResourceName" id="nameEdit" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="urlEdit">URL</label>
      <InputText v-model="editResourceUrl" id="urlEdit" autocomplete="off" />
    </div>
    <div class="flex justify-end gap-2">
      <Button type="button" label="Закрыть" severity="secondary" @click="modalVisibleEdit = false"></Button>
      <Button type="button" label="Удалить" severity="danger" @click="deleteResource"></Button>
      <Button type="button" label="Сохранить" @click="updateResource"></Button>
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
  align-items: flex-start;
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
</style>
