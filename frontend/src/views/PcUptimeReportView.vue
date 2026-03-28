<template>
  <div class="card controls">
    <div class="field group-select">
      <label for="groupId">Группа ПК</label>
      <select id="groupId" v-model.number="selectedGroupId" :disabled="groupsLoading || reportLoading">
        <option :value="null" disabled>Выберите группу</option>
        <option v-for="group in groups" :key="group.id" :value="group.id">
          {{ group.name }} ({{ group.pcs?.length || 0 }})
        </option>
      </select>
    </div>

    <div class="field datetime-field">
      <label for="dateFrom">С</label>
      <DateTimePicker
        input-id="dateFrom"
        v-model="dateFrom"
        :disabled="reportLoading"
        align="start"
      />
    </div>

    <div class="field datetime-field">
      <label for="dateTo">По</label>
      <DateTimePicker
        input-id="dateTo"
        v-model="dateTo"
        :disabled="reportLoading"
        align="end"
      />
    </div>

    <div class="actions">
      <button
        class="btn"
        :disabled="!selectedGroupId || !dateFrom || !dateTo || reportLoading"
        @click="loadReport"
      >
        {{ reportLoading ? 'Собираю отчет...' : 'Построить отчет' }}
      </button>
      <button class="btn secondary" :disabled="!report" @click="reset">Сбросить</button>
      <button class="btn secondary" :disabled="!report || exportLoading" @click="exportReport">
        {{ exportLoading ? 'Готовлю XLSX...' : 'Экспорт в XLSX' }}
      </button>
    </div>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <template v-if="report">
    <div class="stats grid-2">
      <article class="card stat">
        <div class="label">ПК в группе</div>
        <div class="value">{{ report.totalPcCount }}</div>
      </article>
      <article class="card stat">
        <div class="label">ПК с активностью</div>
        <div class="value">{{ report.pcsWithActivityCount }}</div>
      </article>
      <article class="card stat">
        <div class="label">Суммарно онлайн</div>
        <div class="value success">{{ formatMinutes(report.totalAliveMinutes) }}</div>
      </article>
      <article class="card stat">
        <div class="label">Период</div>
        <div class="value period">{{ formatDateTime(report.dateFrom) }} - {{ formatDateTime(report.dateTo) }}</div>
      </article>
    </div>

    <div class="card">
      <div class="report-table-wrap">
        <table class="table report-table">
        <colgroup>
          <col class="col-name" />
          <col class="col-total" />
          <col class="col-intervals" />
          <col class="col-first" />
          <col class="col-last" />
          <col class="col-state" />
        </colgroup>
        <thead>
          <tr>
            <th>ПК</th>
            <th>Онлайн</th>
            <th>Интервалы</th>
            <th>Первое появление</th>
            <th>Последнее появление</th>
            <th>Текущее состояние</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in report.pcs" :key="item.pcId">
            <td>
              <div class="pc-name">{{ item.pcName }}</div>
              <div class="pc-meta">{{ item.ip }} · {{ item.os }}</div>
            </td>
            <td>{{ formatMinutes(item.totalAliveMinutes) }}</td>
            <td>
              <details class="intervals-details" :open="item.intervalCount === 1 && item.totalAliveMinutes > 0">
                <summary>{{ item.intervalCount }}</summary>
                <ul v-if="item.intervals?.length" class="intervals-list">
                  <li v-for="(interval, index) in item.intervals" :key="`${item.pcId}-${index}`">
                    <span>{{ formatDateTime(interval.startedAt) }}</span>
                    <span class="arrow">→</span>
                    <span>{{ formatDateTime(interval.endedAt) }}</span>
                    <span class="duration">{{ formatMinutes(interval.aliveMinutes) }}</span>
                  </li>
                </ul>
                <p v-else class="empty-inline">Нет активности в диапазоне</p>
              </details>
            </td>
            <td>{{ item.firstSeenAt ? formatDateTime(item.firstSeenAt) : '—' }}</td>
            <td>{{ item.lastSeenAt ? formatDateTime(item.lastSeenAt) : '—' }}</td>
            <td>
              <span class="badge" :class="item.currentlyAlive ? 'success' : 'muted'">
                {{ item.currentlyAlive ? 'Сейчас онлайн' : 'Сейчас офлайн' }}
              </span>
            </td>
          </tr>
          <tr v-if="!report.pcs.length">
            <td colspan="6" class="empty">В выбранной группе нет компьютеров</td>
          </tr>
        </tbody>
        </table>
      </div>
    </div>
  </template>

  <div v-else-if="!groupsLoading" class="card empty-state">
    <p v-if="groups.length">Выберите группу и диапазон с датой и временем.</p>
    <p v-else>Группы не найдены. Сначала зарегистрируйте ПК.</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import DateTimePicker from '@/components/DateTimePicker.vue';
import { fetchGroups } from '@/api/pcs';
import { downloadPcUptimeReportXlsx, fetchPcUptimeReport } from '@/api/reports';

const groups = ref([]);
const selectedGroupId = ref(null);
const report = ref(null);
const groupsLoading = ref(false);
const reportLoading = ref(false);
const exportLoading = ref(false);
const error = ref('');

const now = new Date();
const dateTo = ref(toDateTimeLocalValue(now));
const dateFrom = ref(toDateTimeLocalValue(new Date(now.getTime() - 24 * 60 * 60 * 1000)));

function toDateTimeLocalValue(date) {
  const normalized = new Date(date.getTime() - date.getSeconds() * 1000 - date.getMilliseconds());
  const offset = normalized.getTimezoneOffset();
  const local = new Date(normalized.getTime() - offset * 60 * 1000);
  return local.toISOString().slice(0, 16);
}

const loadGroups = async () => {
  groupsLoading.value = true;
  error.value = '';
  try {
    groups.value = await fetchGroups();
    if (groups.value.length > 0) {
      selectedGroupId.value = groups.value[0].id;
    }
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить группы';
  } finally {
    groupsLoading.value = false;
  }
};

const loadReport = async () => {
  if (!selectedGroupId.value || !dateFrom.value || !dateTo.value) return;
  reportLoading.value = true;
  error.value = '';
  try {
    report.value = await fetchPcUptimeReport(selectedGroupId.value, dateFrom.value, dateTo.value);
  } catch (e) {
    error.value = e.message || 'Не удалось построить отчет';
  } finally {
    reportLoading.value = false;
  }
};

const reset = () => {
  report.value = null;
  error.value = '';
};

const exportReport = async () => {
  if (!report.value || exportLoading.value) return;
  exportLoading.value = true;
  error.value = '';
  try {
    await downloadPcUptimeReportXlsx(selectedGroupId.value, dateFrom.value, dateTo.value);
  } catch (e) {
    error.value = e.message || 'Не удалось выгрузить отчет в XLSX';
  } finally {
    exportLoading.value = false;
  }
};

const formatDateTime = (value) => {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return date.toLocaleString('ru-RU', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  });
};

const formatMinutes = (minutes) => {
  if (!minutes) return '0 мин';
  const total = Number(minutes);
  const hours = Math.floor(total / 60);
  const restMinutes = total % 60;
  if (!hours) return `${restMinutes} мин`;
  if (!restMinutes) return `${hours} ч`;
  return `${hours} ч ${restMinutes} мин`;
};

onMounted(loadGroups);
</script>

<style scoped>
.controls {
  display: flex;
  justify-content: space-between;
  align-items: end;
  gap: 14px;
  flex-wrap: wrap;
}

.group-select {
  min-width: 260px;
  flex: 1 1 260px;
}

.datetime-field {
  min-width: 220px;
  flex: 0 1 260px;
}

.stats {
  margin-top: 18px;
  margin-bottom: 18px;
}

.stat .label {
  color: var(--muted);
  font-size: 13px;
  margin-bottom: 8px;
}

.stat .value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.15;
}

.stat .value.success {
  color: var(--success);
}

.stat .value.period {
  font-size: 18px;
}

.report-table {
  table-layout: fixed;
}
.report-table-wrap {
  width: 100%;
  overflow-x: auto;
}

.report-table th,
.report-table td {
  vertical-align: top;
}

.col-name {
  width: 23%;
}

.col-total {
  width: 12%;
}

.col-intervals {
  width: 25%;
}

.col-first,
.col-last {
  width: 15%;
}

.col-state {
  width: 10%;
}

.pc-name {
  font-weight: 700;
}

.pc-meta {
  color: var(--muted);
  margin-top: 4px;
  font-size: 13px;
}

.intervals-details summary {
  cursor: pointer;
  color: var(--accent);
}

.intervals-list {
  list-style: none;
  padding: 8px 0 0;
  margin: 0;
  display: grid;
  gap: 8px;
}

.intervals-list li {
  display: grid;
  gap: 4px;
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: 10px;
}

.arrow {
  color: var(--muted);
}

.duration {
  color: var(--accent-2);
  font-weight: 600;
}

.empty-inline {
  margin-top: 8px;
  color: var(--muted);
}

.empty-state {
  margin-top: 18px;
}

@media (max-width: 1200px) {
  .report-table {
    display: block;
    overflow-x: auto;
  }
}

@media (max-width: 640px) {
  .stats {
    grid-template-columns: 1fr;
  }
  .group-select,
  .datetime-field {
    min-width: 0;
    flex: 1 1 100%;
  }
  .actions {
    width: 100%;
    display: grid;
    gap: 10px;
  }
  .actions .btn {
    width: 100%;
  }
}
</style>
