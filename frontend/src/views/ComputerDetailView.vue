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
        <div><span class="label">Группа</span><span>{{ currentGroupName || 'Не указана' }}</span></div>
      </div>
      <div class="actions metadata-actions">
        <button class="btn secondary" type="button" @click="toggleMetadataEdit">
          {{ metadataEditing ? 'Скрыть редактирование' : 'Изменить имя и группу' }}
        </button>
      </div>
      <form v-if="metadataEditing" class="edit-grid" @submit.prevent="savePcMetadata">
        <div class="field">
          <label>Имя ПК</label>
          <input v-model.trim="metadataForm.name" maxlength="64" placeholder="Например: Бухгалтерия-01" />
        </div>
        <div class="field">
          <label>Группа</label>
          <input
            v-model.trim="metadataForm.groupName"
            list="pc-groups"
            maxlength="64"
            :disabled="groupsLoading || metadataSaving"
            placeholder="Выберите существующую или введите новую группу"
          />
          <small class="field-hint">Можно выбрать существующую группу или создать новую прямо из этого поля.</small>
        </div>
        <div class="actions full-span">
          <button class="btn secondary" type="button" :disabled="metadataSaving" @click="cancelMetadataEdit">
            Отмена
          </button>
          <button class="btn" type="submit" :disabled="!metadataDirty || metadataSaving || groupsLoading">
            {{ metadataSaving ? 'Сохраняю...' : 'Сохранить имя и группу' }}
          </button>
        </div>
      </form>
      <datalist id="pc-groups">
        <option v-for="group in groups" :key="group.id" :value="group.name" />
      </datalist>
      <div class="action-clusters">
        <section class="action-cluster">
          <div class="cluster-label">Обслуживание</div>
          <div class="actions">
            <button class="btn" @click="sendCommand('update')">Обновить систему</button>
            <button class="btn secondary" :disabled="clientUpdateLoading" @click="updateClient">
              {{ clientUpdateLoading ? 'Обновляю агент...' : 'Обновить агент для ПК' }}
            </button>
          </div>
        </section>

        <section class="action-cluster">
          <div class="cluster-label">Питание</div>
          <div class="cluster-hint">
            Magic packet сейчас отправляется на <strong>{{ wolTargetLabel }}</strong>.
            Автонастройка включает Wake-on-LAN на самом ПК и сохраняет эти параметры для веб-интерфейса.
            Для пробуждения после полного отключения также нужна поддержка BIOS/UEFI и сетевой карты.
          </div>
          <div class="actions">
            <button class="btn secondary" @click="wake">Включить (WOL)</button>
            <button
              v-if="supportsAutoWakeSetup"
              class="btn secondary"
              :disabled="!pc?.alive || wolSetupLoading"
              @click="autoConfigureWakeOnLan"
            >
              {{ wolSetupLoading ? 'Настраиваю WOL...' : 'Автонастроить WOL' }}
            </button>
            <button class="btn secondary" @click="sendCommand('reboot')">Перезагрузить</button>
            <button class="btn destructive" @click="sendCommand('poweroff')">Выключить</button>
          </div>
        </section>

        <section class="action-cluster">
          <div class="cluster-label">Удаленный доступ</div>
          <div class="cluster-hint">Быстрый запуск через все доступные для этой ОС протоколы.</div>
          <div class="actions">
            <button
              v-for="option in availableProtocols"
              :key="option.value"
              type="button"
              :class="option.value === selectedProtocol ? 'btn' : 'btn secondary'"
              :disabled="remoteSaving || !canOpenRemoteDesktop"
              @click="openRemoteDesktopWithProtocol(option.value)"
            >
              {{ remoteQuickAccessLabel(option.value) }}
            </button>
          </div>
        </section>

        <section class="action-cluster danger-cluster">
          <div class="cluster-label">Опасные действия</div>
          <div class="actions">
            <button class="btn destructive ghost-danger" :disabled="deleteLoading" @click="removePc">
              {{ deleteLoading ? 'Удаление...' : 'Удалить ПК' }}
            </button>
          </div>
        </section>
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
        <div class="overline">Агент для ПК</div>
        <h2>Версия агента</h2>
      </div>
      <span class="chip" :class="clientVersionChipClass">{{ clientVersionChipLabel }}</span>
    </div>
    <div class="info-list client-info">
      <div><span class="label">Текущая версия</span><span>{{ currentClientVersion }}</span></div>
      <div><span class="label">Последняя версия</span><span>{{ latestClientVersion }}</span></div>
      <div><span class="label">Статус</span><span>{{ clientUpdateSummary }}</span></div>
    </div>
    <div class="actions">
      <button class="btn secondary" :disabled="clientUpdateLoading" @click="loadClientUpdateStatus">
        Обновить статус
      </button>
      <button
        class="btn"
        :disabled="clientUpdateLoading || !clientUpdateStatus?.updateAvailable"
        @click="updateClient"
      >
        {{ clientUpdateLoading ? 'Запускаю обновление...' : 'Запустить обновление' }}
      </button>
    </div>
    <p v-if="clientUpdateMessage" class="client-update-message">{{ clientUpdateMessage }}</p>
  </div>

  <div class="card">
    <div class="card-head remote-head">
      <div>
        <div class="overline">Удаленный доступ</div>
        <h2>{{ remoteProtocolLabel }} через браузер</h2>
        <p class="remote-copy">
          Доступ открывается через Guacamole. Можно использовать VNC, RDP или SSH в зависимости от
          выбранного профиля.
        </p>
      </div>
      <span class="chip">{{ remoteProtocolLabel }}</span>
    </div>

    <form class="remote-grid" @submit.prevent="saveRemoteSettings">
      <label class="toggle-card full-span">
        <input v-model="remoteForm.enabled" type="checkbox" />
        <span>
          <strong>Включить удаленный доступ</strong>
          <small>Профиль подключения будет доступен из веб-интерфейса.</small>
        </span>
      </label>

      <div class="field">
        <label>Host</label>
        <input v-model.trim="remoteForm.host" :placeholder="pc?.ip || 'IP ПК'" />
      </div>

      <div class="field">
        <label>Port</label>
        <input v-model.number="remoteForm.port" type="number" min="1" max="65535" />
      </div>

      <div class="field">
        <label>Protocol</label>
        <select v-model="remoteForm.protocol">
          <option v-for="option in availableProtocols" :key="option.value" :value="option.value">
            {{ option.label }}
          </option>
        </select>
      </div>

      <div class="field">
        <label>Учетные данные</label>
        <select v-model="remoteForm.credentialId" :disabled="remoteCredentialsLoading">
          <option :value="null">Ввести вручную</option>
          <option
            v-for="credential in provisioningCredentials"
            :key="credential.id"
            :value="credential.id"
          >
            {{ credential.name }}{{ credential.username ? ` (${credential.username})` : '' }}
          </option>
        </select>
        <small class="field-hint">
          Можно использовать сохраненные учетные данные из раздела автоматического развертывания.
        </small>
      </div>

      <div v-if="requiresUsername" class="field">
        <label>Username</label>
        <input
          v-if="!usesCredential"
          v-model.trim="remoteForm.username"
          :placeholder="isRdp ? 'Например: Administrator' : 'Например: root'"
        />
        <input
          v-else
          :value="selectedCredentialUsername || 'Логин берется из выбранных учетных данных'"
          disabled
        />
        <small v-if="usesCredential" class="field-hint">
          Логин подставится из учетных данных
          <strong>{{ selectedCredentialName || 'без названия' }}</strong>.
        </small>
      </div>

      <div v-if="isRdp" class="field">
        <label>Domain (optional)</label>
        <input v-model.trim="remoteForm.domain" placeholder="WORKGROUP" />
      </div>

      <div class="field">
        <label>{{ isVnc ? 'Password' : 'Password / SSH password' }}</label>
        <input
          v-if="!usesCredential"
          v-model="remoteForm.password"
          type="password"
          autocomplete="new-password"
          :placeholder="visibleHasSavedPassword ? 'Оставьте пустым, чтобы не менять' : 'Введите пароль'"
        />
        <input
          v-else
          type="password"
          autocomplete="off"
          disabled
          :placeholder="selectedCredentialName ? `Используется пароль из «${selectedCredentialName}»` : 'Пароль берется из учетных данных'"
        />
        <small v-if="visibleHasSavedPassword" class="field-hint">
          {{ usesCredential
            ? 'Пароль хранится в выбранных учетных данных и не показывается повторно.'
            : 'Сохраненный пароль не показывается повторно. Пустое поле не удаляет его и не заменяет.' }}
        </small>
        <small v-else-if="usesCredential" class="field-hint">
          Для этого протокола будет использован пароль из выбранных учетных данных.
          <span v-if="isVnc">Логин VNC при подключении не используется.</span>
        </small>
      </div>

      <label v-if="isVnc" class="toggle-card">
        <input v-model="remoteForm.readOnly" type="checkbox" />
        <span>
          <strong>Read only</strong>
          <small>Запретить ввод сессии VNC из браузера.</small>
        </span>
      </label>

      <label v-if="visibleHasSavedPassword && !usesCredential" class="toggle-card">
        <input v-model="remoteForm.clearPassword" type="checkbox" />
        <span>
          <strong>Сбросить сохраненный пароль</strong>
          <small>Если включено и новое значение пустое, пароль будет удален.</small>
        </span>
      </label>

      <div class="remote-meta full-span">
        <span>Хост подключения: <strong>{{ visibleRemoteHost }}</strong></span>
        <span>Учетные данные: <strong>{{ selectedCredentialName || 'ручной ввод' }}</strong></span>
        <span>Пароль: <strong>{{ visibleHasSavedPassword ? 'сохранен' : 'не задан' }}</strong></span>
      </div>

      <p v-if="supportsAutoRemoteSetup" class="remote-helper full-span">
        {{ autoSetupHint }}
      </p>

      <div class="actions full-span">
        <button class="btn" type="submit" :disabled="remoteSaving">
          {{ remoteSaving ? 'Сохраняю...' : 'Сохранить настройки' }}
        </button>
        <button
          v-if="supportsAutoRemoteSetup"
          class="btn secondary"
          type="button"
          :disabled="remoteSaving || remoteSetupLoading"
          @click="autoConfigureRemoteAccess"
        >
          {{ remoteSetupLoading ? 'Настраиваю...' : autoSetupLabel }}
        </button>
        <button class="btn secondary" type="button" :disabled="remoteSaving || !canOpenRemoteDesktop" @click="openRemoteDesktop">
          {{ openRemoteDesktopLabel }}
        </button>
      </div>
    </form>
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
    <div v-if="showPrograms" class="table-wrap">
      <table class="table">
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
  </div>

  <p v-if="error" class="error">{{ error }}</p>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import StatusPill from '@/components/StatusPill.vue';
import {
  autoConfigureRemoteDesktop,
  autoConfigureWakeOnLan as autoConfigureWakeOnLanRequest,
  deletePc,
  fetchGroups,
  fetchClientUpdateStatus,
  fetchPc,
  fetchPrograms,
  fetchRemoteDesktopAutoSetupJob,
  fetchRemoteDesktopSettings,
  fetchWakeOnLanAutoSetupJob,
  triggerClientUpdate,
  updatePcMetadata,
  updateRemoteDesktopSettings,
  wakePc
} from '@/api/pcs';
import { fetchProvisioningCredentials } from '@/api/provisioning';
import { runCommand, runCustomCommand } from '@/api/commands';

const route = useRoute();
const router = useRouter();

const pc = ref(null);
const groups = ref([]);
const provisioningCredentials = ref([]);
const programs = ref([]);
const programsLoaded = ref(false);
const programsLoading = ref(false);
const showPrograms = ref(false);
const customCommand = ref('');
const commandResult = ref('');
const error = ref('');
const deleteLoading = ref(false);
const groupsLoading = ref(false);
const remoteCredentialsLoading = ref(false);
const metadataSaving = ref(false);
const metadataEditing = ref(false);
const remoteSettings = ref(null);
const remoteSaving = ref(false);
const remoteSetupLoading = ref(false);
const wolSetupLoading = ref(false);
const clientUpdateStatus = ref(null);
const clientUpdateLoading = ref(false);
const clientUpdateMessage = ref('');

const remoteForm = reactive({
  enabled: false,
  protocol: 'VNC',
  host: '',
  port: 5900,
  credentialId: null,
  username: '',
  domain: '',
  password: '',
  readOnly: false,
  clearPassword: false
});

const metadataForm = reactive({
  name: '',
  groupName: ''
});

const pcId = () => Number(route.params.id);
const defaultSelectedRemoteProtocol = () => {
  const os = (pc.value?.os || '').toLowerCase();
  return os.includes('windows') ? 'RDP' : 'VNC';
};
const defaultRemotePort = (protocol) => {
  if (protocol === 'RDP') return 3389;
  if (protocol === 'SSH') return 22;
  return 5900;
};
const remoteProfileKey = (protocol) => String(protocol || '').toLowerCase();
const resolveRemoteProfile = (settings, protocol) => {
  if (!settings || !protocol) {
    return null;
  }
  const nestedProfile = settings[remoteProfileKey(protocol)];
  if (nestedProfile) {
    return nestedProfile;
  }
  if (settings.protocol === protocol) {
    return {
      enabled: settings.enabled,
      host: settings.host,
      resolvedHost: settings.resolvedHost,
      port: settings.port,
      username: settings.username,
      domain: settings.domain,
      readOnly: settings.readOnly,
      hasPassword: settings.hasPassword
    };
  }
  return null;
};
const buildRemoteDraftValues = (protocol, settings = remoteSettings.value) => {
  const profile = resolveRemoteProfile(settings, protocol);
  return {
    enabled: Boolean(profile?.enabled),
    protocol,
    host: profile?.host || pc.value?.ip || '',
    port: Number(profile?.port) || defaultRemotePort(protocol),
    credentialId: profile?.credentialId ?? null,
    username: profile?.username || '',
    domain: profile?.domain || '',
    password: '',
    readOnly: Boolean(profile?.readOnly),
    clearPassword: false,
    hasSavedPassword: Boolean(profile?.hasPassword)
  };
};
const remoteProtocolDrafts = reactive({
  VNC: createRemoteDraft('VNC'),
  RDP: createRemoteDraft('RDP'),
  SSH: createRemoteDraft('SSH')
});
let syncingRemoteProtocol = false;
const sleep = (ms) => new Promise((resolve) => window.setTimeout(resolve, ms));

function createRemoteDraft(protocol) {
  return buildRemoteDraftValues(protocol);
}

const selectedProtocol = computed(
  () => remoteForm.protocol || remoteSettings.value?.protocol || defaultSelectedRemoteProtocol()
);
const remoteProtocolLabel = computed(() => {
  if (selectedProtocol.value === 'RDP') return 'RDP';
  if (selectedProtocol.value === 'SSH') return 'SSH';
  return 'VNC';
});
const canOpenRemoteDesktop = computed(() =>
  Boolean(remoteSettings.value?.enabled || remoteForm.enabled)
);
const currentClientVersion = computed(
  () => clientUpdateStatus.value?.currentVersion || pc.value?.clientVersion || 'неизвестно'
);
const latestClientVersion = computed(
  () => clientUpdateStatus.value?.latestVersion || 'не удалось определить'
);
const clientVersionChipLabel = computed(() => {
  if (!clientUpdateStatus.value) return 'Не проверено';
  return clientUpdateStatus.value.updateAvailable ? 'Доступно обновление' : 'Актуально';
});
const clientVersionChipClass = computed(() => {
  if (!clientUpdateStatus.value) return 'neutral';
  return clientUpdateStatus.value.updateAvailable ? 'warning' : 'success';
});
const clientUpdateSummary = computed(() => {
  if (!clientUpdateStatus.value) {
    return 'Статус не загружен';
  }
  return clientUpdateStatus.value.updateAvailable
    ? 'Требуется обновление'
    : 'Агент для ПК уже актуален';
});
const currentGroupName = computed(() => resolvePcGroupName(pc.value));
const openRemoteDesktopLabel = computed(() =>
  remoteFormDirty.value ? `Сохранить и открыть ${remoteProtocolLabel.value}` : `Открыть ${remoteProtocolLabel.value}`
);

const isRdp = computed(() => selectedProtocol.value === 'RDP');
const isVnc = computed(() => selectedProtocol.value === 'VNC');
const isSsh = computed(() => selectedProtocol.value === 'SSH');
const autoSetupProtocol = computed(() => {
  const os = (pc.value?.os || '').toLowerCase();
  return os.includes('windows') ? 'RDP' : 'VNC';
});
const supportsAutoWakeSetup = computed(() => {
  const os = (pc.value?.os || '').toLowerCase();
  return os.includes('windows') || os.includes('debian') || os.includes('arch') || os.includes('calculate');
});
const wolTargetLabel = computed(() => `${pc.value?.broadcastIp || '255.255.255.255'}:${pc.value?.wolPort || 9}`);
const supportsAutoRemoteSetup = computed(() => {
  const os = (pc.value?.os || '').toLowerCase();
  return os.includes('windows') || os.includes('debian') || os.includes('arch') || os.includes('calculate');
});
const autoSetupLabel = computed(() =>
  autoSetupProtocol.value === 'RDP' ? 'Автонастроить RDP' : 'Автонастроить VNC (X11)'
);
const autoSetupHint = computed(() =>
  autoSetupProtocol.value === 'RDP'
    ? 'Включит RDP и правила firewall на Windows, затем сохранит хост и данные доступа из текущей формы со стандартным портом 3389.'
    : 'Установит и настроит x11vnc для X11, затем сохранит хост и параметры доступа из текущей формы со стандартным портом 5900.'
);
const requiresUsername = computed(() => isRdp.value || isSsh.value);
const availableProtocols = computed(() => {
  const os = (pc.value?.os || '').toLowerCase();
  if (os.includes('windows')) {
    return [
      { value: 'RDP', label: 'RDP' },
      { value: 'SSH', label: 'SSH' }
    ];
  }
  return [
    { value: 'VNC', label: 'VNC' },
    { value: 'SSH', label: 'SSH' }
  ];
});

const protocolLabelFor = (protocol) => {
  if (protocol === 'RDP') return 'RDP';
  if (protocol === 'SSH') return 'SSH';
  return 'VNC';
};

const remoteQuickAccessLabel = (protocol) => {
  const action = remoteFormDirty.value || selectedProtocol.value !== protocol
    ? 'Сохранить и открыть'
    : 'Открыть';
  return `${action} ${protocolLabelFor(protocol)}`;
};

const normalizeValue = (value) => {
  if (value === null || value === undefined) {
    return null;
  }
  const normalized = String(value).trim();
  return normalized ? normalized : null;
};

const currentRemoteDraft = computed(() => remoteProtocolDrafts[selectedProtocol.value] || null);
const currentRemoteProfile = computed(
  () => resolveRemoteProfile(remoteSettings.value, selectedProtocol.value)
);
const savedRemoteProfile = computed(
  () => buildRemoteDraftValues(selectedProtocol.value, remoteSettings.value)
);
const visibleHasSavedPassword = computed(() => Boolean(currentRemoteDraft.value?.hasSavedPassword));
const usesCredential = computed(() => currentRemoteDraft.value?.credentialId != null);
const currentRemoteCredential = computed(() => {
  const credentialId = currentRemoteDraft.value?.credentialId;
  if (credentialId == null) {
    return null;
  }
  return provisioningCredentials.value.find((credential) => credential.id === credentialId) || null;
});
const selectedCredentialName = computed(
  () => currentRemoteCredential.value?.name || currentRemoteProfile.value?.credentialName || ''
);
const selectedCredentialUsername = computed(
  () => currentRemoteCredential.value?.username || currentRemoteProfile.value?.username || ''
);
const visibleRemoteHost = computed(() => normalizeValue(remoteForm.host) || pc.value?.ip || '-');

const remoteFormDirty = computed(() => {
  const settings = remoteSettings.value;
  if (!settings) {
    return false;
  }

  const currentProtocol = selectedProtocol.value;
  const currentPort = Number(remoteForm.port);
  const savedProfile = savedRemoteProfile.value;

  return (
    Boolean(remoteForm.enabled) !== Boolean(savedProfile.enabled)
    || currentProtocol !== (settings.protocol || defaultSelectedRemoteProtocol())
    || normalizeValue(remoteForm.host) !== normalizeValue(savedProfile.host)
    || currentPort !== Number(savedProfile.port)
    || normalizeValue(requiresUsername.value && !usesCredential.value ? remoteForm.username : null)
      !== normalizeValue(savedProfile.credentialId != null ? null : savedProfile.username)
    || normalizeValue(isRdp.value ? remoteForm.domain : null)
      !== normalizeValue(savedProfile.domain)
    || (remoteForm.credentialId ?? null) !== (savedProfile.credentialId ?? null)
    || (isVnc.value ? Boolean(remoteForm.readOnly) : false) !== Boolean(savedProfile.readOnly)
    || (!usesCredential.value && Boolean(remoteForm.password))
    || (!usesCredential.value && Boolean(remoteForm.clearPassword))
  );
});

const metadataDirty = computed(() => {
  const currentName = (pc.value?.name || '').trim();
  const nextName = (metadataForm.name || '').trim();
  const currentGroupName = normalizeGroupName(resolvePcGroupName(pc.value));
  const nextGroupName = normalizeGroupName(metadataForm.groupName);

  return currentName !== nextName || currentGroupName !== nextGroupName;
});

const resolvePcGroupName = (pcData) => pcData?.pcGroup?.name || pcData?.pcGroupName || '';
const resolvePcGroupId = (pcData) => pcData?.pcGroup?.id ?? pcData?.pcGroupId ?? null;
const normalizeGroupName = (value) => normalizeValue(value)?.toLowerCase() ?? null;

const findGroupByName = (groupName) => {
  const normalized = normalizeGroupName(groupName);
  if (!normalized) {
    return null;
  }
  return groups.value.find((group) => normalizeGroupName(group.name) === normalized) || null;
};

const writeRemoteDraft = (protocol, values) => {
  const draft = remoteProtocolDrafts[protocol];
  if (!draft) {
    return;
  }
  draft.enabled = Boolean(values.enabled);
  draft.protocol = protocol;
  draft.host = values.host || '';
  draft.port = Number(values.port) || defaultRemotePort(protocol);
  draft.credentialId = values.credentialId ?? null;
  draft.username = values.username || '';
  draft.domain = values.domain || '';
  draft.password = values.password || '';
  draft.readOnly = Boolean(values.readOnly);
  draft.clearPassword = Boolean(values.clearPassword);
  draft.hasSavedPassword = Boolean(values.hasSavedPassword);
};

const switchRemoteProtocol = (protocol, previousProtocol = remoteForm.protocol) => {
  if (!protocol || protocol === previousProtocol) {
    return;
  }

  if (previousProtocol && remoteProtocolDrafts[previousProtocol]) {
    captureCurrentProtocolDraft(previousProtocol);
  }

  if (!remoteProtocolDrafts[protocol]) {
    writeRemoteDraft(protocol, createRemoteDraft(protocol));
  }

  applyProtocolDraft(protocol);
};

const captureCurrentProtocolDraft = (protocol) => {
  if (!protocol || !remoteProtocolDrafts[protocol]) {
    return;
  }
  writeRemoteDraft(protocol, {
    enabled: remoteForm.enabled,
    host: remoteForm.host,
    port: remoteForm.port,
    username: protocol === 'RDP' || protocol === 'SSH' ? remoteForm.username : '',
    domain: protocol === 'RDP' ? remoteForm.domain : '',
    password: remoteForm.password,
    readOnly: protocol === 'VNC' ? remoteForm.readOnly : false,
    clearPassword: remoteForm.clearPassword,
    hasSavedPassword: remoteProtocolDrafts[protocol].hasSavedPassword
  });
};

const applyProtocolDraft = (protocol) => {
  const draft = remoteProtocolDrafts[protocol] || createRemoteDraft(protocol);
  syncingRemoteProtocol = true;
  remoteForm.enabled = Boolean(draft.enabled);
  remoteForm.protocol = protocol;
  remoteForm.host = draft.host || '';
  remoteForm.port = Number(draft.port) || defaultRemotePort(protocol);
  remoteForm.credentialId = draft.credentialId ?? null;
  remoteForm.username = draft.username || '';
  remoteForm.domain = draft.domain || '';
  remoteForm.password = draft.password || '';
  remoteForm.readOnly = Boolean(draft.readOnly);
  remoteForm.clearPassword = Boolean(draft.clearPassword);
  syncingRemoteProtocol = false;
};

const resetRemoteDrafts = (settings) => {
  ['VNC', 'RDP', 'SSH'].forEach((protocol) => {
    writeRemoteDraft(protocol, buildRemoteDraftValues(protocol, settings));
  });

  const savedProtocol = settings?.protocol || defaultSelectedRemoteProtocol();
  applyProtocolDraft(savedProtocol);
};

const applyRemoteSettings = (settings) => {
  remoteSettings.value = settings;
  resetRemoteDrafts(settings);
};

const applyMetadataForm = (pcData) => {
  metadataForm.name = pcData?.name || '';
  metadataForm.groupName = resolvePcGroupName(pcData);
};

const loadPc = async () => {
  error.value = '';
  try {
    pc.value = await fetchPc(pcId());
    applyMetadataForm(pc.value);
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить ПК';
  }
};

const loadGroups = async () => {
  groupsLoading.value = true;
  try {
    groups.value = await fetchGroups();
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить группы ПК';
  } finally {
    groupsLoading.value = false;
  }
};

const loadProvisioningCredentials = async () => {
  remoteCredentialsLoading.value = true;
  try {
    provisioningCredentials.value = await fetchProvisioningCredentials();
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить список учетных данных';
  } finally {
    remoteCredentialsLoading.value = false;
  }
};

const loadRemoteSettings = async () => {
  error.value = '';
  try {
    const settings = await fetchRemoteDesktopSettings(pcId());
    applyRemoteSettings(settings);
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить настройки удаленного доступа';
  }
};

const loadPrograms = async () => {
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

const requestPrograms = async () => {
  programsLoading.value = true;
  error.value = '';
  try {
    const raw = await runCommand('getApplications', pcId());
    await loadPrograms();
    showPrograms.value = true;
    if (programs.value.length) {
      commandResult.value = `Список ПО обновлен. Найдено программ: ${programs.value.length}`;
    } else {
      commandResult.value = formatResult(raw);
    }
  } catch (e) {
    error.value = e.message || 'Не удалось запросить ПО';
    programsLoaded.value = true;
  } finally {
    programsLoading.value = false;
  }
};

const loadClientUpdateStatus = async () => {
  clientUpdateLoading.value = true;
  clientUpdateMessage.value = '';
  try {
    clientUpdateStatus.value = await fetchClientUpdateStatus(pcId());
  } catch (e) {
    error.value = e.message || 'Не удалось загрузить статус обновления агента для ПК';
  } finally {
    clientUpdateLoading.value = false;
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

const savePcMetadata = async () => {
  if (!pc.value) return;
  const nextGroupName = (metadataForm.groupName || '').trim();
  if (!nextGroupName) {
    error.value = 'Укажите группу ПК.';
    return;
  }
  error.value = '';
  metadataSaving.value = true;
  try {
    const matchedGroup = findGroupByName(nextGroupName);
    const updated = await updatePcMetadata(pcId(), {
      name: metadataForm.name.trim(),
      pcGroupId: matchedGroup?.id ?? null,
      pcGroupName: nextGroupName
    });
    pc.value = updated;
    applyMetadataForm(updated);
    metadataEditing.value = false;
    commandResult.value = 'Имя ПК и группа обновлены.';
  } catch (e) {
    error.value = e.message || 'Не удалось обновить имя или группу ПК';
  } finally {
    metadataSaving.value = false;
  }
};

const toggleMetadataEdit = () => {
  if (metadataEditing.value) {
    cancelMetadataEdit();
    return;
  }
  applyMetadataForm(pc.value);
  metadataEditing.value = true;
};

const cancelMetadataEdit = () => {
  applyMetadataForm(pc.value);
  metadataEditing.value = false;
};

const sendCustom = async () => {
  if (!customCommand.value) return;
  error.value = '';
  try {
    const raw = await runCustomCommand(customCommand.value, pcId());
    commandResult.value = formatResult(raw);
    customCommand.value = '';
  } catch (e) {
    error.value = e.message || 'Не удалось отправить команду';
  }
};

const saveRemoteSettings = async () => {
  error.value = '';
  remoteSaving.value = true;
  try {
    const settings = await updateRemoteDesktopSettings(pcId(), {
      enabled: Boolean(remoteForm.enabled),
      protocol: remoteForm.protocol,
      host: remoteForm.host || null,
      port: Number(remoteForm.port),
      credentialId: remoteForm.credentialId ?? null,
      username: requiresUsername.value && !usesCredential.value ? remoteForm.username || null : null,
      domain: isRdp.value ? remoteForm.domain || null : null,
      password: usesCredential.value ? null : remoteForm.password || null,
      readOnly: isVnc.value ? Boolean(remoteForm.readOnly) : false,
      clearPassword: Boolean(remoteForm.clearPassword)
    });
    applyRemoteSettings(settings);
    return settings;
  } catch (e) {
    error.value = e.message || 'Не удалось сохранить настройки удаленного доступа';
    return null;
  } finally {
    remoteSaving.value = false;
  }
};

const autoConfigureRemoteAccess = async () => {
  if (!supportsAutoRemoteSetup.value || remoteSaving.value || remoteSetupLoading.value) return;
  error.value = '';
  remoteSetupLoading.value = true;
  try {
    const job = await autoConfigureRemoteDesktop(pcId(), {
      host: remoteForm.host || null,
      port: Number(remoteForm.port) || null,
      credentialId: remoteForm.credentialId ?? null,
      username: autoSetupProtocol.value === 'RDP' && !usesCredential.value
        ? (remoteForm.username || null)
        : null,
      domain: autoSetupProtocol.value === 'RDP' ? (remoteForm.domain || null) : null,
      password: usesCredential.value ? null : remoteForm.password || null,
      readOnly: autoSetupProtocol.value === 'VNC' ? Boolean(remoteForm.readOnly) : false,
      clearPassword: Boolean(remoteForm.clearPassword)
    });
    commandResult.value = 'Автонастройка удаленного доступа запущена. Ожидаю завершения...';
    const result = await waitForRemoteDesktopAutoSetup(job.jobId);
    applyRemoteSettings(result.settings);
    commandResult.value = result.commandResult
      ? `${result.message}\n\n${result.commandResult}`
      : result.message;
  } catch (e) {
    error.value = e.message || 'Не удалось выполнить автоматическую настройку удаленного доступа';
  } finally {
    remoteSetupLoading.value = false;
  }
};

const waitForRemoteDesktopAutoSetup = async (jobId) => {
  if (!jobId) {
    throw new Error('Сервер не вернул идентификатор задачи автонастройки');
  }

  let lastJob = null;
  for (let attempt = 0; attempt < 150; attempt += 1) {
    const job = await fetchRemoteDesktopAutoSetupJob(pcId(), jobId);
    lastJob = job;

    if (job.status === 'SUCCEEDED') {
      return job;
    }

    if (job.status === 'FAILED') {
      throw new Error(job.message || 'Автонастройка удаленного доступа завершилась с ошибкой');
    }

    await sleep(2000);
  }

  throw new Error(
    lastJob?.message
      || 'Автонастройка удаленного доступа все еще выполняется. Проверьте результат чуть позже.'
  );
};

const openRemoteDesktop = async () => {
  if (remoteSaving.value) return;
  if (remoteFormDirty.value) {
    const savedSettings = await saveRemoteSettings();
    if (!savedSettings) {
      return;
    }
  }
  if (!remoteSettings.value?.enabled) return;
  router.push({ name: 'computer-remote-desktop', params: { id: pcId() } });
};

const openRemoteDesktopWithProtocol = async (protocol) => {
  if (remoteSaving.value) return;
  if (remoteForm.protocol !== protocol) {
    switchRemoteProtocol(protocol, remoteForm.protocol);
  }
  await openRemoteDesktop();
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

const togglePrograms = async () => {
  if (showPrograms.value) {
    showPrograms.value = false;
    return;
  }
  await requestPrograms();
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

const autoConfigureWakeOnLan = async () => {
  if (!supportsAutoWakeSetup.value || wolSetupLoading.value) return;
  error.value = '';
  wolSetupLoading.value = true;
  try {
    const job = await autoConfigureWakeOnLanRequest(pcId(), {
      broadcastIp: pc.value?.broadcastIp || null,
      wolPort: pc.value?.wolPort || null
    });
    commandResult.value = 'Автонастройка Wake-on-LAN запущена. Ожидаю завершения...';
    const result = await waitForWakeOnLanAutoSetup(job.jobId);
    await loadPc();
    commandResult.value = result.commandResult
      ? `${result.message}\n\n${result.commandResult}`
      : result.message;
  } catch (e) {
    error.value = e.message || 'Не удалось выполнить автоматическую настройку Wake-on-LAN';
  } finally {
    wolSetupLoading.value = false;
  }
};

const waitForWakeOnLanAutoSetup = async (jobId) => {
  if (!jobId) {
    throw new Error('Сервер не вернул идентификатор задачи автонастройки Wake-on-LAN');
  }

  let lastJob = null;
  for (let attempt = 0; attempt < 150; attempt += 1) {
    const job = await fetchWakeOnLanAutoSetupJob(pcId(), jobId);
    lastJob = job;

    if (job.status === 'SUCCEEDED') {
      return job;
    }

    if (job.status === 'FAILED') {
      throw new Error(job.message || 'Автонастройка Wake-on-LAN завершилась с ошибкой');
    }

    await sleep(2000);
  }

  throw new Error(
    lastJob?.message
      || 'Автонастройка Wake-on-LAN все еще выполняется. Проверьте результат чуть позже.'
  );
};

const updateClient = async () => {
  if (clientUpdateLoading.value) return;
  error.value = '';
  clientUpdateLoading.value = true;
  clientUpdateMessage.value = '';
  try {
    const status = await triggerClientUpdate(pcId());
    clientUpdateStatus.value = status;
    clientUpdateMessage.value = status?.message || 'Обновление агента для ПК запущено.';
    commandResult.value = status?.message || 'Обновление агента для ПК запущено.';
  } catch (e) {
    error.value = e.message || 'Не удалось запустить обновление агента для ПК';
  } finally {
    clientUpdateLoading.value = false;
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

onMounted(async () => {
  await Promise.all([
    loadPc(),
    loadGroups(),
    loadProvisioningCredentials(),
    loadRemoteSettings(),
    loadClientUpdateStatus()
  ]);
});

watch(
  () => remoteForm.protocol,
  (protocol, previousProtocol) => {
    if (syncingRemoteProtocol || !protocol || protocol === previousProtocol) {
      return;
    }

    switchRemoteProtocol(protocol, previousProtocol);
  }
);

watch(() => route.params.id, async () => {
  programs.value = [];
  programsLoaded.value = false;
  showPrograms.value = false;
  metadataEditing.value = false;
  clientUpdateStatus.value = null;
  clientUpdateMessage.value = '';
  await Promise.all([
    loadPc(),
    loadGroups(),
    loadProvisioningCredentials(),
    loadRemoteSettings(),
    loadClientUpdateStatus()
  ]);
});
</script>

<style scoped>
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.overline { color: var(--muted); text-transform: uppercase; font-size: 11px; letter-spacing: 0.08em; }
.info-list { display: grid; gap: 10px; margin: 14px 0; }
.info-list div { display: flex; justify-content: space-between; gap: 12px; }
.table-wrap {
  width: 100%;
  overflow-x: auto;
}
.label { color: var(--muted); }
.actions { display: flex; gap: 10px; flex-wrap: wrap; }
.metadata-actions {
  margin-bottom: 14px;
}
.edit-grid {
  display: grid;
  gap: 12px;
  margin-bottom: 16px;
}
.field-hint {
  display: block;
  margin-top: 6px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.45;
}
.action-clusters {
  display: grid;
  gap: 12px;
}
.action-cluster {
  display: grid;
  gap: 10px;
  padding: 14px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.06);
}
.danger-cluster {
  border-color: rgba(255, 107, 107, 0.2);
  background: rgba(255, 107, 107, 0.05);
}
.cluster-label {
  color: var(--muted);
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.08em;
}
.cluster-hint {
  color: var(--muted);
  font-size: 13px;
  line-height: 1.45;
}
.action-cluster .actions {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(180px, 100%), 1fr));
  align-items: stretch;
}
.action-cluster .actions .btn {
  width: 100%;
  min-width: 0;
}
.result-label { margin-top: 12px; color: var(--muted); }
.error { color: var(--danger); white-space: pre-wrap; }
.send-btn { margin-top: 10px; }
.client-info {
  margin-bottom: 14px;
}
.chip.success {
  border-color: rgba(92, 240, 199, 0.4);
  color: var(--accent);
}
.chip.warning {
  border-color: rgba(255, 209, 102, 0.4);
  color: #ffd166;
}
.chip.neutral {
  border-color: rgba(255, 255, 255, 0.1);
  color: var(--muted);
}
.client-update-message {
  margin: 12px 0 0;
  color: var(--muted);
  white-space: pre-wrap;
  font-family: ui-monospace, SFMono-Regular, SFMono-Regular, Menlo, monospace;
  font-size: 13px;
}
.ghost-danger {
  background: rgba(255, 107, 107, 0.1);
  color: var(--danger);
  border: 1px solid rgba(255, 107, 107, 0.4);
}
.remote-head {
  align-items: flex-start;
}
.remote-copy {
  margin: 8px 0 0;
  color: var(--muted);
  font-size: 13px;
}
.remote-helper {
  margin: 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.5;
}
.remote-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
  margin-top: 16px;
}
.full-span {
  grid-column: 1 / -1;
}
.toggle-card {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 14px;
  padding: 12px 14px;
  background: rgba(255, 255, 255, 0.03);
}
.toggle-card input {
  width: auto;
  margin-top: 2px;
}
.toggle-card strong {
  display: block;
  font-size: 14px;
}
.toggle-card small {
  display: block;
  color: var(--muted);
  margin-top: 3px;
}
.remote-meta {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  color: var(--muted);
  font-size: 13px;
}

@media (max-width: 900px) {
  .grid-2 {
    grid-template-columns: 1fr;
  }
  .info-list div,
  .card-head,
  .remote-head,
  .remote-meta {
    flex-direction: column;
    align-items: flex-start;
  }
  .action-cluster .actions .btn,
  .actions.metadata-actions .btn,
  .remote-grid .actions .btn {
    width: 100%;
  }
  .remote-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .action-cluster .actions {
    grid-template-columns: 1fr;
  }
  .action-cluster .actions .btn {
    width: 100%;
  }
}
</style>
