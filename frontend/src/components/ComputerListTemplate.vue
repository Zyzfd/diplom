<script setup>
import { ref, onMounted } from 'vue'
import router from '../router'
import axios from 'axios'
import TreeTable from 'primevue/treetable'
import Column from 'primevue/column'
import Button from 'primevue/button'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import PCComponent from '@/components/PCComponent.vue'

const content = ref()
const rawdata = ref()
const modalVisible = ref(false)
const modalVisibleEdit = ref(false)
const userId = ref(localStorage.getItem('userId'))

onMounted(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  updateData()
})

function updateData() {
  axios.get('/statistic/groups').then((response) => {
    rawdata.value = response.data
    content.value = rawComputerDataToTreeTableConverter(response.data)
  })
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
        id: data[catNum].id,
        name: data[catNum].name,
        ip: '',
        os: '',
        alive: '',
      },
      children: [],
    })
    for (let pcNum = 0; pcNum < data[catNum].pcs.length; pcNum++) {
      convertedData[catNum].children.push({
        key: catNum + '-' + pcNum,
        data: {
          id: data[catNum].pcs[pcNum].id,
          name: data[catNum].pcs[pcNum].name,
          ip: data[catNum].pcs[pcNum].ip,
          os: data[catNum].pcs[pcNum].os,
          alive: data[catNum].pcs[pcNum].alive,
        },
      })
    }
  }
  return convertedData
}

function getIdsForSelectedPcs() {
  let pcIds = []
  content.value.forEach((group) => {
    group.children.forEach((pc) => {
      if (pc.key in selectedPcs.value && selectedPcs.value[pc.key].checked) {
        pcIds.push(pc.data.id)
      }
    })
  })
  return pcIds
}

async function shutdownPcs() {
  let payload = {
    command: 'poweroff',
    pcIds: getIdsForSelectedPcs(),
  }
  axios({
    url: '/command/batch',
    method: 'post',
    data: payload,
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      modalVisible.value = false
      updateData()
    })
}

async function powerOnPcs() {
  let payload = {
    command: 'poweron',
    pcIds: getIdsForSelectedPcs(),
  }
  axios({
    url: '/command/batch',
    method: 'post',
    data: payload,
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      modalVisible.value = false
      updateData()
    })
}

async function customCommandPcs() {
  let payload = {
    command: customCommand.value,
    pcIds: getIdsForSelectedPcs(),
    userId: userId.value,
  }
  axios({
    url: '/command/batch/custom',
    method: 'post',
    data: payload,
  })
    .then((response) => {
      console.log(response)
    })
    .finally(() => {
      modalVisible.value = false
      updateData()
    })
}

const selectedPcs = ref()
const customCommand = ref()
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
        <TreeTable
          v-model:selectionKeys="selectedPcs"
          :value="content"
          selectionMode="checkbox"
          tableStyle="min-width: 50rem"
        >
          <Column field="name" header="Name" expander>
            <template #body="slotProps">
              <div v-if="slotProps.node.data.os">
                <RouterLink style="text-decoration: none" :to="`/pc/${slotProps.node.data.id}`">{{
                  slotProps.node.data.name
                }}</RouterLink>
              </div>
              <div v-else>
                {{ slotProps.node.data.name }}
              </div>
            </template>
          </Column>
          <Column field="ip" header="IP"></Column>
          <Column field="os" header="OS"></Column>
          <Column header="Alive">
            <template #body="slotProps">
              <div v-if="slotProps.node.data.alive" class="flex items-center">
                <span class="pi pi-power-off" style="color: var(--p-primary-color)"></span>
              </div>
              <div v-else-if="slotProps.node.data.alive === ''" class="flex items-center"></div>
              <div v-else class="flex items-center">
                <span class="pi pi-power-off"></span>
              </div>
            </template>
          </Column>
        </TreeTable>
      </div>
    </div>
  </div>

  <Dialog
    v-model:visible="modalVisible"
    modal
    header="Групповое действие"
    :style="{ width: '25rem' }"
  >
    <div class="flex items-center gap-4 mb-4">
      <Button type="button" label="Включить" severity="success" @click="powerOnPcs"></Button>
      <Button type="button" label="Выключить" severity="danger" @click="shutdownPcs"></Button>
    </div>
    <div class="flex flex-direction-column items-center gap-4 mb-4">
      <label for="customCommandInput" class="font-semibold">Произвольная команда</label>
      <InputText v-model="customCommand" id="customCommandInput" autocomplete="off" />
    </div>
    <Button type="button" label="Исполнить" severity="warn" @click="customCommandPcs"></Button>
  </Dialog>

  <!--   <Dialog -->
  <!--     v-model:visible="modalVisibleEdit" -->
  <!--     modal -->
  <!--     header="Изменить ресурс" -->
  <!--     :style="{ width: '25rem' }" -->
  <!--   > -->
  <!--     <div class="flex items-center gap-4 mb-4"> -->
  <!--       <label for="nameEdit" class="font-semibold">Название</label> -->
  <!--       <InputText v-model="editResourceName" id="nameEdit" autocomplete="off" /> -->
  <!--     </div> -->
  <!--     <div class="flex items-center"> -->
  <!--       <label for="urlEdit">URL</label> -->
  <!--       <InputText v-model="editResourceUrl" id="urlEdit" autocomplete="off" /> -->
  <!--     </div> -->
  <!--     <div class="flex justify-end gap-2"> -->
  <!--       <Button -->
  <!--         type="button" -->
  <!--         label="Закрыть" -->
  <!--         severity="secondary" -->
  <!--         @click="modalVisibleEdit = false" -->
  <!--       ></Button> -->
  <!--       <Button type="button" label="Удалить" severity="danger" @click="deleteResource"></Button> -->
  <!--       <Button type="button" label="Сохранить" @click="updateResource"></Button> -->
  <!--     </div> -->
  <!--   </Dialog> -->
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
</style>
