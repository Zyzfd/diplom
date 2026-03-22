<template>
  <div class="actions card">
    <div class="left">
      <div class="field">
        <label>Произвольная команда</label>
        <input v-model="customCommand" placeholder="Например: hostname" />
      </div>
    </div>
    <div class="buttons">
      <button class="btn secondary" :disabled="!hasSelection" @click="refresh">
        Обновить
      </button>
      <button class="btn" :disabled="!hasSelection" @click="runBatch('update')">
        Обновить системы
      </button>
      <button class="btn secondary" :disabled="!hasSelection || clientUpdateLoading" @click="runBatchClientUpdate">
        {{ clientUpdateLoading ? 'Обновляю ClientMachine...' : 'Обновить ClientMachine' }}
      </button>
      <button class="btn secondary" :disabled="!hasSelection" @click="runBatch('reboot')">
        Перезагрузить
      </button>
      <button class="btn secondary" :disabled="!hasSelection" @click="runBatchWake">
        Включить (WOL)
      </button>
      <button class="btn destructive" :disabled="!hasSelection" @click="runBatch('poweroff')">
        Выключить
      </button>
      <button class="btn destructive" :disabled="!hasSelection" @click="runBatchDelete">
        Удалить
      </button>
      <button class="btn secondary" :disabled="!hasSelection" @click="runBatch('getApplications')">
        Запросить ПО
      </button>
      <button class="btn" :disabled="!customCommand || !hasSelection" @click="runBatchCustom">
        Отправить команду
      </button>
    </div>
  </div>

  <PcTree
    :groups="groups"
    :selected="selectedIds"
    :allow-group-delete="true"
    :deleting-group-id="deletingGroupId"
    @toggle="toggleSelect"
    @toggle-group="toggleGroup"
    @delete-group="removeGroup"
  />

  <p v-if="error" class="error">{{ error }}</p>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import PcTree from '@/components/PcTree.vue';
import { deleteGroup, deletePc, fetchGroups, triggerClientUpdate, wakePc } from '@/api/pcs';
import { runBatchCommand, runBatchCustomCommand } from '@/api/commands';
import { useAuthStore } from '@/stores/auth';

const groups = ref([]);
const selectedIds = ref([]);
const customCommand = ref('');
const error = ref('');
const loading = ref(false);
const clientUpdateLoading = ref(false);
const deletingGroupId = ref(null);
const auth = useAuthStore();

const hasSelection = computed(() => selectedIds.value.length > 0);

const load = async () => {
  loading.value = true;
  error.value = '';
  try {
    groups.value = await fetchGroups();
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить группы';
  } finally {
    loading.value = false;
  }
};

onMounted(load);

const toggleSelect = (id) => {
  if (selectedIds.value.includes(id)) {
    selectedIds.value = selectedIds.value.filter((x) => x !== id);
  } else {
    selectedIds.value = [...selectedIds.value, id];
  }
};

const toggleGroup = (ids, alreadyAll) => {
  if (!ids?.length) return;
  if (alreadyAll) {
    selectedIds.value = selectedIds.value.filter((id) => !ids.includes(id));
  } else {
    const merged = new Set([...selectedIds.value, ...ids]);
    selectedIds.value = Array.from(merged);
  }
};

const runBatch = async (cmd) => {
  if (!hasSelection.value) return;
  error.value = '';
  try {
    await runBatchCommand(cmd, selectedIds.value);
  } catch (e) {
    error.value = e.message || 'Ошибка при выполнении команды';
  }
};

const runBatchCustom = async () => {
  if (!hasSelection.value || !customCommand.value) return;
  error.value = '';
  try {
    await runBatchCustomCommand(customCommand.value, selectedIds.value, auth.user?.id);
    customCommand.value = '';
  } catch (e) {
    error.value = e.message || 'Ошибка при отправке кастомной команды';
  }
};

const runBatchWake = async () => {
  if (!hasSelection.value) return;
  error.value = '';
  try {
    await Promise.all(selectedIds.value.map((id) => wakePc(id)));
  } catch (e) {
    error.value = e.message || 'Ошибка при отправке WOL';
  }
};

const runBatchClientUpdate = async () => {
  if (!hasSelection.value || clientUpdateLoading.value) return;
  const confirmed = window.confirm(
    `Запустить обновление ClientMachine на выбранных ПК (${selectedIds.value.length})?`
  );
  if (!confirmed) return;
  error.value = '';
  clientUpdateLoading.value = true;
  try {
    await Promise.all(selectedIds.value.map((id) => triggerClientUpdate(id)));
  } catch (e) {
    error.value = e.message || 'Ошибка при запуске обновления ClientMachine';
  } finally {
    clientUpdateLoading.value = false;
  }
};

const runBatchDelete = async () => {
  if (!hasSelection.value) return;
  const confirmed = window.confirm(
    `Удалить выбранные ПК (${selectedIds.value.length}) из системы? Это действие необратимо.`
  );
  if (!confirmed) return;
  error.value = '';
  try {
    await Promise.all(selectedIds.value.map((id) => deletePc(id)));
    selectedIds.value = [];
    await load();
  } catch (e) {
    error.value = e.message || 'Ошибка при удалении ПК';
  }
};

const removeGroup = async (group) => {
  if (!group?.id) return;
  const pcIds = group.pcs?.map((pc) => pc.id) || [];
  const confirmed = window.confirm(
    `Удалить группу "${group.name}" и все ПК в ней (${pcIds.length})? Это действие необратимо.`
  );
  if (!confirmed) return;
  error.value = '';
  deletingGroupId.value = group.id;
  try {
    await deleteGroup(group.id);
    selectedIds.value = selectedIds.value.filter((id) => !pcIds.includes(id));
    await load();
  } catch (e) {
    error.value = e.message || 'Ошибка при удалении группы';
  } finally {
    deletingGroupId.value = null;
  }
};

const refresh = () => load();
</script>

<style scoped>
.actions {
  display: flex;
  gap: 14px;
  align-items: flex-end;
  flex-wrap: wrap;
  justify-content: space-between;
}
.left { flex: 1; min-width: 240px; }
.buttons { display: flex; gap: 10px; flex-wrap: wrap; justify-content: flex-end; }
.error { color: var(--danger); }

@media (max-width: 640px) {
  .actions { flex-direction: column; align-items: stretch; }
  .buttons { width: 100%; justify-content: stretch; }
  .buttons .btn { flex: 1 1 100%; }
}
</style>
