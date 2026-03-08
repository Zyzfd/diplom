<template>
  <div class="card remote-shell">
    <header class="remote-head">
      <div>
        <div class="overline">Удаленный доступ</div>
        <h2>{{ pc?.name || `ПК #${pcId}` }}</h2>
        <p class="tagline">
          {{ protocolLabel }} сессия открывается через Guacamole.
          <span v-if="protocol === 'SSH'">Внутри откроется браузерный терминал.</span>
          <span v-else>Если внутри появится одна карточка подключения, просто откройте ее.</span>
        </p>
      </div>
      <div class="actions">
        <button class="btn secondary" @click="goBack">Назад к ПК</button>
        <button class="btn secondary" :disabled="loading" @click="startSession">Обновить сессию</button>
        <button class="btn" :disabled="!launchUrl" @click="openInNewTab">В новой вкладке</button>
      </div>
    </header>

    <div v-if="loading" class="placeholder">Подготавливаю подключение...</div>
    <div v-else-if="error" class="error-box">
      <strong>Подключение не запущено.</strong>
      <span>{{ error }}</span>
    </div>
    <iframe
      v-else
      ref="remoteFrame"
      :src="launchUrl"
      class="remote-frame"
      title="Remote desktop"
      loading="eager"
      tabindex="0"
      @load="focusRemoteFrame"
    />
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  createGuacamoleLaunchUrl,
  createRemoteDesktopSession,
  fetchPc
} from '@/api/pcs';

const route = useRoute();
const router = useRouter();

const pc = ref(null);
const launchUrl = ref('');
const protocol = ref('VNC');
const error = ref('');
const loading = ref(false);
const remoteFrame = ref(null);

const pcId = computed(() => Number(route.params.id));
const protocolLabel = computed(() => {
  if (protocol.value === 'RDP') return 'RDP';
  if (protocol.value === 'SSH') return 'SSH';
  return 'VNC';
});

const goBack = () => {
  router.push({ name: 'computer', params: { id: pcId.value } });
};

const startSession = async () => {
  loading.value = true;
  error.value = '';
  try {
    const [pcData, launch] = await Promise.all([
      fetchPc(pcId.value),
      createRemoteDesktopSession(pcId.value)
    ]);
    pc.value = pcData;
    launchUrl.value = launch.authData
      ? await createGuacamoleLaunchUrl(launch.authData)
      : launch.launchUrl;
    protocol.value = launch.protocol || 'VNC';
    await nextTick();
    focusRemoteFrame();
  } catch (e) {
    error.value = e.message || 'Не удалось открыть удаленный доступ';
    launchUrl.value = '';
  } finally {
    loading.value = false;
  }
};

const focusRemoteFrame = () => {
  const frame = remoteFrame.value;
  if (!frame) return;

  frame.focus();

  try {
    frame.contentWindow?.focus();
    frame.contentWindow?.document?.body?.focus?.();
  } catch (_e) {
    // Guacamole may still be on a cross-document transition while loading.
  }
};

const openInNewTab = () => {
  if (!launchUrl.value) return;
  window.open(launchUrl.value, '_blank', 'noopener');
};

onMounted(startSession);
</script>

<style scoped>
.remote-shell {
  display: grid;
  gap: 16px;
  min-height: calc(100vh - 170px);
}
.remote-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
  flex-wrap: wrap;
}
.overline {
  color: var(--muted);
  text-transform: uppercase;
  font-size: 11px;
  letter-spacing: 0.08em;
}
.remote-head h2 {
  margin: 4px 0 0;
}
.placeholder,
.error-box {
  min-height: 180px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  border: 1px dashed rgba(255, 255, 255, 0.12);
  background: rgba(255, 255, 255, 0.02);
  color: var(--muted);
  text-align: center;
  padding: 24px;
}
.error-box strong {
  display: block;
  color: var(--danger);
  margin-bottom: 6px;
}
.remote-frame {
  width: 100%;
  min-height: calc(100vh - 290px);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 16px;
  background: #05070a;
}
</style>
