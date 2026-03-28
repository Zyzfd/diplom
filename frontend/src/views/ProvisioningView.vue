<template>
  <div class="card intro">
    <h2>Автоматическое развертывание агента для ПК</h2>
    <p class="tagline">
      SSH-подключение к Linux и Windows, запуск установки агента и мониторинг фоновых заданий.
      Токен регистрации для подключения выпускается и отзывается сервером автоматически.
    </p>
  </div>

  <div class="provisioning-grid">
    <div class="column">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">SSH-доступ</div>
            <h3>Список учетных данных</h3>
          </div>
          <button class="btn secondary" :disabled="credentialsLoading" @click="loadCredentials">
            Обновить
          </button>
        </div>

        <div class="table-wrap table-wrap-credentials">
          <table class="table credentials-table">
            <thead>
              <tr>
                <th>Имя</th>
                <th>Логин</th>
                <th>Тип</th>
                <th>Действие</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="credential in credentials" :key="credential.id">
                <td>{{ credential.name }}</td>
                <td>{{ credential.username }}</td>
                <td><span class="chip">Пароль</span></td>
                <td>
                  <div class="inline-actions">
                    <button
                      class="btn danger btn-small"
                      :disabled="deletingCredentialId === credential.id"
                      @click="removeCredential(credential)"
                    >
                      {{ deletingCredentialId === credential.id ? 'Удаление...' : 'Удалить' }}
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="!credentials.length">
                <td colspan="4" class="empty">Учетных данных пока нет</td>
              </tr>
            </tbody>
          </table>
        </div>
        <div class="credentials-cards">
          <article v-for="credential in credentials" :key="`card-${credential.id}`" class="credential-card">
            <div class="credential-card-head">
              <div>
                <strong>{{ credential.name }}</strong>
                <div class="meta">{{ credential.username }}</div>
              </div>
              <span class="chip">Пароль</span>
            </div>
            <button
              class="btn danger btn-small"
              :disabled="deletingCredentialId === credential.id"
              @click="removeCredential(credential)"
            >
              {{ deletingCredentialId === credential.id ? 'Удаление...' : 'Удалить' }}
            </button>
          </article>
          <div v-if="!credentials.length" class="empty credentials-cards-empty">Учетных данных пока нет</div>
        </div>
        <p v-if="credentialsError" class="error">{{ credentialsError }}</p>
      </div>

      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Новые учетные данные</div>
            <h3>Добавить SSH-доступ</h3>
          </div>
        </div>
        <form class="form-grid" @submit.prevent="createCredential">
          <div class="field">
            <label for="credName">Имя</label>
            <input id="credName" v-model="credentialForm.name" required />
          </div>
          <div class="field">
            <label for="credUser">SSH пользователь</label>
            <input id="credUser" v-model="credentialForm.username" required />
          </div>
          <div class="field full">
            <label for="credSecret">Пароль</label>
            <input
              id="credSecret"
              v-model="credentialForm.secret"
              type="password"
              autocomplete="new-password"
              required
              placeholder="Введите SSH пароль"
            />
          </div>
          <p class="hint full">
            Пароль хранится на сервере в зашифрованном виде и используется для password-based SSH.
          </p>
          <button class="btn full" type="submit" :disabled="credentialSubmitLoading">
            {{ credentialSubmitLoading ? 'Сохраняю...' : 'Сохранить учетные данные' }}
          </button>
        </form>
        <p v-if="credentialError" class="error">{{ credentialError }}</p>
        <p v-if="credentialSuccess" class="success">{{ credentialSuccess }}</p>
      </div>
    </div>

    <div class="column">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Новое задание</div>
            <h3>Запуск автоматического развертывания</h3>
          </div>
        </div>
        <p class="hint">
          При запуске задания сервер выпускает одноразовый токен регистрации и записывает его в
          <code>conf.json</code> как поле <code>group</code>. В форме ниже указывайте целевую
          группу ПК, а не сам токен.
        </p>
        <form class="form-grid" @submit.prevent="startJob">
          <div class="field">
            <label for="targetHost">Целевой хост</label>
            <input id="targetHost" v-model.trim="jobForm.targetHost" required />
          </div>
          <div class="field">
            <label for="targetPort">Целевой порт</label>
            <input id="targetPort" v-model.number="jobForm.targetPort" type="number" min="1" max="65535" />
          </div>
          <div class="field">
            <label for="targetOs">Целевая ОС</label>
            <select id="targetOs" v-model="jobForm.targetOs" required>
              <option value="LINUX">LINUX</option>
              <option value="WINDOWS">WINDOWS</option>
            </select>
          </div>
          <div class="field">
            <label for="credentialId">Учетные данные</label>
            <select id="credentialId" v-model.number="jobForm.credentialId" required>
              <option :value="null" disabled>Выберите учетные данные</option>
              <option
                v-for="credential in credentials"
                :key="credential.id"
                :value="credential.id"
              >
                {{ credential.name }} ({{ credential.username }})
              </option>
            </select>
          </div>
          <div class="field full">
            <label for="serverUrl">URL сервера</label>
            <input id="serverUrl" v-model.trim="jobForm.serverUrl" required />
          </div>
          <div class="field">
            <label for="pcGroup">Группа ПК</label>
            <input id="pcGroup" v-model.trim="jobForm.pcGroup" list="pc-groups" required />
            <datalist id="pc-groups">
              <option v-for="group in groups" :key="group.id" :value="group.name"></option>
            </datalist>
          </div>
          <div class="field">
            <label for="pcName">Имя ПК (опционально)</label>
            <input id="pcName" v-model.trim="jobForm.pcName" />
          </div>
          <div class="field full">
            <label>Автоматические параметры</label>
            <input
              type="text"
              value="Сетевой адаптер, порт агента и URL загрузки агента для ПК определяются автоматически"
              disabled
            />
          </div>
          <div class="field">
            <label for="serviceName">Имя службы (опционально)</label>
            <input id="serviceName" v-model.trim="jobForm.serviceName" />
          </div>
          <div class="field">
            <label for="clientInstallPath">Путь установки (опционально)</label>
            <input id="clientInstallPath" v-model.trim="jobForm.clientInstallPath" />
          </div>
          <div class="field full">
            <label for="configPath">Путь к конфигурации (опционально)</label>
            <input id="configPath" v-model.trim="jobForm.configPath" />
          </div>
          <label class="toggle full">
            <input v-model="jobForm.useSudo" type="checkbox" />
            Использовать sudo (для Linux)
          </label>
          <div v-if="jobForm.targetOs === 'LINUX' && jobForm.useSudo" class="field full">
            <label for="sudoPassword">Пароль sudo (опционально)</label>
            <input
              id="sudoPassword"
              v-model="jobForm.sudoPassword"
              type="password"
              autocomplete="new-password"
              placeholder="Если sudo требует пароль"
            />
          </div>
          <button class="btn full" type="submit" :disabled="jobSubmitLoading">
            {{ jobSubmitLoading ? 'Запускаю...' : 'Запустить развертывание' }}
          </button>
        </form>
        <p v-if="jobError" class="error">{{ jobError }}</p>
        <p v-if="jobSuccess" class="success">{{ jobSuccess }}</p>
      </div>
    </div>
  </div>

  <div class="card">
    <div class="section-head">
      <div>
        <div class="overline">Мониторинг</div>
        <h3>Последние задания развертывания</h3>
      </div>
      <div class="actions">
        <span class="chip">Всего: {{ jobsPagination.totalElements }}</span>
        <span class="chip">Автообновление: 5 с</span>
        <button class="btn secondary" :disabled="jobsLoading" @click="loadJobs">
          Обновить
        </button>
      </div>
    </div>

    <div class="table-wrap table-wrap-jobs">
      <table class="table jobs-table">
        <thead>
          <tr>
            <th>ID</th>
            <th>Статус</th>
            <th>Цель</th>
            <th>OS</th>
            <th>Учетные данные</th>
            <th>Токен регистрации</th>
            <th>Создана</th>
            <th>Завершена</th>
            <th>Сообщение</th>
            <th>Действие</th>
          </tr>
        </thead>
        <tbody>
          <template v-for="job in jobs" :key="job.id">
            <tr
              :class="{ selected: selectedJobId === job.id }"
              @click="selectJob(job.id)"
            >
              <td>#{{ job.id }}</td>
              <td><span class="badge" :class="statusClass(job.status)">{{ job.status }}</span></td>
              <td>{{ job.targetHost }}:{{ job.targetPort }}</td>
              <td>{{ job.targetOs }}</td>
              <td>{{ credentialName(job.credentialId) }}</td>
              <td>
                <div class="token-cell">
                  <span>{{ tokenIdLabel(job) }}</span>
                  <span class="badge" :class="tokenClass(job)">
                    {{ tokenState(job) }}
                  </span>
                </div>
              </td>
              <td>{{ formatDate(job.createdAt) }}</td>
              <td>{{ formatDate(job.finishedAt) }}</td>
              <td class="message">{{ job.statusMessage || '-' }}</td>
              <td>
                <button
                  class="btn danger btn-small"
                  :disabled="deletingJobId === job.id"
                  @click.stop="removeJob(job)"
                >
                  {{ deletingJobId === job.id ? 'Удаление...' : 'Удалить' }}
                </button>
              </td>
            </tr>
            <tr v-if="selectedJobId === job.id" class="job-detail-row">
              <td colspan="10">
                <div class="job-detail-panel">
                  <div class="job-detail-head">
                    <div>
                      <div class="overline">Задание #{{ job.id }}</div>
                      <h4>Детали выполнения</h4>
                    </div>
                    <button
                      class="btn secondary btn-small"
                      :disabled="jobDetailLoading"
                      @click.stop="loadJobDetail(job.id)"
                    >
                      {{ jobDetailLoading ? 'Обновление...' : 'Обновить детали' }}
                    </button>
                  </div>
                  <div v-if="selectedJobDetail?.id === job.id" class="grid-2 meta-grid">
                    <div class="meta-item">
                      <span class="meta-label">Статус</span>
                      <span class="badge" :class="statusClass(selectedJobDetail.status)">
                        {{ selectedJobDetail.status }}
                      </span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Цель</span>
                      <span>{{ selectedJobDetail.targetHost }}:{{ selectedJobDetail.targetPort }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Учетные данные</span>
                      <span>{{ credentialName(selectedJobDetail.credentialId) }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">OS</span>
                      <span>{{ selectedJobDetail.targetOs }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Server URL</span>
                      <span>{{ selectedJobDetail.serverUrl }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Группа</span>
                      <span>{{ selectedJobDetail.pcGroup }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Служба</span>
                      <span>{{ selectedJobDetail.serviceName }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Adapter</span>
                      <span>{{ selectedJobDetail.adapter }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Порт агента</span>
                      <span>{{ selectedJobDetail.machinePort }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">URL загрузки агента</span>
                      <span>{{ selectedJobDetail.clientDownloadUrl }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Использовать sudo</span>
                      <span>{{ selectedJobDetail.useSudo ? 'true' : 'false' }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Токен регистрации</span>
                      <span>{{ tokenIdLabel(selectedJobDetail) }}</span>
                    </div>
                    <div class="meta-item">
                      <span class="meta-label">Срок действия токена</span>
                      <span>{{ formatDate(selectedJobDetail.enrollmentTokenExpiresAt) }}</span>
                    </div>
                  </div>
                  <p v-else class="empty">Загружаю детали задания...</p>
                  <p v-if="selectedJobDetail?.id === job.id" class="status-message">
                    {{ selectedJobDetail.statusMessage || '-' }}
                  </p>
                  <code v-if="selectedJobDetail?.id === job.id" class="pre log">
                    {{ selectedJobDetail.executionLog || 'Лог пока пуст' }}
                  </code>
                </div>
              </td>
            </tr>
          </template>
          <tr v-if="!jobs.length">
            <td colspan="10" class="empty">Заданий пока нет</td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="jobs-cards">
      <article
        v-for="job in jobs"
        :key="`card-${job.id}`"
        class="job-card"
        :class="{ selected: selectedJobId === job.id }"
        @click="selectJob(job.id)"
      >
        <div class="job-card-head">
          <div class="job-card-title">
            <strong>#{{ job.id }}</strong>
            <span class="badge" :class="statusClass(job.status)">{{ job.status }}</span>
          </div>
          <button
            class="btn danger btn-small"
            :disabled="deletingJobId === job.id"
            @click.stop="removeJob(job)"
          >
            {{ deletingJobId === job.id ? 'Удаление...' : 'Удалить' }}
          </button>
        </div>
        <div class="job-card-grid">
          <div class="meta-item">
            <span class="meta-label">Target</span>
            <span>{{ job.targetHost }}:{{ job.targetPort }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">OS</span>
            <span>{{ job.targetOs }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">Учетные данные</span>
            <span>{{ credentialName(job.credentialId) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">Токен регистрации</span>
            <span class="token-cell">
              <span>{{ tokenIdLabel(job) }}</span>
              <span class="badge" :class="tokenClass(job)">
                {{ tokenState(job) }}
              </span>
            </span>
          </div>
          <div class="meta-item">
            <span class="meta-label">Создана</span>
            <span>{{ formatDate(job.createdAt) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">Финиш</span>
            <span>{{ formatDate(job.finishedAt) }}</span>
          </div>
        </div>
        <div class="meta-item">
          <span class="meta-label">Сообщение</span>
          <span class="job-card-message">{{ job.statusMessage || '-' }}</span>
        </div>
        <div v-if="selectedJobId === job.id" class="job-detail-panel">
          <div class="job-detail-head">
            <div>
              <div class="overline">Задание #{{ job.id }}</div>
              <h4>Детали выполнения</h4>
            </div>
            <button
              class="btn secondary btn-small"
              :disabled="jobDetailLoading"
              @click.stop="loadJobDetail(job.id)"
            >
              {{ jobDetailLoading ? 'Обновление...' : 'Обновить детали' }}
            </button>
          </div>
          <div v-if="selectedJobDetail?.id === job.id" class="grid-2 meta-grid">
            <div class="meta-item">
              <span class="meta-label">Статус</span>
              <span class="badge" :class="statusClass(selectedJobDetail.status)">
                {{ selectedJobDetail.status }}
              </span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Server URL</span>
              <span>{{ selectedJobDetail.serverUrl }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Группа</span>
              <span>{{ selectedJobDetail.pcGroup }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Служба</span>
              <span>{{ selectedJobDetail.serviceName }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Adapter</span>
              <span>{{ selectedJobDetail.adapter }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Порт агента</span>
              <span>{{ selectedJobDetail.machinePort }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">URL загрузки агента</span>
              <span>{{ selectedJobDetail.clientDownloadUrl }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Использовать sudo</span>
              <span>{{ selectedJobDetail.useSudo ? 'true' : 'false' }}</span>
            </div>
            <div class="meta-item">
              <span class="meta-label">Срок действия токена</span>
              <span>{{ formatDate(selectedJobDetail.enrollmentTokenExpiresAt) }}</span>
            </div>
          </div>
          <p v-else class="empty">Загружаю детали задания...</p>
          <p v-if="selectedJobDetail?.id === job.id" class="status-message">
            {{ selectedJobDetail.statusMessage || '-' }}
          </p>
          <code v-if="selectedJobDetail?.id === job.id" class="pre log">
            {{ selectedJobDetail.executionLog || 'Лог пока пуст' }}
          </code>
        </div>
      </article>
      <div v-if="!jobs.length" class="empty jobs-cards-empty">Заданий пока нет</div>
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
          class="btn secondary btn-small"
          :disabled="jobsLoading || jobsPagination.first"
          @click="changeJobsPage(jobsPagination.page - 1)"
        >
          Назад
        </button>
        <button
          class="btn secondary btn-small"
          :disabled="jobsLoading || jobsPagination.last"
          @click="changeJobsPage(jobsPagination.page + 1)"
        >
          Вперед
        </button>
      </div>
    </div>
    <p v-if="jobsError" class="error">{{ jobsError }}</p>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue';
import { fetchGroups } from '@/api/pcs';
import {
  createProvisioningCredential,
  deleteProvisioningCredential,
  deleteProvisioningJob,
  fetchProvisioningCredentials,
  fetchProvisioningJobById,
  fetchProvisioningJobs,
  startProvisioningJob
} from '@/api/provisioning';

const JOBS_PAGE_SIZE_OPTIONS = [5, 10, 20, 50];
const credentials = ref([]);
const groups = ref([]);
const jobs = ref([]);
const jobsPagination = ref({
  page: 0,
  size: 5,
  totalElements: 0,
  totalPages: 0,
  first: true,
  last: true
});
const selectedJobId = ref(null);
const selectedJobDetail = ref(null);

const credentialsLoading = ref(false);
const credentialSubmitLoading = ref(false);
const jobsLoading = ref(false);
const jobDetailLoading = ref(false);
const jobSubmitLoading = ref(false);
const deletingCredentialId = ref(null);
const deletingJobId = ref(null);

const credentialsError = ref('');
const credentialError = ref('');
const credentialSuccess = ref('');
const jobsError = ref('');
const jobError = ref('');
const jobSuccess = ref('');

const pollIntervalMs = 5000;
let pollTimer = null;

const credentialForm = reactive({
  name: '',
  username: '',
  secret: ''
});

const apiServerDefault = import.meta.env.VITE_API_URL || window.location.origin;
const jobForm = reactive({
  targetHost: '',
  targetPort: 22,
  targetOs: 'LINUX',
  credentialId: null,
  serverUrl: apiServerDefault,
  pcGroup: '',
  pcName: '',
  serviceName: '',
  clientInstallPath: '',
  configPath: '',
  useSudo: false,
  sudoPassword: ''
});

const credentialNames = computed(() => {
  const names = {};
  credentials.value.forEach((credential) => {
    names[credential.id] = credential.name;
  });
  return names;
});

const credentialName = (id) => credentialNames.value[id] || `#${id}`;
const visibleJobsTotalPages = computed(() => Math.max(jobsPagination.value.totalPages, 1));

const formatDate = (value) => {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '-';
  return new Intl.DateTimeFormat('ru-RU', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  }).format(date);
};

const statusClass = (status) => {
  if (status === 'SUCCEEDED') return 'success';
  if (status === 'FAILED') return 'danger';
  if (status === 'RUNNING') return 'warning';
  return 'muted';
};

const isTokenExpired = (job) => {
  if (!job?.enrollmentTokenExpiresAt) return false;
  const expiresAt = new Date(job.enrollmentTokenExpiresAt).getTime();
  return Number.isFinite(expiresAt) && expiresAt < Date.now();
};

const tokenState = (job) => {
  if (!job?.enrollmentTokenId) return 'не выдан';
  if (isTokenExpired(job)) return 'истек';
  if (job.status === 'SUCCEEDED') return 'выдан';
  if (job.status === 'FAILED') return 'активен';
  return 'выпускается';
};

const tokenClass = (job) => {
  const state = tokenState(job);
  if (state === 'истек') return 'danger';
  if (state === 'выдан') return 'success';
  if (state === 'активен') return 'warning';
  return 'muted';
};

const tokenIdLabel = (job) => (job?.enrollmentTokenId ? `#${job.enrollmentTokenId}` : '-');

const loadGroups = async () => {
  try {
    groups.value = await fetchGroups();
    if (!jobForm.pcGroup && groups.value.length) {
      jobForm.pcGroup = groups.value[0].name;
    }
  } catch {
    // group suggestions are optional in this UI
  }
};

const loadCredentials = async () => {
  credentialsLoading.value = true;
  credentialsError.value = '';
  try {
    credentials.value = await fetchProvisioningCredentials();
    if (!jobForm.credentialId) {
      if (credentials.value.length) {
        jobForm.credentialId = credentials.value[0].id;
      }
    }
  } catch (e) {
    credentialsError.value = e.message || 'Не удалось загрузить учетные данные';
  } finally {
    credentialsLoading.value = false;
  }
};

const createCredential = async () => {
  credentialSubmitLoading.value = true;
  credentialError.value = '';
  credentialSuccess.value = '';
  try {
    await createProvisioningCredential({
      name: credentialForm.name.trim(),
      username: credentialForm.username.trim(),
      secret: credentialForm.secret
    });
    credentialSuccess.value = 'Учетные данные сохранены';
    credentialForm.name = '';
    credentialForm.username = '';
    credentialForm.secret = '';
    await loadCredentials();
  } catch (e) {
    credentialError.value = e.message || 'Не удалось сохранить учетные данные';
  } finally {
    credentialSubmitLoading.value = false;
  }
};

const removeCredential = async (credential) => {
  credentialsError.value = '';
  if (deletingCredentialId.value !== null) return;
  const accepted = window.confirm(`Удалить учетные данные "${credential.name}"?`);
  if (!accepted) return;
  deletingCredentialId.value = credential.id;
  try {
    try {
      await deleteProvisioningCredential(credential.id);
    } catch (e) {
      const blockedByJobs = (e?.message || '').includes(
        'Cannot delete provisioning credential because it is used by existing jobs'
      );
      if (!blockedByJobs) {
        throw e;
      }
      const acceptedCascade = window.confirm(
        `Учетные данные "${credential.name}" используются в заданиях.\nУдалить их вместе со всеми связанными заданиями?`
      );
      if (!acceptedCascade) {
        return;
      }
      await deleteProvisioningCredential(credential.id, true);
      await loadJobs();
      await syncSelectedJob();
    }

    credentials.value = credentials.value.filter((item) => item.id !== credential.id);
    if (jobForm.credentialId === credential.id) {
      jobForm.credentialId = credentials.value.length ? credentials.value[0].id : null;
    }
  } catch (e) {
    credentialsError.value = e.message || 'Не удалось удалить учетные данные';
  } finally {
    deletingCredentialId.value = null;
  }
};

const removeJob = async (job) => {
  jobsError.value = '';
  if (deletingJobId.value !== null) return;
  const accepted = window.confirm(`Удалить задание #${job.id}?`);
  if (!accepted) return;
  deletingJobId.value = job.id;
  try {
    try {
      await deleteProvisioningJob(job.id);
    } catch (e) {
      const activeJob = (e?.message || '').includes('Cannot delete active provisioning job');
      if (!activeJob) {
        throw e;
      }
      const forceAccepted = window.confirm(
        `Задание #${job.id} сейчас активно (${job.status}).\nОстановить его и удалить принудительно?`
      );
      if (!forceAccepted) {
        return;
      }
      await deleteProvisioningJob(job.id, true);
    }
    await loadJobs();
  } catch (e) {
    jobsError.value = e.message || 'Не удалось удалить задание';
  } finally {
    deletingJobId.value = null;
  }
};

const normalizeOptional = (value) => {
  const normalized = typeof value === 'string' ? value.trim() : value;
  return normalized === '' ? null : normalized;
};

const startJob = async () => {
  jobSubmitLoading.value = true;
  jobError.value = '';
  jobSuccess.value = '';
  try {
    const job = await startProvisioningJob({
      targetHost: jobForm.targetHost.trim(),
      targetPort: Number(jobForm.targetPort),
      targetOs: jobForm.targetOs,
      credentialId: jobForm.credentialId,
      serverUrl: jobForm.serverUrl.trim(),
      pcGroup: jobForm.pcGroup.trim(),
      pcName: normalizeOptional(jobForm.pcName),
      serviceName: normalizeOptional(jobForm.serviceName),
      clientInstallPath: normalizeOptional(jobForm.clientInstallPath),
      configPath: normalizeOptional(jobForm.configPath),
      useSudo: Boolean(jobForm.useSudo),
      sudoPassword:
        jobForm.targetOs === 'LINUX' && jobForm.useSudo
          ? normalizeOptional(jobForm.sudoPassword)
          : null
    });
    jobSuccess.value = `Задание #${job.id} запущено. Токен будет выпущен после перехода в RUNNING.`;
    jobForm.sudoPassword = '';
    jobsPagination.value.page = 0;
    await loadJobs();
    await selectJob(job.id);
  } catch (e) {
    jobError.value = e.message || 'Не удалось запустить задание';
  } finally {
    jobSubmitLoading.value = false;
  }
};

const loadJobs = async (options = {}) => {
  const { allowPageFallback = true } = options;
  jobsLoading.value = true;
  jobsError.value = '';
  try {
    const response = await fetchProvisioningJobs({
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
      selectedJobDetail.value = null;
    } else if (selectedJobId.value) {
      await loadJobDetail(selectedJobId.value);
    }
  } catch (e) {
    jobsError.value = e.message || 'Не удалось загрузить список заданий';
  } finally {
    jobsLoading.value = false;
  }
};

const loadJobDetail = async (jobId) => {
  if (!jobId) return;
  jobDetailLoading.value = true;
  jobsError.value = '';
  try {
    selectedJobDetail.value = await fetchProvisioningJobById(jobId);
  } catch (e) {
    jobsError.value = e.message || 'Не удалось загрузить детали задания';
  } finally {
    jobDetailLoading.value = false;
  }
};

const selectJob = async (jobId) => {
  if (selectedJobId.value === jobId) {
    selectedJobId.value = null;
    selectedJobDetail.value = null;
    return;
  }
  selectedJobId.value = jobId;
  await loadJobDetail(jobId);
};

const syncSelectedJob = async () => {
  if (!selectedJobId.value) return;
  const stillVisible = jobs.value.some((job) => job.id === selectedJobId.value);
  if (!stillVisible) {
    selectedJobId.value = null;
    selectedJobDetail.value = null;
    return;
  }
  await loadJobDetail(selectedJobId.value);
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

const startPolling = () => {
  pollTimer = setInterval(async () => {
    await loadJobs();
  }, pollIntervalMs);
};

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer);
    pollTimer = null;
  }
};

onMounted(async () => {
  await Promise.all([loadCredentials(), loadGroups(), loadJobs()]);
  startPolling();
});

onUnmounted(() => {
  stopPolling();
});
</script>

<style scoped>
.intro h2 {
  margin: 0 0 8px;
}
.column {
  display: grid;
  gap: 14px;
  min-width: 0;
}
.provisioning-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(340px, 0.8fr);
  gap: 14px;
  align-items: start;
}
.section-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
}
.section-head h3 {
  margin: 0;
}
.job-detail-head h4 {
  margin: 0;
}
.overline {
  color: var(--muted);
  text-transform: uppercase;
  font-size: 11px;
  letter-spacing: 0.08em;
}
.actions {
  display: flex;
  gap: 10px;
  align-items: center;
  flex-wrap: wrap;
}
.hint {
  margin: 0 0 12px;
  color: var(--muted);
  font-size: 13px;
}
.hint code {
  font-size: 12px;
}
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(160px, 1fr));
  gap: 12px;
}
.form-grid .full {
  grid-column: 1 / -1;
}
.btn-small {
  padding: 7px 10px;
  font-size: 12px;
}
.inline-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.toggle {
  display: inline-flex;
  gap: 8px;
  align-items: center;
  color: var(--text);
}
.table-wrap {
  width: 100%;
  max-width: 100%;
  overflow: auto;
  scrollbar-gutter: stable both-edges;
  overscroll-behavior: contain;
}
.table-wrap-credentials {
  max-height: min(36vh, 280px);
}
.table-wrap-jobs {
  max-height: min(62vh, 560px);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.04);
  background: rgba(255, 255, 255, 0.015);
}
.credentials-table {
  min-width: 560px;
}
.credentials-cards {
  display: none;
  gap: 12px;
}
.credential-card {
  display: grid;
  gap: 12px;
  padding: 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
}
.credential-card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.jobs-pagination,
.pagination-actions,
.pagination-meta {
  display: grid;
  gap: 12px;
}
.jobs-table tbody tr {
  cursor: pointer;
}
.jobs-table {
  min-width: 1080px;
}
.jobs-table thead th {
  position: sticky;
  top: 0;
  z-index: 1;
  background: #171b24;
}
.jobs-table tbody tr.selected td {
  background: rgba(92, 240, 199, 0.08);
}
.job-detail-row td {
  padding: 0;
  cursor: default;
}
.job-detail-row:hover td {
  background: transparent;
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
.jobs-cards {
  display: none;
  gap: 12px;
}
.job-card {
  display: grid;
  gap: 12px;
  padding: 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.05);
  cursor: pointer;
}
.job-card.selected {
  border-color: rgba(92, 240, 199, 0.45);
  background: rgba(92, 240, 199, 0.06);
}
.job-card-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}
.job-card-title {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.job-card-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}
.job-card-message {
  white-space: normal;
  word-break: break-word;
}
.jobs-cards-empty {
  padding: 12px 0 0;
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
.meta-grid {
  margin-bottom: 10px;
}
.meta-item {
  display: grid;
  gap: 6px;
}
.meta-label {
  font-size: 12px;
  color: var(--muted);
}
.status-message {
  margin: 10px 0;
}
.log {
  max-height: 420px;
  overflow: auto;
}
.message {
  max-width: 320px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.token-cell {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.error {
  color: var(--danger);
  margin-top: 10px;
}
.success {
  color: var(--success);
  margin-top: 10px;
}
.empty {
  color: var(--muted);
}

@media (max-width: 900px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 1400px) {
  .provisioning-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 1500px) {
  .table-wrap-jobs {
    display: none;
  }
  .jobs-cards {
    display: grid;
  }
}

@media (max-width: 720px) {
  .table-wrap-credentials {
    display: none;
  }
  .credentials-cards {
    display: grid;
  }
  .job-card-grid {
    grid-template-columns: 1fr;
  }
  .job-card-head {
    align-items: flex-start;
    flex-direction: column;
  }
  .credential-card-head,
  .pagination-meta,
  .pagination-actions {
    grid-template-columns: 1fr;
    flex-direction: column;
    align-items: flex-start;
  }
  .job-detail-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
