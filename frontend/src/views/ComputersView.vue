<template>
  <div class="toolbar card">
    <div class="toolbar-head">
      <div>
        <div class="overline">Групповые действия</div>
        <h2 class="toolbar-title">Управление выбранными ПК</h2>
      </div>
      <span class="chip selection-chip">
        {{ hasSelection ? `Выбрано: ${selectedIds.length}` : 'Ничего не выбрано' }}
      </span>
    </div>

    <div class="toolbar-grid">
      <section class="action-card command-card">
        <div class="section-label">Произвольная команда</div>
        <div class="field">
          <label>Команда для выбранных ПК</label>
          <input v-model="customCommand" placeholder="Например: hostname" />
        </div>
        <div class="buttons">
          <button class="btn" :disabled="!customCommand || !hasSelection" @click="runBatchCustom">
            Отправить команду
          </button>
        </div>
      </section>

      <section class="action-card">
        <div class="section-label">Система</div>
        <div class="buttons">
          <button class="btn secondary" :disabled="loading" @click="refresh">
            Обновить список
          </button>
          <button class="btn" :disabled="!hasSelection" @click="runBatch('update')">
            Обновить систему
          </button>
          <button class="btn secondary" :disabled="!hasSelection" @click="runBatch('reboot')">
            Перезагрузить
          </button>
          <button class="btn secondary" :disabled="!hasSelection" @click="runBatchWake">
            Включить (WOL)
          </button>
          <button class="btn secondary danger-outline" :disabled="!hasSelection" @click="runBatch('poweroff')">
            Выключить
          </button>
        </div>
      </section>

      <section class="action-card">
        <div class="section-label">Агент для ПК и инвентаризация</div>
        <div class="buttons">
          <button class="btn secondary" :disabled="!hasSelection || clientUpdateLoading" @click="runBatchClientUpdate">
            {{ clientUpdateLoading ? 'Обновляю агент...' : 'Обновить агент для ПК' }}
          </button>
          <button class="btn secondary" :disabled="!hasSelection" @click="runBatch('getApplications')">
            Запросить ПО
          </button>
        </div>
      </section>

      <section class="action-card danger-card">
        <div class="section-label">Опасные действия</div>
        <p class="danger-copy">
          Используйте только для чистки инвентаря: выбранные ПК будут удалены из системы сразу.
        </p>
        <div class="buttons">
          <button class="btn secondary danger-outline" :disabled="!hasSelection" @click="runBatchDelete">
            Удалить выбранные ПК
          </button>
        </div>
      </section>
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

const groups = ref([]);
const selectedIds = ref([]);
const customCommand = ref('');
const error = ref('');
const loading = ref(false);
const clientUpdateLoading = ref(false);
const deletingGroupId = ref(null);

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
    await runBatchCustomCommand(customCommand.value, selectedIds.value);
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
    `Запустить обновление агента для ПК на выбранных ПК (${selectedIds.value.length})?`
  );
  if (!confirmed) return;
  error.value = '';
  clientUpdateLoading.value = true;
  try {
    await Promise.all(selectedIds.value.map((id) => triggerClientUpdate(id)));
  } catch (e) {
    error.value = e.message || 'Ошибка при запуске обновления агента для ПК';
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
.toolbar {
  display: grid;
  gap: 16px;
}
.toolbar-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}
.toolbar-title {
  margin: 4px 0 0;
  font-size: 22px;
}
.overline {
  color: var(--muted);
  text-transform: uppercase;
  font-size: 11px;
  letter-spacing: 0.08em;
}
.selection-chip {
  white-space: nowrap;
}
.toolbar-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 12px;
}
.action-card {
  display: grid;
  gap: 12px;
  padding: 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.06);
}
.command-card {
  grid-column: span 2;
}
.danger-card {
  border-color: rgba(255, 107, 107, 0.18);
  background: rgba(255, 107, 107, 0.03);
}
.section-label {
  color: var(--muted);
  font-size: 12px;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
.danger-copy {
  margin: -2px 0 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.45;
}
.buttons {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.buttons .btn {
  flex: 0 1 auto;
  min-width: 0;
  padding: 9px 12px;
  font-size: 13px;
}
.danger-outline {
  border-color: rgba(255, 107, 107, 0.45);
  color: #ff9f9f;
}
.error { color: var(--danger); }

@media (max-width: 900px) {
  .command-card {
    grid-column: span 1;
  }
}

@media (max-width: 640px) {
  .toolbar-head {
    flex-direction: column;
    align-items: stretch;
  }
  .buttons .btn {
    flex-basis: 100%;
  }
}
</style>
