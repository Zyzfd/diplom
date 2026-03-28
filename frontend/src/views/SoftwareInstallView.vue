<template>
  <div class="card intro">
    <h2>Установка ПО</h2>
    <p class="tagline">
      Загружайте архивы с Windows-установщиками, создавайте winget и Linux repository
      пакеты, а затем запускайте установку на отдельные ПК или сразу на группу.
    </p>
  </div>

  <div class="install-grid">
    <div class="column">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Каталог</div>
            <h3>Пакеты для установки</h3>
          </div>
          <button class="btn secondary" :disabled="packagesLoading" @click="loadPackages">
            Обновить
          </button>
        </div>

        <div class="package-summary">
          <span class="chip">Всего: {{ packages.length }}</span>
          <span class="chip">ZIP MSI: {{ archivePackages.length }}</span>
          <span class="chip">Winget: {{ wingetPackages.length }}</span>
          <span class="chip">Linux: {{ linuxPackages.length }}</span>
        </div>

        <div v-if="packages.length" class="package-list">
          <article
            v-for="pkg in packages"
            :key="pkg.id"
            class="package-item"
            :class="{ active: installForm.packageId === pkg.id || archiveConfigPackageId === pkg.id }"
          >
            <div class="package-head">
              <div>
                <h4>{{ pkg.name }}</h4>
                <div class="package-subline">
                  <span class="chip">{{ packageTypeLabel(pkg.type) }}</span>
                  <span
                    v-if="pkg.type === 'WINDOWS_ARCHIVE_MSI'"
                    class="chip"
                    :class="pkg.configured ? 'configured' : 'unconfigured'"
                  >
                    {{ pkg.configured ? 'Настроен' : 'Не настроен' }}
                  </span>
                </div>
              </div>
              <div class="meta muted">{{ formatDate(pkg.updatedAt || pkg.createdAt) }}</div>
            </div>

            <div class="package-body">
              <template v-if="pkg.type === 'WINDOWS_ARCHIVE_MSI'">
                <div class="meta-row">
                  <span class="label">Архив</span>
                  <span>{{ pkg.archiveOriginalFileName || '—' }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">MSI</span>
                  <span>{{ pkg.selectedMsiPath || 'Не выбран' }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">MST</span>
                  <span>{{ pkg.selectedMstPaths?.length || 0 }}</span>
                </div>
              </template>
              <template v-else-if="pkg.type === 'WINDOWS_WINGET'">
                <div class="meta-row">
                  <span class="label">Package ID</span>
                  <span>{{ pkg.wingetPackageId }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">Version</span>
                  <span>{{ pkg.wingetVersion || 'latest' }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">Source</span>
                  <span>{{ pkg.wingetSource || 'default' }}</span>
                </div>
              </template>
              <template v-else>
                <div class="meta-row">
                  <span class="label">Debian/Mint</span>
                  <span>{{ pkg.debianPackages?.join(', ') || '—' }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">Arch</span>
                  <span>{{ pkg.archPackages?.join(', ') || '—' }}</span>
                </div>
                <div class="meta-row">
                  <span class="label">Calculate</span>
                  <span>{{ pkg.calculatePackages?.join(', ') || '—' }}</span>
                </div>
              </template>
            </div>

            <div class="inline-actions">
              <button class="btn secondary compact" @click="prepareInstall(pkg)">
                Использовать в job
              </button>
              <button
                v-if="pkg.type === 'WINDOWS_ARCHIVE_MSI'"
                class="btn secondary compact"
                @click="selectArchivePackage(pkg.id)"
              >
                Настроить
              </button>
            </div>
          </article>
        </div>

        <p v-else class="empty">Пакетов пока нет</p>
        <p v-if="packagesError" class="error">{{ packagesError }}</p>
        <p v-if="packageSuccess" class="success">{{ packageSuccess }}</p>
      </div>

      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Windows ZIP</div>
            <h3>Загрузить архив MSI/MST</h3>
          </div>
        </div>
        <p class="hint">
          Загружайте <code>.zip</code> с полным набором файлов. На целевой Windows-машине
          будет распакован весь архив, а не только выбранные <code>msi/mst</code>.
        </p>
        <form class="form-grid" @submit.prevent="uploadArchivePackage">
          <div class="field">
            <label for="archiveName">Имя пакета</label>
            <input id="archiveName" v-model.trim="archiveUploadForm.name" required />
          </div>
          <div class="field">
            <label for="archiveFile">Архив</label>
            <input id="archiveFile" ref="archiveInput" type="file" accept=".zip" required @change="onArchiveSelected" />
          </div>
          <button class="btn full" type="submit" :disabled="archiveUploadLoading">
            {{ archiveUploadLoading ? 'Загружаю...' : 'Загрузить архив' }}
          </button>
        </form>
      </div>

      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Настройка ZIP</div>
            <h3>Выбор MSI и трансформаций</h3>
          </div>
        </div>
        <div class="form-grid">
          <div class="field full">
            <label for="archivePackageSelect">Архивный пакет</label>
            <select id="archivePackageSelect" v-model.number="archiveConfigPackageId">
              <option :value="null">Выберите пакет</option>
              <option v-for="pkg in archivePackages" :key="pkg.id" :value="pkg.id">
                {{ pkg.name }}
              </option>
            </select>
          </div>
        </div>

        <template v-if="selectedArchivePackage">
          <div class="archive-meta">
            <span class="chip">{{ selectedArchivePackage.archiveOriginalFileName || 'ZIP' }}</span>
            <span class="chip">
              {{ selectedArchivePackage.availableMsiPaths?.length || 0 }} MSI /
              {{ selectedArchivePackage.availableMstPaths?.length || 0 }} MST
            </span>
          </div>

          <p v-if="selectedArchivePackageLoading" class="hint">
            Загружаю содержимое архива и доступные MSI/MST...
          </p>

          <form class="form-grid" @submit.prevent="saveArchiveConfig">
            <div class="field full">
              <label for="selectedMsiPath">MSI для установки</label>
              <select
                id="selectedMsiPath"
                v-model="archiveConfigForm.selectedMsiPath"
                :disabled="selectedArchivePackageLoading"
                required
              >
                <option value="">Выберите MSI</option>
                <option
                  v-for="path in selectedArchivePackage.availableMsiPaths || []"
                  :key="path"
                  :value="path"
                >
                  {{ path }}
                </option>
              </select>
            </div>

            <div class="field full" v-if="(selectedArchivePackage.availableMstPaths || []).length">
              <label>Доступные MST</label>
              <div class="checkbox-grid">
                <label
                  v-for="path in selectedArchivePackage.availableMstPaths || []"
                  :key="path"
                  class="check-item"
                >
                  <input
                    type="checkbox"
                    :value="path"
                    v-model="archiveConfigForm.selectedMstPaths"
                  />
                  <span>{{ path }}</span>
                </label>
              </div>
            </div>

            <div class="field full">
              <label>MSI properties</label>
              <div class="property-list">
                <div v-for="(row, index) in archiveConfigForm.installProperties" :key="index" class="property-row">
                  <input v-model.trim="row.key" placeholder="PROPERTY_NAME" />
                  <input v-model.trim="row.value" placeholder="Value" />
                  <button
                    class="btn secondary compact"
                    type="button"
                    @click="removePropertyRow(index)"
                  >
                    Удалить
                  </button>
                </div>
              </div>
              <button class="btn secondary compact" type="button" @click="addPropertyRow">
                Добавить property
              </button>
            </div>

            <div class="field full">
              <label for="archiveAdditionalArgs">Дополнительные аргументы msiexec</label>
              <textarea
                id="archiveAdditionalArgs"
                v-model.trim="archiveConfigForm.additionalArgs"
                rows="3"
                placeholder="/norestart /L*v C:\install.log"
              />
            </div>

            <button class="btn full" type="submit" :disabled="archiveConfigLoading">
              {{ archiveConfigLoading ? 'Сохраняю...' : 'Сохранить конфигурацию архива' }}
            </button>
          </form>
        </template>

        <p v-else class="empty">Выбери архивный пакет, чтобы настроить MSI/MST</p>
      </div>

      <div class="stack">
        <div class="card">
          <div class="section-head">
            <div>
              <div class="overline">Windows Winget</div>
              <h3>Новый winget-пакет</h3>
            </div>
          </div>
          <form class="form-grid" @submit.prevent="submitWingetPackage">
            <div class="field">
              <label for="wingetName">Имя пакета</label>
              <input id="wingetName" v-model.trim="wingetForm.name" required />
            </div>
            <div class="field">
              <label for="wingetPackageId">Package ID</label>
              <input id="wingetPackageId" v-model.trim="wingetForm.packageId" required />
            </div>
            <div class="field">
              <label for="wingetVersion">Version</label>
              <input id="wingetVersion" v-model.trim="wingetForm.version" />
            </div>
            <div class="field">
              <label for="wingetSource">Source</label>
              <input id="wingetSource" v-model.trim="wingetForm.source" />
            </div>
            <div class="field full">
              <label for="wingetOverrideArgs">Override args</label>
              <textarea id="wingetOverrideArgs" v-model.trim="wingetForm.overrideArgs" rows="3" />
            </div>
            <button class="btn full" type="submit" :disabled="wingetLoading">
              {{ wingetLoading ? 'Создаю...' : 'Создать winget-пакет' }}
            </button>
          </form>
        </div>

        <div class="card">
          <div class="section-head">
            <div>
              <div class="overline">Linux repositories</div>
              <h3>Новый Linux-пакет</h3>
            </div>
          </div>
          <p class="hint">
            Указывайте имена пакетов из штатных репозиториев. Можно перечислять через пробел,
            запятую или с новой строки.
          </p>
          <form class="form-grid" @submit.prevent="submitLinuxPackage">
            <div class="field full">
              <label for="linuxName">Имя пакета</label>
              <input id="linuxName" v-model.trim="linuxForm.name" required />
            </div>
            <div class="field">
              <label for="debianPackages">Debian / Mint</label>
              <textarea id="debianPackages" v-model="linuxForm.debianPackages" rows="4" />
            </div>
            <div class="field">
              <label for="archPackages">Arch</label>
              <textarea id="archPackages" v-model="linuxForm.archPackages" rows="4" />
            </div>
            <div class="field full">
              <label for="calculatePackages">Calculate</label>
              <textarea id="calculatePackages" v-model="linuxForm.calculatePackages" rows="4" />
            </div>
            <button class="btn full" type="submit" :disabled="linuxLoading">
              {{ linuxLoading ? 'Создаю...' : 'Создать Linux-пакет' }}
            </button>
          </form>
        </div>
      </div>
    </div>

    <div class="column">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Install job</div>
            <h3>Запуск установки</h3>
          </div>
          <button class="btn secondary" :disabled="groupsLoading" @click="loadGroups">
            Обновить ПК
          </button>
        </div>

        <form class="form-grid" @submit.prevent="startInstall">
          <div class="field full">
            <label for="jobPackage">Пакет</label>
            <select id="jobPackage" v-model.number="installForm.packageId" required>
              <option :value="null">Выберите пакет</option>
              <option v-for="pkg in packages" :key="pkg.id" :value="pkg.id">
                {{ pkg.name }} ({{ packageTypeLabel(pkg.type) }})
              </option>
            </select>
          </div>

          <div v-if="selectedInstallPackage?.type === 'WINDOWS_ARCHIVE_MSI'" class="field full">
            <label for="serverUrl">Server URL</label>
            <input
              id="serverUrl"
              v-model.trim="installForm.serverUrl"
              required
              placeholder="URL API, доступный с целевых Windows-машин"
            />
            <p class="hint">
              Для архивных Windows-пакетов клиент скачивает ZIP с сервера, поэтому URL должен
              быть доступен целевой машине.
            </p>
          </div>

          <div class="selection-row full">
            <span class="chip">Выбрано ПК: {{ selectedIds.length }}</span>
            <button class="btn secondary compact" type="button" :disabled="!selectedIds.length" @click="clearSelection">
              Очистить выбор
            </button>
          </div>

          <p
            v-if="selectedInstallPackage?.type === 'WINDOWS_ARCHIVE_MSI' && !selectedInstallPackage.configured"
            class="error full"
          >
            Архивный пакет еще не настроен: нужно выбрать MSI и при необходимости MST.
          </p>

          <div class="pc-tree-wrap full">
            <PcTree
              :groups="groups"
              :selected="selectedIds"
              @toggle="toggleSelect"
              @toggle-group="toggleGroup"
            />
          </div>

          <button class="btn full" type="submit" :disabled="!canStartInstall || installLoading">
            {{ installLoading ? 'Запускаю...' : 'Запустить установку' }}
          </button>
        </form>
        <p v-if="installError" class="error">{{ installError }}</p>
        <p v-if="installSuccess" class="success">{{ installSuccess }}</p>
      </div>

      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Мониторинг</div>
            <h3>Последние install job</h3>
          </div>
          <div class="actions">
            <span class="chip">Автообновление: 5с</span>
            <span class="chip">Всего: {{ jobsPagination.totalElements }}</span>
            <button class="btn secondary" :disabled="jobsLoading" @click="loadJobs">
              Обновить
            </button>
          </div>
        </div>

        <div v-if="jobs.length" class="job-list">
          <article
            v-for="job in jobs"
            :key="job.id"
            class="job-item"
            :class="{ active: selectedJobId === job.id }"
            @click="selectJob(job.id)"
          >
            <div class="job-head">
              <div>
                <h4>#{{ job.id }} · {{ job.packageName }}</h4>
                <div class="package-subline">
                  <span class="chip">{{ packageTypeLabel(job.packageType) }}</span>
                  <span class="meta muted">{{ formatDate(job.createdAt) }}</span>
                </div>
              </div>
              <div class="job-actions">
                <span class="badge" :class="statusClass(job.status)">{{ job.status }}</span>
                <button
                  class="btn secondary compact danger-outline"
                  :disabled="deletingJobId === job.id"
                  @click.stop="deleteJob(job)"
                >
                  {{ deletingJobId === job.id ? 'Удаляю...' : 'Удалить' }}
                </button>
              </div>
            </div>

            <div class="job-body">
              <div class="meta-row">
                <span class="label">Сообщение</span>
                <span>{{ job.statusMessage || '—' }}</span>
              </div>
              <div class="meta-row">
                <span class="label">Цели</span>
                <span>{{ targetsSummary(job) }}</span>
              </div>
              <div class="meta-row">
                <span class="label">Старт / финиш</span>
                <span>{{ formatDate(job.startedAt) || '—' }} / {{ formatDate(job.finishedAt) || '—' }}</span>
              </div>
            </div>

            <div v-if="selectedJobId === job.id" class="job-detail-panel">
              <div class="job-detail-head">
                <div class="overline">Детали job</div>
                <button
                  class="btn secondary compact"
                  :disabled="jobDetailLoading"
                  @click.stop="loadSelectedJob"
                >
                  {{ jobDetailLoading ? 'Обновляю...' : 'Обновить детали' }}
                </button>
              </div>

              <template v-if="selectedJob">
                <div class="job-detail-grid">
                  <div class="detail-card">
                    <div class="label">Пакет</div>
                    <div>{{ selectedJob.packageName }}</div>
                  </div>
                  <div class="detail-card">
                    <div class="label">Статус</div>
                    <div>
                      <span class="badge" :class="statusClass(selectedJob.status)">
                        {{ selectedJob.status }}
                      </span>
                    </div>
                  </div>
                  <div class="detail-card">
                    <div class="label">Сообщение</div>
                    <div>{{ selectedJob.statusMessage || '—' }}</div>
                  </div>
                  <div class="detail-card" v-if="selectedJob.serverUrl">
                    <div class="label">Server URL</div>
                    <div>{{ selectedJob.serverUrl }}</div>
                  </div>
                </div>

                <div v-if="selectedJob.executionLog" class="log-block">
                  <div class="label">Лог job</div>
                  <code class="pre">{{ selectedJob.executionLog }}</code>
                </div>

                <div class="targets-block">
                  <div class="label">Целевые ПК</div>
                  <div v-if="selectedJob.targets?.length" class="target-list">
                    <article v-for="target in selectedJob.targets" :key="target.id" class="target-item">
                      <div class="target-head">
                        <div>
                          <h4>{{ target.pcName || `PC #${target.pcId}` }}</h4>
                          <div class="package-subline">
                            <span class="chip">{{ target.pcOs }}</span>
                            <span class="meta muted">{{ target.pcIp || '—' }}</span>
                          </div>
                        </div>
                        <span class="badge" :class="statusClass(target.status)">{{ target.status }}</span>
                      </div>
                      <div class="meta-row">
                        <span class="label">Сообщение</span>
                        <span>{{ target.statusMessage || '—' }}</span>
                      </div>
                      <div class="meta-row">
                        <span class="label">Старт / финиш</span>
                        <span>{{ formatDate(target.startedAt) || '—' }} / {{ formatDate(target.finishedAt) || '—' }}</span>
                      </div>
                      <code v-if="target.executionLog" class="pre target-log">{{ target.executionLog }}</code>
                    </article>
                  </div>
                  <p v-else class="empty">По job пока нет target-деталей</p>
                </div>
              </template>
            </div>
          </article>
        </div>

        <div v-if="jobsPagination.totalElements > 0" class="jobs-pagination">
          <div class="pagination-meta">
            <span>Страница {{ jobsPagination.page + 1 }} из {{ visibleJobsTotalPages }}</span>
            <span>На странице: {{ jobsPagination.size }}</span>
          </div>
          <div class="pagination-actions">
            <label class="page-size-field">
              <span>Показывать</span>
              <select
                v-model.number="jobsPagination.size"
                :disabled="jobsLoading"
                @change="changeJobsPageSize"
              >
                <option v-for="size in JOBS_PAGE_SIZE_OPTIONS" :key="size" :value="size">
                  {{ size }}
                </option>
              </select>
            </label>
            <button
              class="btn secondary compact"
              :disabled="jobsLoading || jobsPagination.first"
              @click="changeJobsPage(jobsPagination.page - 1)"
            >
              Назад
            </button>
            <button
              class="btn secondary compact"
              :disabled="jobsLoading || jobsPagination.last"
              @click="changeJobsPage(jobsPagination.page + 1)"
            >
              Вперед
            </button>
          </div>
        </div>

        <p v-else class="empty">Install job пока нет</p>
        <p v-if="jobsError" class="error">{{ jobsError }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import PcTree from '@/components/PcTree.vue';
import { fetchGroups } from '@/api/pcs';
import {
  configureWindowsArchivePackage,
  createLinuxRepositoryPackage,
  createWingetPackage,
  createWindowsArchivePackage,
  deleteSoftwareInstallJob,
  fetchSoftwareInstallJob,
  fetchSoftwareInstallJobs,
  fetchSoftwarePackage,
  fetchSoftwarePackages,
  startSoftwareInstallJob
} from '@/api/softwareInstall';

const defaultServerUrl = import.meta.env.VITE_API_URL || window.location.origin;
const AUTO_REFRESH_MS = 5000;
const JOBS_PAGE_SIZE_OPTIONS = [5, 10, 20, 50];

const groups = ref([]);
const packages = ref([]);
const jobs = ref([]);
const jobsPagination = ref({
  page: 0,
  size: 5,
  totalElements: 0,
  totalPages: 0,
  first: true,
  last: true
});
const selectedIds = ref([]);
const selectedJobId = ref(null);
const selectedJob = ref(null);
const archiveConfigPackageId = ref(null);
const archiveInput = ref(null);
const archivePackageDetails = ref({});

const packagesLoading = ref(false);
const selectedArchivePackageLoading = ref(false);
const groupsLoading = ref(false);
const jobsLoading = ref(false);
const jobDetailLoading = ref(false);
const archiveUploadLoading = ref(false);
const archiveConfigLoading = ref(false);
const wingetLoading = ref(false);
const linuxLoading = ref(false);
const installLoading = ref(false);
const deletingJobId = ref(null);

const packagesError = ref('');
const jobsError = ref('');
const installError = ref('');
const packageSuccess = ref('');
const installSuccess = ref('');

const archiveUploadForm = ref({
  name: '',
  file: null
});

const archiveConfigForm = ref({
  selectedMsiPath: '',
  selectedMstPaths: [],
  installProperties: [{ key: '', value: '' }],
  additionalArgs: ''
});

const wingetForm = ref({
  name: '',
  packageId: '',
  version: '',
  source: '',
  overrideArgs: ''
});

const linuxForm = ref({
  name: '',
  debianPackages: '',
  archPackages: '',
  calculatePackages: ''
});

const installForm = ref({
  packageId: null,
  serverUrl: defaultServerUrl
});

const archivePackages = computed(() =>
  packages.value.filter((pkg) => pkg.type === 'WINDOWS_ARCHIVE_MSI')
);
const wingetPackages = computed(() =>
  packages.value.filter((pkg) => pkg.type === 'WINDOWS_WINGET')
);
const linuxPackages = computed(() =>
  packages.value.filter((pkg) => pkg.type === 'LINUX_REPOSITORY')
);
const selectedArchivePackage = computed(() => {
  const summary = archivePackages.value.find((pkg) => pkg.id === archiveConfigPackageId.value) || null;
  if (!summary) {
    return null;
  }
  return archivePackageDetails.value[summary.id] || summary;
});
const selectedInstallPackage = computed(() =>
  packages.value.find((pkg) => pkg.id === installForm.value.packageId) || null
);
const canStartInstall = computed(() => {
  if (!installForm.value.packageId || selectedIds.value.length === 0) {
    return false;
  }
  if (
    selectedInstallPackage.value?.type === 'WINDOWS_ARCHIVE_MSI' &&
    !selectedInstallPackage.value.configured
  ) {
    return false;
  }
  if (
    selectedInstallPackage.value?.type === 'WINDOWS_ARCHIVE_MSI' &&
    !installForm.value.serverUrl?.trim()
  ) {
    return false;
  }
  return true;
});
const visibleJobsTotalPages = computed(() => Math.max(jobsPagination.value.totalPages, 1));

let jobsTimer = null;

const packageTypeLabel = (type) => {
  switch (type) {
    case 'WINDOWS_ARCHIVE_MSI':
      return 'Windows ZIP MSI';
    case 'WINDOWS_WINGET':
      return 'Windows Winget';
    case 'LINUX_REPOSITORY':
      return 'Linux Repository';
    default:
      return type || '—';
  }
};

const formatDate = (value) => {
  if (!value) return '';
  try {
    return new Intl.DateTimeFormat('ru-RU', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit'
    }).format(new Date(value));
  } catch (_e) {
    return String(value);
  }
};

const statusClass = (status) => {
  switch (status) {
    case 'SUCCEEDED':
      return 'success';
    case 'RUNNING':
      return 'muted';
    case 'PARTIAL':
      return 'warning';
    case 'FAILED':
      return 'danger';
    case 'SKIPPED':
      return 'warning';
    default:
      return 'muted';
  }
};

const targetsSummary = (job) => {
  if (
    job?.succeededCount !== undefined ||
    job?.failedCount !== undefined ||
    job?.skippedCount !== undefined ||
    job?.runningCount !== undefined ||
    job?.pendingCount !== undefined
  ) {
    return `ok:${job.succeededCount || 0} fail:${job.failedCount || 0} skip:${job.skippedCount || 0} run:${job.runningCount || 0} pending:${job.pendingCount || 0}`;
  }
  const counts = { SUCCEEDED: 0, FAILED: 0, SKIPPED: 0, RUNNING: 0, PENDING: 0 };
  (job.targets || []).forEach((target) => {
    counts[target.status] = (counts[target.status] || 0) + 1;
  });
  return `ok:${counts.SUCCEEDED} fail:${counts.FAILED} skip:${counts.SKIPPED} run:${counts.RUNNING} pending:${counts.PENDING}`;
};

const normalizePropertyRows = (rows = []) => {
  const normalized = rows.length ? rows : [{ key: '', value: '' }];
  return normalized.map((row) => ({ key: row.key || '', value: row.value || '' }));
};

const parsePackagesInput = (text) => {
  if (!text) return [];
  const seen = new Set();
  return text
    .split(/[\s,]+/)
    .map((item) => item.trim())
    .filter(Boolean)
    .filter((item) => {
      if (seen.has(item)) return false;
      seen.add(item);
      return true;
    });
};

const toInstallPropertiesMap = () => {
  const properties = {};
  archiveConfigForm.value.installProperties.forEach((row) => {
    if (row.key?.trim()) {
      properties[row.key.trim()] = row.value?.trim() || '';
    }
  });
  return properties;
};

const replacePackage = (updatedPackage) => {
  const next = [...packages.value];
  const index = next.findIndex((item) => item.id === updatedPackage.id);
  if (index >= 0) {
    next.splice(index, 1, updatedPackage);
  } else {
    next.unshift(updatedPackage);
  }
  packages.value = next;
};

const setArchivePackageDetails = (pkg) => {
  if (!pkg?.id) {
    return;
  }
  archivePackageDetails.value = {
    ...archivePackageDetails.value,
    [pkg.id]: pkg
  };
};

const populateArchiveConfig = (pkg) => {
  archiveConfigForm.value = {
    selectedMsiPath: pkg?.selectedMsiPath || '',
    selectedMstPaths: [...(pkg?.selectedMstPaths || [])],
    installProperties: normalizePropertyRows(
      Object.entries(pkg?.installProperties || {}).map(([key, value]) => ({ key, value }))
    ),
    additionalArgs: pkg?.additionalArgs || ''
  };
};

watch(selectedArchivePackage, (pkg) => {
  populateArchiveConfig(pkg);
}, { immediate: true });

const ensureArchivePackageDetails = async (packageId) => {
  if (!packageId) {
    return;
  }
  const summary = archivePackages.value.find((pkg) => pkg.id === packageId);
  if (!summary) {
    return;
  }
  if (Object.prototype.hasOwnProperty.call(archivePackageDetails.value, packageId) || !summary.archiveOriginalFileName) {
    return;
  }
  selectedArchivePackageLoading.value = true;
  packagesError.value = '';
  try {
    const details = await fetchSoftwarePackage(packageId);
    setArchivePackageDetails(details);
    replacePackage({
      ...summary,
      selectedMsiPath: details.selectedMsiPath,
      selectedMstPaths: details.selectedMstPaths,
      installProperties: details.installProperties,
      additionalArgs: details.additionalArgs,
      configured: details.configured
    });
  } catch (e) {
    packagesError.value = e.message || 'Не удалось загрузить содержимое архива';
  } finally {
    selectedArchivePackageLoading.value = false;
  }
};

watch(archiveConfigPackageId, (packageId) => {
  ensureArchivePackageDetails(packageId);
}, { immediate: true });

const loadGroups = async () => {
  groupsLoading.value = true;
  installError.value = '';
  try {
    groups.value = await fetchGroups();
  } catch (e) {
    installError.value = e.message || 'Не удалось загрузить список ПК';
  } finally {
    groupsLoading.value = false;
  }
};

const loadPackages = async () => {
  packagesLoading.value = true;
  packagesError.value = '';
  try {
    packages.value = await fetchSoftwarePackages();
    archivePackageDetails.value = Object.fromEntries(
      Object.entries(archivePackageDetails.value).filter(([id]) =>
        packages.value.some((pkg) => pkg.id === Number(id))
      )
    );
    if (archiveConfigPackageId.value && !packages.value.some((pkg) => pkg.id === archiveConfigPackageId.value)) {
      archiveConfigPackageId.value = null;
    }
    if (installForm.value.packageId && !packages.value.some((pkg) => pkg.id === installForm.value.packageId)) {
      installForm.value.packageId = null;
    }
    if (archiveConfigPackageId.value) {
      await ensureArchivePackageDetails(archiveConfigPackageId.value);
    }
  } catch (e) {
    packagesError.value = e.message || 'Не удалось загрузить пакеты';
  } finally {
    packagesLoading.value = false;
  }
};

const loadSelectedJob = async () => {
  if (!selectedJobId.value) {
    selectedJob.value = null;
    return;
  }
  jobDetailLoading.value = true;
  jobsError.value = '';
  try {
    selectedJob.value = await fetchSoftwareInstallJob(selectedJobId.value);
  } catch (e) {
    if ((e.message || '').includes('Software install job not found')) {
      selectedJobId.value = null;
      selectedJob.value = null;
      return;
    }
    jobsError.value = e.message || 'Не удалось загрузить детали job';
  } finally {
    jobDetailLoading.value = false;
  }
};

const loadJobs = async (options = {}) => {
  const { allowPageFallback = true } = options;
  jobsLoading.value = true;
  jobsError.value = '';
  try {
    const response = await fetchSoftwareInstallJobs({
      page: jobsPagination.value.page,
      size: jobsPagination.value.size
    });
    jobs.value = response.content || [];
    jobsPagination.value = {
      page: response.page ?? 0,
      size: response.size ?? jobsPagination.value.size,
      totalElements: response.totalElements ?? 0,
      totalPages: response.totalPages ?? 0,
      first: response.first ?? true,
      last: response.last ?? true
    };
    if (
      !jobs.value.length &&
      jobsPagination.value.page > 0 &&
      jobsPagination.value.totalElements > 0 &&
      allowPageFallback
    ) {
      jobsPagination.value.page -= 1;
      await loadJobs({ allowPageFallback: false });
      return;
    }
    const selectedJobStillVisible = jobs.value.some((job) => job.id === selectedJobId.value);
    if (!selectedJobStillVisible) {
      selectedJobId.value = null;
      selectedJob.value = null;
    } else if (selectedJobId.value) {
      await loadSelectedJob();
    }
  } catch (e) {
    jobsError.value = e.message || 'Не удалось загрузить install job';
  } finally {
    jobsLoading.value = false;
  }
};

const changeJobsPage = async (nextPage) => {
  const safePage = Math.max(0, nextPage);
  if (safePage === jobsPagination.value.page) {
    return;
  }
  jobsPagination.value.page = safePage;
  await loadJobs();
};

const changeJobsPageSize = async () => {
  jobsPagination.value.page = 0;
  await loadJobs();
};

const deleteJob = async (job, force = false) => {
  if (!job?.id) return;
  if (!force) {
    const confirmed = window.confirm(
      `Удалить install job #${job.id} (${job.packageName})?`
    );
    if (!confirmed) return;
  }
  deletingJobId.value = job.id;
  jobsError.value = '';
  installSuccess.value = '';
  try {
    await deleteSoftwareInstallJob(job.id, force);
    jobs.value = jobs.value.filter((item) => item.id !== job.id);
    if (selectedJobId.value === job.id) {
      selectedJobId.value = jobs.value[0]?.id || null;
      selectedJob.value = null;
      if (selectedJobId.value) {
        await loadSelectedJob();
      }
    }
    installSuccess.value = `Install job #${job.id} удалена`;
    await loadJobs();
  } catch (e) {
    const activeJob = (e?.message || '').includes('Cannot delete active software install job');
    if (activeJob && !force) {
      const confirmed = window.confirm(
        `Job #${job.id} сейчас активна (${job.status}). Остановить выполнение и удалить принудительно?`
      );
      if (confirmed) {
        deletingJobId.value = null;
        await deleteJob(job, true);
        return;
      }
    }
    jobsError.value = e.message || 'Не удалось удалить install job';
  } finally {
    if (deletingJobId.value === job.id) {
      deletingJobId.value = null;
    }
  }
};

const onArchiveSelected = (event) => {
  archiveUploadForm.value.file = event.target.files?.[0] || null;
};

const resetArchiveUpload = () => {
  archiveUploadForm.value = { name: '', file: null };
  if (archiveInput.value) {
    archiveInput.value.value = '';
  }
};

const selectArchivePackage = (packageId) => {
  archiveConfigPackageId.value = packageId;
};

const prepareInstall = (pkg) => {
  installForm.value.packageId = pkg.id;
  if (pkg.type === 'WINDOWS_ARCHIVE_MSI' && !installForm.value.serverUrl) {
    installForm.value.serverUrl = defaultServerUrl;
  }
};

const uploadArchivePackage = async () => {
  if (!archiveUploadForm.value.name.trim() || !archiveUploadForm.value.file) return;
  archiveUploadLoading.value = true;
  packagesError.value = '';
  packageSuccess.value = '';
  try {
    const created = await createWindowsArchivePackage(
      archiveUploadForm.value.name.trim(),
      archiveUploadForm.value.file
    );
    replacePackage(created);
    setArchivePackageDetails(created);
    archiveConfigPackageId.value = created.id;
    prepareInstall(created);
    packageSuccess.value = `Архивный пакет "${created.name}" загружен`;
    resetArchiveUpload();
  } catch (e) {
    packagesError.value = e.message || 'Не удалось загрузить архив';
  } finally {
    archiveUploadLoading.value = false;
  }
};

const addPropertyRow = () => {
  archiveConfigForm.value.installProperties.push({ key: '', value: '' });
};

const removePropertyRow = (index) => {
  archiveConfigForm.value.installProperties.splice(index, 1);
  if (!archiveConfigForm.value.installProperties.length) {
    addPropertyRow();
  }
};

const saveArchiveConfig = async () => {
  if (!archiveConfigPackageId.value || !archiveConfigForm.value.selectedMsiPath) return;
  archiveConfigLoading.value = true;
  packagesError.value = '';
  packageSuccess.value = '';
  try {
    const updated = await configureWindowsArchivePackage(archiveConfigPackageId.value, {
      selectedMsiPath: archiveConfigForm.value.selectedMsiPath,
      selectedMstPaths: archiveConfigForm.value.selectedMstPaths,
      installProperties: toInstallPropertiesMap(),
      additionalArgs: archiveConfigForm.value.additionalArgs?.trim() || ''
    });
    replacePackage(updated);
    setArchivePackageDetails(updated);
    prepareInstall(updated);
    packageSuccess.value = `Конфигурация архива "${updated.name}" сохранена`;
  } catch (e) {
    packagesError.value = e.message || 'Не удалось сохранить конфигурацию архива';
  } finally {
    archiveConfigLoading.value = false;
  }
};

const submitWingetPackage = async () => {
  wingetLoading.value = true;
  packagesError.value = '';
  packageSuccess.value = '';
  try {
    const created = await createWingetPackage({
      name: wingetForm.value.name.trim(),
      packageId: wingetForm.value.packageId.trim(),
      version: wingetForm.value.version.trim(),
      source: wingetForm.value.source.trim(),
      overrideArgs: wingetForm.value.overrideArgs.trim()
    });
    replacePackage(created);
    prepareInstall(created);
    packageSuccess.value = `Winget-пакет "${created.name}" создан`;
    wingetForm.value = { name: '', packageId: '', version: '', source: '', overrideArgs: '' };
  } catch (e) {
    packagesError.value = e.message || 'Не удалось создать winget-пакет';
  } finally {
    wingetLoading.value = false;
  }
};

const submitLinuxPackage = async () => {
  linuxLoading.value = true;
  packagesError.value = '';
  packageSuccess.value = '';
  try {
    const created = await createLinuxRepositoryPackage({
      name: linuxForm.value.name.trim(),
      debianPackages: parsePackagesInput(linuxForm.value.debianPackages),
      archPackages: parsePackagesInput(linuxForm.value.archPackages),
      calculatePackages: parsePackagesInput(linuxForm.value.calculatePackages)
    });
    replacePackage(created);
    prepareInstall(created);
    packageSuccess.value = `Linux-пакет "${created.name}" создан`;
    linuxForm.value = { name: '', debianPackages: '', archPackages: '', calculatePackages: '' };
  } catch (e) {
    packagesError.value = e.message || 'Не удалось создать Linux-пакет';
  } finally {
    linuxLoading.value = false;
  }
};

const toggleSelect = (id) => {
  if (selectedIds.value.includes(id)) {
    selectedIds.value = selectedIds.value.filter((value) => value !== id);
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

const clearSelection = () => {
  selectedIds.value = [];
};

const startInstall = async () => {
  if (!canStartInstall.value) return;
  const pkg = selectedInstallPackage.value;
  const confirmed = window.confirm(
    `Запустить установку "${pkg?.name}" на выбранных ПК (${selectedIds.value.length})?`
  );
  if (!confirmed) return;
  installLoading.value = true;
  installError.value = '';
  installSuccess.value = '';
  try {
    const created = await startSoftwareInstallJob({
      packageId: installForm.value.packageId,
      pcIds: selectedIds.value,
      serverUrl: pkg?.type === 'WINDOWS_ARCHIVE_MSI' ? installForm.value.serverUrl.trim() : ''
    });
    installSuccess.value = `Install job #${created.id} запущена`;
    selectedJobId.value = created.id;
    selectedJob.value = created;
    jobsPagination.value.page = 0;
    await loadJobs();
  } catch (e) {
    installError.value = e.message || 'Не удалось запустить install job';
  } finally {
    installLoading.value = false;
  }
};

const selectJob = async (jobId) => {
  if (selectedJobId.value === jobId) {
    selectedJobId.value = null;
    selectedJob.value = null;
    return;
  }
  selectedJobId.value = jobId;
  await loadSelectedJob();
};

onMounted(async () => {
  await Promise.all([loadGroups(), loadPackages(), loadJobs()]);
  jobsTimer = window.setInterval(() => {
    if (jobsLoading.value || jobDetailLoading.value) {
      return;
    }
    loadJobs();
  }, AUTO_REFRESH_MS);
});

onBeforeUnmount(() => {
  if (jobsTimer) {
    window.clearInterval(jobsTimer);
  }
});
</script>

<style scoped>
.intro {
  display: grid;
  gap: 8px;
}

.intro h2 {
  margin: 0;
}

.install-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 0.9fr);
  gap: 14px;
  align-items: start;
}

.column,
.stack,
.job-list,
.target-list,
.package-list,
.property-list,
.jobs-pagination,
.pagination-actions,
.pagination-meta {
  display: grid;
  gap: 12px;
}

.column,
.package-item,
.job-item,
.target-item,
.detail-card {
  min-width: 0;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.overline {
  color: var(--muted);
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.14em;
  margin-bottom: 6px;
}

.section-head h3,
.package-head h4,
.job-head h4,
.target-head h4 {
  margin: 0;
}

.package-summary,
.actions,
.archive-meta,
.selection-row,
.inline-actions,
.package-subline,
.job-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  align-items: center;
}

.job-actions {
  justify-content: flex-end;
}

.jobs-pagination {
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.pagination-meta {
  grid-template-columns: repeat(2, max-content);
  gap: 16px;
  color: var(--muted);
  font-size: 0.92rem;
}

.pagination-actions {
  grid-template-columns: max-content max-content max-content;
  justify-content: space-between;
  align-items: center;
}

.page-size-field {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--muted);
  font-size: 0.92rem;
}

.page-size-field select {
  min-width: 84px;
}

.danger-outline {
  border-color: rgba(255, 107, 107, 0.55);
  color: #ff8d8d;
}

.danger-outline:hover:not(:disabled) {
  border-color: rgba(255, 107, 107, 0.8);
  background: rgba(255, 107, 107, 0.12);
}

.package-item,
.job-item,
.target-item,
.detail-card {
  padding: 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.package-item.active,
.job-item.active {
  border-color: rgba(92, 240, 199, 0.45);
  box-shadow: 0 0 0 1px rgba(92, 240, 199, 0.15);
}

.package-head,
.job-head,
.target-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.package-body,
.job-body,
.targets-block,
.log-block {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  color: var(--text);
  align-items: flex-start;
}

.meta-row span:last-child,
.package-head h4,
.job-head h4,
.target-head h4 {
  min-width: 0;
  overflow-wrap: anywhere;
}

.label,
.muted {
  color: var(--muted);
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.field.full,
.full,
.pc-tree-wrap {
  grid-column: 1 / -1;
}

.pc-tree-wrap {
  max-height: 720px;
  overflow: auto;
  padding-right: 4px;
}

.checkbox-grid {
  display: grid;
  gap: 8px;
}

.check-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
}

.property-row {
  display: grid;
  grid-template-columns: minmax(0, 0.8fr) minmax(0, 1fr) auto;
  gap: 10px;
}

.job-detail-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
}

.job-detail-panel {
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}

.job-detail-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.compact {
  padding: 9px 12px;
  font-size: 13px;
}

.configured {
  color: var(--success);
}

.unconfigured {
  color: var(--warning);
}

.badge.warning {
  color: var(--warning);
}

.empty {
  color: var(--muted);
  margin: 0;
}

.error {
  color: var(--danger);
}

.success {
  color: var(--success);
}

.hint {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.45;
}

.target-log {
  margin-top: 10px;
}

@media (max-width: 1500px) {
  .install-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 1100px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .property-row {
    grid-template-columns: 1fr;
  }

  .meta-row,
  .package-head,
  .job-head,
  .job-detail-head,
  .target-head,
  .section-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .pagination-meta,
  .pagination-actions {
    grid-template-columns: 1fr;
    justify-content: stretch;
  }
}

@media (max-width: 640px) {
  .inline-actions,
  .job-actions,
  .selection-row {
    flex-direction: column;
    align-items: stretch;
  }

  .inline-actions .btn,
  .job-actions .btn,
  .selection-row .btn {
    width: 100%;
  }

  .pc-tree-wrap {
    max-height: 520px;
  }
}
</style>
