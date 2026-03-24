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
      <div class="datetime-shell">
        <svg class="datetime-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M8.25 3.75v3" />
          <path d="M15.75 3.75v3" />
          <path d="M3.75 9.75h16.5" />
          <path d="M5.25 6.75h13.5A1.5 1.5 0 0 1 20.25 8.25v10.5a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5V8.25a1.5 1.5 0 0 1 1.5-1.5Z" />
          <path d="M12 13.5v3l2.25 1.5" />
        </svg>
        <input id="dateFrom" v-model="dateFrom" type="datetime-local" :disabled="reportLoading" />
      </div>
    </div>

    <div class="field datetime-field">
      <label for="dateTo">По</label>
      <div class="datetime-shell">
        <svg class="datetime-icon" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M8.25 3.75v3" />
          <path d="M15.75 3.75v3" />
          <path d="M3.75 9.75h16.5" />
          <path d="M5.25 6.75h13.5A1.5 1.5 0 0 1 20.25 8.25v10.5a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5V8.25a1.5 1.5 0 0 1 1.5-1.5Z" />
          <path d="M12 13.5v3l2.25 1.5" />
        </svg>
        <input id="dateTo" v-model="dateTo" type="datetime-local" :disabled="reportLoading" />
      </div>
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
  </template>

  <div v-else-if="!groupsLoading" class="card empty-state">
    <p v-if="groups.length">Выберите группу и диапазон с датой и временем.</p>
    <p v-else>Группы не найдены. Сначала зарегистрируйте ПК.</p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { fetchGroups } from '@/api/pcs';
import { fetchPcUptimeReport } from '@/api/reports';

const groups = ref([]);
const selectedGroupId = ref(null);
const report = ref(null);
const groupsLoading = ref(false);
const reportLoading = ref(false);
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
}

.datetime-shell {
  position: relative;
  display: flex;
  align-items: center;
}

.datetime-shell input {
  padding-left: 44px;
  padding-right: 16px;
  min-height: 48px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.05), rgba(255, 255, 255, 0.025));
  border-color: rgba(123, 215, 255, 0.18);
  font-variant-numeric: tabular-nums;
}

.datetime-shell:focus-within input {
  border-color: rgba(92, 240, 199, 0.42);
  box-shadow: 0 0 0 4px rgba(92, 240, 199, 0.08);
}

.datetime-icon {
  position: absolute;
  left: 14px;
  width: 18px;
  height: 18px;
  color: var(--accent);
  stroke: currentColor;
  stroke-width: 1.8;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
  pointer-events: none;
  opacity: 0.92;
}

.datetime-shell input::-webkit-calendar-picker-indicator {
  cursor: pointer;
  filter: invert(90%) sepia(16%) saturate(471%) hue-rotate(105deg) brightness(101%) contrast(92%);
  opacity: 0.9;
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
</style>
