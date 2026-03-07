<template>
  <div class="grid-2">
    <div class="card">
      <header class="card-head">
        <div>
          <div class="overline">Основная информация</div>
          <h2>{{ pc?.name }}</h2>
        </div>
        <StatusPill :alive="pc?.alive" />
      </header>
      <div class="info-list">
        <div><span class="label">IP</span><span>{{ pc?.ip }}</span></div>
        <div><span class="label">MAC</span><span>{{ pc?.mac }}</span></div>
        <div><span class="label">ОС</span><span>{{ pc?.os }}</span></div>
        <div><span class="label">Группа</span><span>{{ pc?.pcGroup?.name }}</span></div>
      </div>
      <div class="actions">
        <button class="btn" @click="sendCommand('update')">Обновить систему</button>
        <button class="btn secondary" @click="sendCommand('reboot')">Перезагрузить</button>
        <button class="btn secondary" @click="wake">Включить (WOL)</button>
        <button class="btn destructive" @click="sendCommand('poweroff')">Выключить</button>
        <button class="btn destructive ghost-danger" :disabled="deleteLoading" @click="removePc">
          {{ deleteLoading ? 'Удаление...' : 'Удалить ПК' }}
        </button>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <div>
          <div class="overline">Удаленная команда</div>
          <h2>Свой скрипт</h2>
        </div>
      </div>
      <div class="field">
        <label>Команда</label>
        <textarea v-model="customCommand" rows="3" placeholder="Например: df -h" />
      </div>
      <button class="btn send-btn" :disabled="!customCommand" @click="sendCustom">Отправить</button>
      <p v-if="commandResult" class="result-label">Результат:</p>
      <code v-if="commandResult" class="pre">{{ commandResult }}</code>
    </div>
  </div>

  <div class="card">
    <div class="card-head">
      <div>
        <div class="overline">Установленные программы</div>
        <h2>ПО на ПК</h2>
      </div>
      <button class="btn secondary" :disabled="programsLoading" @click="togglePrograms">
        {{ showPrograms ? 'Скрыть список' : 'Показать / обновить' }}
      </button>
    </div>
    <table v-if="showPrograms" class="table">
      <thead>
        <tr>
          <th>Название</th>
          <th>Версия</th>
          <th>Источник</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="program in programs" :key="program.id">
          <td>{{ program.name }}</td>
          <td>{{ program.version }}</td>
          <td><span class="chip">{{ program.installSource }}</span></td>
        </tr>
        <tr v-if="!programsLoaded">
          <td colspan="3" style="color: var(--muted);">Нажмите кнопку выше, чтобы загрузить список ПО.</td>
        </tr>
        <tr v-else-if="!programs.length">
          <td colspan="3" style="color: var(--muted);">Нет данных. Запросите ПО.</td>
        </tr>
      </tbody>
    </table>
  </div>

  <p v-if="error" class="error">{{ error }}</p>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import StatusPill from '@/components/StatusPill.vue';
import { deletePc, fetchPc, fetchPrograms, wakePc } from '@/api/pcs';
import { runCommand, runCustomCommand } from '@/api/commands';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const pc = ref(null);
const programs = ref([]);
const programsLoaded = ref(false);
const programsLoading = ref(false);
const showPrograms = ref(false);
const customCommand = ref('');
const commandResult = ref('');
const error = ref('');
const deleteLoading = ref(false);

const pcId = () => Number(route.params.id);

const loadPc = async () => {
  error.value = '';
  try {
    pc.value = await fetchPc(pcId());
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить ПК';
  }
};

const loadPrograms = async () => {
  programsLoading.value = true;
  try {
    programs.value = await fetchPrograms(pcId());
    programsLoaded.value = true;
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить ПО';
    programsLoaded.value = true;
  } finally {
    programsLoading.value = false;
  }
};

const sendCommand = async (cmd) => {
  error.value = '';
  try {
    const raw = await runCommand(cmd, pcId());
    commandResult.value = formatResult(raw);
    await loadPc();
  } catch (e) {
    error.value = e.message || 'Команда не выполнена';
  }
};

const sendCustom = async () => {
  if (!customCommand.value) return;
  error.value = '';
  try {
    const raw = await runCustomCommand(customCommand.value, pcId(), auth.user?.id);
    commandResult.value = formatResult(raw);
    customCommand.value = '';
  } catch (e) {
    error.value = e.message || 'Не удалось отправить команду';
  }
};

const formatResult = (payload) => {
  if (!payload) return '';
  const replaceNewlines = (val) =>
    typeof val === 'string' ? val.replace(/\\n/g, '\n') : val;
  try {
    const parsed = typeof payload === 'string' ? JSON.parse(payload) : payload;
    const res = parsed?.result ?? parsed;
    const normalized = replaceNewlines(res);
    return typeof normalized === 'string'
      ? normalized
      : JSON.stringify(normalized, null, 2);
  } catch {
    return replaceNewlines(payload.toString ? payload.toString() : String(payload));
  }
};

onMounted(async () => {
  await loadPc();
});

watch(() => route.params.id, async () => {
  await loadPc();
  programs.value = [];
  programsLoaded.value = false;
  showPrograms.value = false;
});

const togglePrograms = async () => {
  if (showPrograms.value) {
    showPrograms.value = false;
    return;
  }
  await loadPrograms();
  showPrograms.value = true;
};

const wake = async () => {
  error.value = '';
  try {
    await wakePc(pcId());
    commandResult.value = 'WOL пакет отправлен.';
  } catch (e) {
    error.value = e.message || 'Не удалось отправить WOL';
  }
};

const removePc = async () => {
  if (!pc.value) return;
  const confirmed = window.confirm(
    `Удалить ПК "${pc.value.name}" из системы? Это действие необратимо.`
  );
  if (!confirmed) return;
  deleteLoading.value = true;
  error.value = '';
  try {
    await deletePc(pcId());
    router.push('/computers');
  } catch (e) {
    error.value = e.message || 'Не удалось удалить ПК';
  } finally {
    deleteLoading.value = false;
  }
};
</script>

<style scoped>
.card-head { display: flex; align-items: center; justify-content: space-between; }
.overline { color: var(--muted); text-transform: uppercase; font-size: 11px; letter-spacing: 0.08em; }
.info-list { display: grid; gap: 10px; margin: 14px 0; }
.info-list div { display: flex; justify-content: space-between; gap: 12px; }
.label { color: var(--muted); }
.actions { display: flex; gap: 10px; flex-wrap: wrap; }
.result-label { margin-top: 12px; color: var(--muted); }
.error { color: var(--danger); }
.send-btn { margin-top: 10px; }
.ghost-danger {
  background: rgba(255, 107, 107, 0.1);
  color: var(--danger);
  border: 1px solid rgba(255, 107, 107, 0.4);
}
</style>
