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
    <div class="actions">
      <button class="btn" :disabled="!selectedGroupId || reportLoading" @click="loadReport">
        {{ reportLoading ? 'Собираю отчет...' : 'Построить отчет' }}
      </button>
      <button class="btn secondary" :disabled="!report" @click="reset">
        Сбросить
      </button>
      <button class="btn secondary" :disabled="!report || exportLoading" @click="exportReport">
        {{ exportLoading ? 'Готовлю XLSX...' : 'Экспорт в XLSX' }}
      </button>
    </div>
  </div>

  <p v-if="error" class="error">{{ error }}</p>

  <template v-if="report">
    <div class="stats grid-2">
      <article class="card stat">
        <div class="label">Компьютеров в группе</div>
        <div class="value">{{ report.totalPcCount }}</div>
      </article>
      <article class="card stat">
        <div class="label">Уникальных ключей ПО</div>
        <div class="value">{{ report.totalProgramKeys }}</div>
      </article>
      <article class="card stat">
        <div class="label">Полностью идентичные</div>
        <div class="value success">{{ report.identicalProgramKeys }}</div>
      </article>
      <article class="card stat">
        <div class="label">Разные версии</div>
        <div class="value warning">{{ report.sameProgramDifferentVersionKeys }}</div>
      </article>
      <article class="card stat">
        <div class="label">Частично установленные</div>
        <div class="value danger">{{ report.partiallyInstalledProgramKeys }}</div>
      </article>
    </div>

    <div class="card filters">
      <div class="field search">
        <label for="search">Поиск по названию/источнику</label>
        <input id="search" v-model.trim="search" placeholder="Например: nginx, dpkg, winget" />
      </div>
      <div class="chips">
        <button class="chip-btn" :class="{ active: statusFilter === 'all' }" @click="statusFilter = 'all'">
          Все ({{ report.programs.length }})
        </button>
        <button
          class="chip-btn"
          :class="{ active: statusFilter === 'identical' }"
          @click="statusFilter = 'identical'"
        >
          Идентичные ({{ report.identicalProgramKeys }})
        </button>
        <button
          class="chip-btn"
          :class="{ active: statusFilter === 'version_diff' }"
          @click="statusFilter = 'version_diff'"
        >
          Разные версии ({{ report.sameProgramDifferentVersionKeys }})
        </button>
        <button
          class="chip-btn"
          :class="{ active: statusFilter === 'partial' }"
          @click="statusFilter = 'partial'"
        >
          Частично установленные ({{ report.partiallyInstalledProgramKeys }})
        </button>
      </div>
    </div>

    <div class="card">
      <div class="report-table-wrap">
        <table class="table report-table">
        <colgroup>
          <col class="col-name" />
          <col class="col-source" />
          <col class="col-installed" />
          <col class="col-status" />
          <col class="col-versions" />
        </colgroup>
        <thead>
          <tr>
            <th>ПО</th>
            <th>Источник</th>
            <th>Установлено</th>
            <th>Статус</th>
            <th>Версии</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in filteredPrograms" :key="`${item.name}-${item.installSource}`">
            <td>
              <div class="prog-name">{{ item.name }}</div>
            </td>
            <td>
              <span class="chip">{{ item.installSource }}</span>
            </td>
            <td>{{ item.installedPcCount }} / {{ report.totalPcCount }}</td>
            <td>
              <div class="statuses">
                <span v-if="item.identicalAcrossGroup" class="badge success">Идентично</span>
                <span v-else class="badge muted">Не идентично</span>
                <span v-if="!item.sameVersionOnInstalledPcs" class="badge danger">Разные версии</span>
                <span v-if="!item.installedOnAllPcs" class="badge muted">Частично</span>
              </div>
            </td>
            <td>
              <details class="versions-details">
                <summary>
                  {{ item.versions.length }} версий
                </summary>
                <ul class="versions-list">
                  <li v-for="version in item.versions" :key="`${item.name}-${version.version}`">
                    <span class="version">{{ version.version }}</span>
                    <span class="version-pos" :class="positionClass(version.position)">
                      {{ positionLabel(version.position) }}
                    </span>
                    <span class="version-pcs">
                      {{ version.pcCount }} ПК:
                      {{ pcNames(version.pcIds).join(', ') || '-' }}
                    </span>
                  </li>
                </ul>
                <p v-if="item.missingPcCount > 0" class="missing">
                  Отсутствует на {{ item.missingPcCount }} ПК:
                  {{ pcNames(item.missingPcIds).join(', ') }}
                </p>
                <p v-if="item.versionOrderDetermined" class="hint">
                  Диапазон: {{ item.oldestVersion || '-' }} -> {{ item.newestVersion || '-' }}
                </p>
              </details>
            </td>
          </tr>
          <tr v-if="!filteredPrograms.length">
            <td colspan="5" class="empty">Нет данных по текущему фильтру</td>
          </tr>
        </tbody>
        </table>
      </div>
    </div>
  </template>

  <div v-else-if="!groupsLoading" class="card empty-state">
    <p v-if="groups.length">Выберите группу и нажмите "Построить отчет".</p>
    <p v-else>Группы не найдены. Сначала зарегистрируйте ПК.</p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { fetchGroups } from '@/api/pcs';
import { downloadProgramDiffReportXlsx, fetchProgramDiffReport } from '@/api/reports';

const groups = ref([]);
const selectedGroupId = ref(null);
const report = ref(null);
const groupsLoading = ref(false);
const reportLoading = ref(false);
const exportLoading = ref(false);
const error = ref('');
const search = ref('');
const statusFilter = ref('all');

const pcNamesById = computed(() => {
  const map = {};
  (report.value?.pcs || []).forEach((pc) => {
    map[pc.id] = pc.name;
  });
  return map;
});

const pcNames = (pcIds) => (pcIds || []).map((id) => pcNamesById.value[id] || `#${id}`);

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
  if (!selectedGroupId.value) return;
  reportLoading.value = true;
  error.value = '';
  statusFilter.value = 'all';
  search.value = '';
  try {
    report.value = await fetchProgramDiffReport(selectedGroupId.value);
  } catch (e) {
    error.value = e.message || 'Не удалось построить отчет';
  } finally {
    reportLoading.value = false;
  }
};

const reset = () => {
  report.value = null;
  search.value = '';
  statusFilter.value = 'all';
  error.value = '';
};

const exportReport = async () => {
  if (!report.value || exportLoading.value) return;
  exportLoading.value = true;
  error.value = '';
  try {
    await downloadProgramDiffReportXlsx(selectedGroupId.value, search.value, statusFilter.value);
  } catch (e) {
    error.value = e.message || 'Не удалось выгрузить отчет в XLSX';
  } finally {
    exportLoading.value = false;
  }
};

const byStatus = (item) => {
  if (statusFilter.value === 'identical') return item.identicalAcrossGroup;
  if (statusFilter.value === 'version_diff') return !item.sameVersionOnInstalledPcs;
  if (statusFilter.value === 'partial') return !item.installedOnAllPcs;
  return true;
};

const bySearch = (item) => {
  if (!search.value) return true;
  const q = search.value.toLowerCase();
  return item.name?.toLowerCase().includes(q) || item.installSource?.toLowerCase().includes(q);
};

const filteredPrograms = computed(() =>
  (report.value?.programs || []).filter((item) => byStatus(item) && bySearch(item))
);

const positionLabel = (position) => {
  if (position === 'NEWEST') return 'Новая';
  if (position === 'OLDEST') return 'Старая';
  if (position === 'MIDDLE') return 'Средняя';
  return 'Одна';
};

const positionClass = (position) => {
  if (position === 'NEWEST') return 'newest';
  if (position === 'OLDEST') return 'oldest';
  if (position === 'MIDDLE') return 'middle';
  return 'single';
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
  flex: 1;
}
.actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}
.error {
  color: var(--danger);
}
.stats {
  grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
}
.stat {
  display: grid;
  gap: 8px;
}
.stat .label {
  font-size: 13px;
  color: var(--muted);
}
.stat .value {
  font-size: 28px;
  font-weight: 700;
}
.stat .value.success {
  color: var(--success);
}
.stat .value.warning {
  color: var(--warning);
}
.stat .value.danger {
  color: var(--danger);
}
.filters {
  display: grid;
  gap: 12px;
}
.chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.chip-btn {
  border: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.04);
  color: var(--text);
  border-radius: 999px;
  padding: 8px 12px;
  cursor: pointer;
  white-space: normal;
  text-align: center;
  line-height: 1.3;
  max-width: 100%;
}
.chip-btn.active {
  border-color: rgba(92, 240, 199, 0.6);
  background: rgba(92, 240, 199, 0.14);
}
.prog-name {
  font-weight: 600;
}
.report-table {
  table-layout: fixed;
  width: 100%;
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
  width: 34%;
}
.col-source {
  width: 12%;
}
.col-installed {
  width: 11%;
}
.col-status {
  width: 22%;
}
.col-versions {
  width: 21%;
}
.statuses {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.versions-details {
  width: 100%;
  max-width: 100%;
}
.versions-details summary {
  display: block;
  cursor: pointer;
  color: var(--accent-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.versions-list {
  margin: 8px 0;
  padding-left: 18px;
  display: grid;
  gap: 6px;
}
.versions-list li {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}
.version {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, 'Liberation Mono',
    monospace;
  font-size: 13px;
}
.version-pos {
  border-radius: 999px;
  padding: 2px 8px;
  font-size: 11px;
  border: 1px solid rgba(255, 255, 255, 0.1);
}
.version-pos.newest {
  color: var(--success);
  border-color: rgba(102, 229, 160, 0.45);
}
.version-pos.oldest {
  color: var(--danger);
  border-color: rgba(255, 107, 107, 0.45);
}
.version-pos.middle {
  color: var(--warning);
  border-color: rgba(248, 184, 78, 0.45);
}
.version-pos.single {
  color: var(--muted);
}
.version-pcs {
  color: var(--muted);
  font-size: 12px;
  overflow-wrap: anywhere;
}
.missing {
  color: var(--danger);
  margin: 8px 0 0;
  font-size: 12px;
}
.hint {
  color: var(--muted);
  margin: 6px 0 0;
  font-size: 12px;
}
.empty-state {
  color: var(--muted);
}
.empty {
  color: var(--muted);
}

@media (max-width: 640px) {
  .report-table {
    table-layout: auto;
  }
  .actions {
    width: 100%;
  }
  .actions .btn {
    flex: 1 1 100%;
  }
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
  .group-select {
    min-width: 0;
    flex: 1 1 100%;
  }

  .actions {
    width: 100%;
  }

  .actions .btn {
    width: 100%;
  }
}
</style>
