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
const modalVisible = ref(false)
const modalVisibleEdit = ref(false)
const userId = ref(localStorage.getItem('userId'))

onMounted(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  updateData()
  getResources()
})

function updateData() {
  axios.get('/alerting-rule/?userId=' + userId.value).then((response) => {
    content.value = response.data
  })
}

function createAlertingRule() {
  axios
    .post('/alerting-rule/create', {
      name: newAlertingRuleName.value,
      status: newAlertingRuleStatus.value.value,
      speed: newAlertingRuleSpeed.value,
      tls: newAlertingRuleTls.value.value,
      resourceId: newAlertingRuleResource.value.id,
      userId: userId.value,
    })
    .then((response) => {
      console.log(response)
      modalVisible.value = false
      updateData()
    })
}

function openUpdateModal(id) {
  axios.get('/alerting-rule/' + id).then((response) => {
    console.log(response)
    alertingRule.value = response.data
    editAlertingRuleName.value = response.data.name
    editAlertingRuleStatus.value = statusSelectOptions.value.find(
      (option) => option.value === response.data.status,
    )
    editAlertingRuleSpeed.value = response.data.speed
    editAlertingRuleTls.value = statusSelectOptions.value.find(
      (option) => option.value === response.data.tls,
    )
    editAlertingRuleResource.value = response.data.resource
    modalVisibleEdit.value = true
  })
}

function updateAlertingRule() {
  axios
    .put('/alerting-rule/update', {
      id: alertingRule.value.id,
      name: editAlertingRuleName.value,
      status: editAlertingRuleStatus.value.value,
      speed: editAlertingRuleSpeed.value,
      tls: editAlertingRuleTls.value.value,
      resourceId: editAlertingRuleResource.value.id,
      userId: userId.value,
    })
    .then((response) => {
      console.log(response)
      modalVisibleEdit.value = false
      updateData()
    })
}

function deleteAlertingRule() {
  axios
    .delete('/alerting-rule/delete', {
      data: {
        id: alertingRule.value.id,
        name: editAlertingRuleName.value,
        status: editAlertingRuleStatus.value.value,
        speed: editAlertingRuleSpeed.value,
        tls: editAlertingRuleTls.value.value,
        resourceId: editAlertingRuleResource.value.id,
        userId: userId.value,
      },
    })
    .then((response) => {
      console.log(response)
      modalVisibleEdit.value = false
      updateData()
    })
}

function getResources() {
  axios.get('/resource/?userId=' + userId.value).then((response) => {
    resources.value = response.data
  })
}

const statusSelectOptions = ref([
  {
    name: 'UP',
    value: true,
  },
  {
    name: 'DOWN',
    value: false,
  },
])

const tlsSelectOptions = ref([
  {
    name: 'Учитывать',
    value: true,
  },
  {
    name: 'Не учитывать',
    value: false,
  },
])

const newAlertingRuleResource = ref()
const newAlertingRuleName = ref()
const newAlertingRuleStatus = ref()
const newAlertingRuleSpeed = ref()
const newAlertingRuleTls = ref()
const editAlertingRuleResource = ref()
const editAlertingRuleName = ref()
const editAlertingRuleStatus = ref()
const editAlertingRuleSpeed = ref()
const editAlertingRuleTls = ref()
const alertingRule = ref()
const resources = ref()
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">Правила оповещения</h1>
    </div>
    <div class="main-content-body">
      <div class="main-content-body-button-group">
        <Button class="add-button" @click="modalVisible = true" label="Добавить" />
      </div>

      <div class="main-content-table-container">
        <DataTable
          :value="content"
          paginator
          :rows="5"
          :rowsPerPageOptions="[5, 10, 20, 50]"
          tableStyle="min-width: 50rem"
        >
          <Column field="resource.name" header="Ресурс"></Column>
          <Column field="name" header="Название"></Column>
          <Column header="Статус">
            <template #body="slotProps">
              <p v-if="slotProps.data.status">UP</p>
              <p v-else>DOWN</p>
            </template>
          </Column>
          <Column field="speed" header="Макс. скорость ответа в мс."></Column>
          <Column header="SSL сертификат">
            <template #body="slotProps">
              <p v-if="slotProps.data.tls">Учитывается</p>
              <p v-else>Не учитывается</p>
            </template>
          </Column>
          <Column header="Изменить">
            <template #body="slotProps">
              <a
                class="pi pi-pencil"
                @click="openUpdateModal(slotProps.data.id)"
                style="text-decoration: none; cursor: pointer"
              ></a>
            </template>
          </Column>
        </DataTable>
      </div>
    </div>
  </div>

  <Dialog
    v-model:visible="modalVisible"
    modal
    header="Добавить правило оповещения"
    :style="{ width: '25rem' }"
  >
    <div class="flex items-center gap-4 mb-4">
      <label for="resource" class="font-semibold">Ресурс</label>
      <Select
        v-model="newAlertingRuleResource"
        :options="resources"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="resource"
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
    </div>
    <div class="flex items-center gap-4 mb-4">
      <label for="name" class="font-semibold">Название</label>
      <InputText v-model="newAlertingRuleName" id="name" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="status">Статус</label>
      <Select
        v-model="newAlertingRuleStatus"
        :options="statusSelectOptions"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="status"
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
    </div>
    <div class="flex items-center">
      <label for="speed">Макс. скорость в мс.</label>
      <InputText v-model="newAlertingRuleSpeed" id="speed" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="tls">SSL сертификат</label>
      <Select
        v-model="newAlertingRuleTls"
        :options="tlsSelectOptions"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="tls"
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
    </div>
    <div class="flex justify-end gap-2">
      <Button
        type="button"
        label="Закрыть"
        severity="secondary"
        @click="modalVisible = false"
      ></Button>
      <Button type="button" label="Сохранить" @click="createAlertingRule"></Button>
    </div>
  </Dialog>

  <Dialog
    v-model:visible="modalVisibleEdit"
    modal
    header="Изменить правило оповещения"
    :style="{ width: '25rem' }"
  >
    <div class="flex items-center gap-4 mb-4">
      <label for="resourceEdit" class="font-semibold">Ресурс</label>
      <Select
        v-model="editAlertingRuleResource"
        :options="resources"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="resourceEdit"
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
    </div>
    <div class="flex items-center gap-4 mb-4">
      <label for="nameEdit" class="font-semibold">Название</label>
      <InputText v-model="editAlertingRuleName" id="nameEdit" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="statusEdit">Статус</label>
      <Select
        v-model="editAlertingRuleStatus"
        :options="statusSelectOptions"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="statusEdit"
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
    </div>
    <div class="flex items-center">
      <label for="speedEdit">Макс. скорость в мс.</label>
      <InputText v-model="editAlertingRuleSpeed" id="speedEdit" autocomplete="off" />
    </div>
    <div class="flex items-center">
      <label for="tlsEdit">SSL сертификат</label>
      <Select
        v-model="editAlertingRuleTls"
        :options="tlsSelectOptions"
        filter
        optionLabel="name"
        class="w-full md:w-56 select-form"
        id="tlsEdit"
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
    </div>
    <div class="flex justify-end gap-2">
      <Button
        type="button"
        label="Закрыть"
        severity="secondary"
        @click="modalVisibleEdit = false"
      ></Button>
      <Button type="button" label="Удалить" severity="danger" @click="deleteAlertingRule"></Button>
      <Button type="button" label="Сохранить" @click="updateAlertingRule"></Button>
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

.select-form {
  min-width: 17rem;
}
</style>
(�� ~�!�}[e��uk7T$돱g ~�!�}[e��uk7T$돱g
