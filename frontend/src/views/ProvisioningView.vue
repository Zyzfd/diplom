<template>
  <div class="card intro">
    <h2>Автопровижининг ClientMachine</h2>
    <p class="tagline">
      SSH-подключение к Linux/Windows, запуск установки и мониторинг асинхронных job.
      Enrollment token для регистрации теперь выпускается и гасится сервером автоматически.
    </p>
  </div>

  <div class="provisioning-grid">
    <div class="column">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">SSH креды</div>
            <h3>Список credential</h3>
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
                <td><span class="chip">{{ credential.authType }}</span></td>
                <td>
                  <div class="inline-actions">
                    <button
                      class="btn danger btn-small"
                      :disabled="deletingCredentialId === credential.id"
                      @click="removeCredential(credential)"
                    >
                      {{ deletingCredentialId === credential.id ? 'Deleting...' : 'Delete' }}
                    </button>
                  </div>
                </td>
              </tr>
              <tr v-if="!credentials.length">
                <td colspan="4" class="empty">Credential пока нет</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="credentialsError" class="error">{{ credentialsError }}</p>
      </div>

      <div class="card">
        <div class="section-head">
          <div>
            <div class="overline">Новый credential</div>
            <h3>Добавить SSH credential</h3>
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
          <div class="field">
            <label for="credType">Тип auth</label>
            <select id="credType" v-model="credentialForm.authType" required>
              <option value="SSH_PASSWORD">SSH_PASSWORD</option>
              <option value="SSH_PRIVATE_KEY">SSH_PRIVATE_KEY</option>
            </select>
          </div>
          <div class="field full">
            <label for="credSecret">{{ credentialSecretLabel }}</label>
            <input
              v-if="credentialForm.authType === 'SSH_PASSWORD'"
              id="credSecret"
              v-model="credentialForm.secret"
              type="password"
              autocomplete="new-password"
              required
              :placeholder="credentialSecretPlaceholder"
            />
            <textarea
              v-else
              id="credSecret"
              v-model="credentialForm.secret"
              rows="7"
              required
              :placeholder="credentialSecretPlaceholder"
            />
          </div>
          <p class="hint full">
            {{ credentialSecretHint }}
          </p>
          <button class="btn full" type="submit" :disabled="credentialSubmitLoading">
            {{ credentialSubmitLoading ? 'Сохраняю...' : 'Создать credential' }}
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
            <div class="overline">Новая job</div>
            <h3>Запуск провижининга</h3>
          </div>
        </div>
        <p class="hint">
          При запуске job сервер выпускает одноразовый enrollment token и записывает его в
          <code>conf.json</code> как поле <code>group</code>. В форме ниже указывайте целевую
          группу ПК, а не токен.
        </p>
        <form class="form-grid" @submit.prevent="startJob">
          <div class="field">
            <label for="targetHost">Target host</label>
            <input id="targetHost" v-model.trim="jobForm.targetHost" required />
          </div>
          <div class="field">
            <label for="targetPort">Target port</label>
            <input id="targetPort" v-model.number="jobForm.targetPort" type="number" min="1" max="65535" />
          </div>
          <div class="field">
            <label for="targetOs">Target OS</label>
            <select id="targetOs" v-model="jobForm.targetOs" required>
              <option value="LINUX">LINUX</option>
              <option value="WINDOWS">WINDOWS</option>
            </select>
          </div>
          <div class="field">
            <label for="credentialId">Credential</label>
            <select id="credentialId" v-model.number="jobForm.credentialId" required>
              <option :value="null" disabled>Выберите credential</option>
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
            <label for="serverUrl">Server URL</label>
            <input id="serverUrl" v-model.trim="jobForm.serverUrl" required />
          </div>
          <div class="field">
            <label for="pcGroup">PC Group</label>
            <input id="pcGroup" v-model.trim="jobForm.pcGroup" list="pc-groups" required />
            <datalist id="pc-groups">
              <option v-for="group in groups" :key="group.id" :value="group.name"></option>
            </datalist>
          </div>
          <div class="field">
            <label for="pcName">PC name (optional)</label>
            <input id="pcName" v-model.trim="jobForm.pcName" />
          </div>
          <div class="field full">
            <label>Auto settings</label>
            <input
              type="text"
              value="Adapter, machine port и client download URL определяются автоматически"
              disabled
            />
          </div>
          <div class="field">
            <label for="serviceName">Service name (optional)</label>
            <input id="serviceName" v-model.trim="jobForm.serviceName" />
          </div>
          <div class="field">
            <label for="clientInstallPath">Install path (optional)</label>
            <input id="clientInstallPath" v-model.trim="jobForm.clientInstallPath" />
          </div>
          <div class="field full">
            <label for="configPath">Config path (optional)</label>
            <input id="configPath" v-model.trim="jobForm.configPath" />
          </div>
          <label class="toggle full">
            <input v-model="jobForm.useSudo" type="checkbox" />
            useSudo (для Linux)
          </label>
          <div v-if="jobForm.targetOs === 'LINUX' && jobForm.useSudo" class="field full">
            <label for="sudoPassword">Sudo password (optional)</label>
            <input
              id="sudoPassword"
              v-model="jobForm.sudoPassword"
              type="password"
              autocomplete="new-password"
              placeholder="Если sudo требует пароль"
            />
          </div>
          <button class="btn full" type="submit" :disabled="jobSubmitLoading">
            {{ jobSubmitLoading ? 'Запускаю...' : 'Запустить job' }}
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
        <h3>Последние job</h3>
      </div>
      <div class="actions">
        <span class="chip">Автообновление: 5с</span>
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
            <th>Target</th>
            <th>OS</th>
            <th>Credential</th>
            <th>Enrollment token</th>
            <th>Создана</th>
            <th>Финиш</th>
            <th>Сообщение</th>
            <th>Действие</th>
          </tr>
        </thead>
        <tbody>
          <tr
            v-for="job in jobs"
            :key="job.id"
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
                {{ deletingJobId === job.id ? 'Deleting...' : 'Delete' }}
              </button>
            </td>
          </tr>
          <tr v-if="!jobs.length">
            <td colspan="10" class="empty">Job пока нет</td>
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
            {{ deletingJobId === job.id ? 'Deleting...' : 'Delete' }}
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
            <span class="meta-label">Credential</span>
            <span>{{ credentialName(job.credentialId) }}</span>
          </div>
          <div class="meta-item">
            <span class="meta-label">Enrollment token</span>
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
      </article>
      <div v-if="!jobs.length" class="empty jobs-cards-empty">Job пока нет</div>
    </div>
    <p v-if="jobsError" class="error">{{ jobsError }}</p>
  </div>

  <div v-if="selectedJobDetail" class="card">
    <div class="section-head">
      <div>
        <div class="overline">Job #{{ selectedJobDetail.id }}</div>
        <h3>Детали выполнения</h3>
      </div>
      <button class="btn secondary" :disabled="jobDetailLoading" @click="loadJobDetail(selectedJobDetail.id)">
        Обновить детали
      </button>
    </div>

    <div class="grid-2 meta-grid">
      <div class="meta-item">
        <span class="meta-label">Status</span>
        <span class="badge" :class="statusClass(selectedJobDetail.status)">
          {{ selectedJobDetail.status }}
        </span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Target</span>
        <span>{{ selectedJobDetail.targetHost }}:{{ selectedJobDetail.targetPort }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Credential</span>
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
        <span class="meta-label">Group</span>
        <span>{{ selectedJobDetail.pcGroup }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Service</span>
        <span>{{ selectedJobDetail.serviceName }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Adapter</span>
        <span>{{ selectedJobDetail.adapter }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Machine port</span>
        <span>{{ selectedJobDetail.machinePort }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Client download URL</span>
        <span>{{ selectedJobDetail.clientDownloadUrl }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">useSudo</span>
        <span>{{ selectedJobDetail.useSudo ? 'true' : 'false' }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Enrollment token</span>
        <span>{{ tokenIdLabel(selectedJobDetail) }}</span>
      </div>
      <div class="meta-item">
        <span class="meta-label">Token expires</span>
        <span>{{ formatDate(selectedJobDetail.enrollmentTokenExpiresAt) }}</span>
      </div>
    </div>

    <p class="status-message">{{ selectedJobDetail.statusMessage || '-' }}</p>
    <code class="pre log">{{ selectedJobDetail.executionLog || 'Лог пока пуст' }}</code>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, reactive, ref, watch } from 'vue';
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

const credentials = ref([]);
const groups = ref([]);
const jobs = ref([]);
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
  authType: 'SSH_PASSWORD',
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

const credentialSecretLabel = computed(() =>
  credentialForm.authType === 'SSH_PASSWORD' ? 'Пароль' : 'Приватный ключ'
);

const credentialSecretPlaceholder = computed(() =>
  credentialForm.authType === 'SSH_PASSWORD'
    ? 'Введите SSH пароль'
    : '-----BEGIN OPENSSH PRIVATE KEY-----'
);

const credentialSecretHint = computed(() =>
  credentialForm.authType === 'SSH_PASSWORD'
    ? 'Пароль хранится на сервере в зашифрованном виде и используется для password-based SSH.'
    : 'Указывай именно приватный ключ, не .pub, без passphrase и с сохраненными переносами строк.'
);

watch(
  () => credentialForm.authType,
  () => {
    credentialForm.secret = '';
    credentialError.value = '';
    credentialSuccess.value = '';
  }
);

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
  if (isTokenExpired(job)) return 'expired';
  if (job.status === 'SUCCEEDED') return 'issued';
  if (job.status === 'FAILED') return 'active';
  return 'issuing';
};

const tokenClass = (job) => {
  const state = tokenState(job);
  if (state === 'expired') return 'danger';
  if (state === 'issued') return 'success';
  if (state === 'active') return 'warning';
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
    credentialsError.value = e.message || 'Не удалось загрузить credential';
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
      authType: credentialForm.authType,
      secret: credentialForm.secret
    });
    credentialSuccess.value = 'Credential создан';
    credentialForm.name = '';
    credentialForm.username = '';
    credentialForm.secret = '';
    await loadCredentials();
  } catch (e) {
    credentialError.value = e.message || 'Не удалось создать credential';
  } finally {
    credentialSubmitLoading.value = false;
  }
};

const removeCredential = async (credential) => {
  credentialsError.value = '';
  if (deletingCredentialId.value !== null) return;
  const accepted = window.confirm(`Удалить credential "${credential.name}"?`);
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
        `Credential "${credential.name}" используется в job.\nУдалить credential и все связанные job?`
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
    credentialsError.value = e.message || 'Не удалось удалить credential';
  } finally {
    deletingCredentialId.value = null;
  }
};

const removeJob = async (job) => {
  jobsError.value = '';
  if (deletingJobId.value !== null) return;
  const accepted = window.confirm(`Удалить job #${job.id}?`);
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
        `Job #${job.id} сейчас активна (${job.status}).\nОстановить и удалить принудительно?`
      );
      if (!forceAccepted) {
        return;
      }
      await deleteProvisioningJob(job.id, true);
    }
    jobs.value = jobs.value.filter((item) => item.id !== job.id);
    if (selectedJobId.value === job.id) {
      selectedJobId.value = null;
      selectedJobDetail.value = null;
    }
  } catch (e) {
    jobsError.value = e.message || 'Не удалось удалить job';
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
    jobSuccess.value = `Job #${job.id} запущена. Токен будет выпущен при переходе job в RUNNING.`;
    jobForm.sudoPassword = '';
    await loadJobs();
    await selectJob(job.id);
  } catch (e) {
    jobError.value = e.message || 'Не удалось запустить job';
  } finally {
    jobSubmitLoading.value = false;
  }
};

const loadJobs = async () => {
  jobsLoading.value = true;
  jobsError.value = '';
  try {
    jobs.value = await fetchProvisioningJobs();
  } catch (e) {
    jobsError.value = e.message || 'Не удалось загрузить job';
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
    jobsError.value = e.message || 'Не удалось загрузить детали job';
  } finally {
    jobDetailLoading.value = false;
  }
};

const selectJob = async (jobId) => {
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

const startPolling = () => {
  pollTimer = setInterval(async () => {
    await loadJobs();
    await syncSelectedJob();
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
  .job-card-grid {
    grid-template-columns: 1fr;
  }
  .job-card-head {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
