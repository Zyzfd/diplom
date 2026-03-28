<template>
  <div class="app-shell" :style="shellStyle">
    <button
      class="side-backdrop"
      :class="{ visible: mobileMenuOpen }"
      type="button"
      aria-label="Закрыть меню"
      @click="closeMobileMenu"
    ></button>

    <aside class="side" :class="{ collapsed, 'mobile-open': mobileMenuOpen }">
      <div class="brand">
        <div class="dot"></div>
        <div>
          <div class="title">Удаленное администрирование</div>
          <div class="subtitle">панель управления инфраструктурой</div>
        </div>
      </div>
      <nav>
        <RouterLink
          v-for="item in items"
          :key="item.to"
          :to="item.to"
          class="nav-item"
          active-class="active"
          @click="closeMobileMenu"
        >
          <svg class="icon" viewBox="0 0 24 24" aria-hidden="true">
            <path
              v-for="(path, index) in item.icon"
              :key="`${item.to}-${index}`"
              :d="path"
            />
          </svg>
          <span>{{ item.label }}</span>
        </RouterLink>
      </nav>
      <div class="grow"></div>
      <button class="ghost" @click="collapsed = !collapsed">
        {{ collapsed ? '⟩' : '⟨' }}
      </button>
    </aside>

    <main class="content">
      <header class="top">
        <div class="header-main">
          <button
            class="menu-toggle"
            type="button"
            aria-label="Открыть меню"
            @click="toggleMobileMenu"
          >
            <span></span>
            <span></span>
            <span></span>
          </button>
          <div>
            <h1 class="page-title">{{ title }}</h1>
            <p class="tagline">{{ subtitle }}</p>
          </div>
        </div>
        <div class="user" v-if="auth.user">
          <div class="avatar">{{ initials }}</div>
          <div>
            <div class="login">{{ auth.user.login }}</div>
            <RouterLink class="logout" to="/login" @click.prevent="auth.logout()">
              Выйти
            </RouterLink>
          </div>
        </div>
      </header>
      <section class="page">
        <slot />
      </section>
    </main>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const props = defineProps({
  title: { type: String, default: 'Обзор' },
  subtitle: { type: String, default: '' }
});

const items = [
  {
    to: '/computers',
    label: 'Компьютеры',
    icon: [
      'M3.75 5.25A1.5 1.5 0 0 1 5.25 3.75h13.5a1.5 1.5 0 0 1 1.5 1.5v8.25a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5V5.25Z',
      'M9 20.25h6',
      'M12 15.75v4.5'
    ]
  },
  {
    to: '/provisioning',
    label: 'Развертывание',
    icon: [
      'M4.5 7.5 12 3.75 19.5 7.5 12 11.25 4.5 7.5Z',
      'M4.5 12 12 15.75 19.5 12',
      'M4.5 16.5 12 20.25 19.5 16.5'
    ]
  },
  {
    to: '/software-install',
    label: 'Установка ПО',
    icon: [
      'M3.75 7.5 12 3.75 20.25 7.5 12 11.25 3.75 7.5Z',
      'M3.75 7.5v9L12 20.25l8.25-3.75v-9',
      'M12 11.25v9'
    ]
  },
  {
    to: '/reports/software-diff',
    label: 'Отчет по ПО',
    icon: [
      'M7.5 3.75h6l4.5 4.5v11.25a.75.75 0 0 1-.75.75H7.5a.75.75 0 0 1-.75-.75V4.5a.75.75 0 0 1 .75-.75Z',
      'M13.5 3.75V8.25H18',
      'M8.25 12h7.5',
      'M8.25 15h7.5'
    ]
  },
  {
    to: '/reports/uptime',
    label: 'Время работы',
    icon: [
      'M12 6.75v5.25l3.75 2.25',
      'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0Z'
    ]
  },
  {
    to: '/users',
    label: 'Пользователи',
    icon: [
      'M15 19.5v-.75a3 3 0 0 0-3-3H8.25a3 3 0 0 0-3 3v.75',
      'M10.125 12a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z',
      'M18.75 19.5v-.75a3 3 0 0 0-2.25-2.898',
      'M15.375 6.402a3 3 0 0 1 0 5.196'
    ]
  }
];

const collapsed = ref(false);
const mobileMenuOpen = ref(false);
const viewportHeight = ref(
  typeof window !== 'undefined' ? window.innerHeight : 0
);
const viewportTop = ref(0);
const auth = useAuthStore();
const route = useRoute();
const initials = computed(() =>
  auth.user?.login ? auth.user.login.slice(0, 2).toUpperCase() : '??'
);

const title = computed(() => props.title);
const subtitle = computed(() => props.subtitle || 'Управление парком ПК');
const shellStyle = computed(() => ({
  '--sidebar-width': collapsed.value ? '88px' : '280px',
  '--viewport-height': viewportHeight.value ? `${viewportHeight.value}px` : '100vh',
  '--viewport-top': `${viewportTop.value}px`
}));

const MOBILE_BREAKPOINT = 960;

const isMobileViewport = () =>
  typeof window !== 'undefined' && window.innerWidth <= MOBILE_BREAKPOINT;

const closeMobileMenu = () => {
  mobileMenuOpen.value = false;
};

const toggleMobileMenu = () => {
  mobileMenuOpen.value = !mobileMenuOpen.value;
};

const syncViewportState = () => {
  if (!isMobileViewport()) {
    mobileMenuOpen.value = false;
  }
};

const updateViewportMetrics = () => {
  if (typeof window === 'undefined') return;
  const visualViewport = window.visualViewport;
  viewportHeight.value = Math.round(visualViewport?.height || window.innerHeight || 0);
  viewportTop.value = Math.max(0, Math.round(visualViewport?.offsetTop || 0));
};

watch(
  () => route.fullPath,
  () => {
    closeMobileMenu();
  }
);

watch(mobileMenuOpen, (isOpen) => {
  if (typeof document === 'undefined') return;
  document.body.style.overflow = isOpen && isMobileViewport() ? 'hidden' : '';
});

onMounted(() => {
  if (typeof window === 'undefined') return;
  updateViewportMetrics();
  window.addEventListener('resize', syncViewportState);
  window.addEventListener('resize', updateViewportMetrics);
  window.visualViewport?.addEventListener('resize', updateViewportMetrics);
  window.visualViewport?.addEventListener('scroll', updateViewportMetrics);
});

onUnmounted(() => {
  if (typeof window !== 'undefined') {
    window.removeEventListener('resize', syncViewportState);
    window.removeEventListener('resize', updateViewportMetrics);
    window.visualViewport?.removeEventListener('resize', updateViewportMetrics);
    window.visualViewport?.removeEventListener('scroll', updateViewportMetrics);
  }
  if (typeof document !== 'undefined') {
    document.body.style.overflow = '';
  }
});
</script>

<style scoped>
.app-shell {
  position: relative;
  width: 100%;
  margin: 0;
  display: block;
  min-height: 100vh;
  min-height: var(--viewport-height, 100vh);
}
.side-backdrop {
  display: none;
}
.side {
  width: var(--sidebar-width, 280px);
  padding: 20px 18px;
  border-right: 1px solid rgba(255, 255, 255, 0.05);
  background: rgba(6, 8, 12, 0.85);
  backdrop-filter: blur(12px);
  position: fixed;
  left: 0;
  top: var(--viewport-top, 0px);
  bottom: auto;
  height: var(--viewport-height, 100vh);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 14px;
  transition: width 180ms ease, padding 180ms ease, transform 180ms ease;
  min-width: 0;
  z-index: 20;
}
.side.collapsed {
  padding-inline: 14px;
}
.side.collapsed .nav-item span:last-child,
.side.collapsed .brand .title,
.side.collapsed .brand .subtitle {
  display: none;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
}
.brand .dot {
  width: 14px;
  height: 14px;
  border-radius: 4px;
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
  box-shadow: 0 8px 16px rgba(123, 215, 255, 0.35);
}
.brand .title {
  font-weight: 700;
  letter-spacing: 0.2px;
  line-height: 1.15;
}
.brand .subtitle { color: var(--muted); font-size: 12px; }

nav {
  display: grid;
  gap: 6px;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 12px;
  border-radius: 10px;
  color: var(--text);
  border: 1px solid transparent;
  background: rgba(255, 255, 255, 0.02);
  transition: border 120ms ease, transform 120ms ease;
}
.nav-item:hover { border-color: rgba(255, 255, 255, 0.08); transform: translateY(-1px); }
.nav-item.active { border-color: rgba(92, 240, 199, 0.5); background: rgba(92, 240, 199, 0.08); }
.icon {
  width: 18px;
  height: 18px;
  flex: 0 0 18px;
  stroke: currentColor;
  stroke-width: 1.8;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0.92;
}

.grow { flex: 1; }
.ghost {
  margin-top: auto;
  position: sticky;
  bottom: 0;
  background: rgba(255, 255, 255, 0.04);
  color: var(--muted);
  border: 1px solid rgba(255, 255, 255, 0.06);
  border-radius: 10px;
  padding: 8px;
  cursor: pointer;
  z-index: 1;
}

.content {
  margin-left: var(--sidebar-width, 280px);
  padding: 26px 32px 36px;
  width: auto;
  min-width: 0;
  min-height: 100vh;
  min-height: var(--viewport-height, 100vh);
  transition: margin-left 180ms ease;
}
.top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.header-main {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  min-width: 0;
}
.page-title { margin: 0; letter-spacing: 0.4px; }
.user { display: flex; align-items: center; gap: 10px; }
.menu-toggle {
  display: none;
  width: 44px;
  height: 44px;
  padding: 0;
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(255, 255, 255, 0.04);
  color: var(--text);
  align-items: center;
  justify-content: center;
  gap: 4px;
  flex-direction: column;
  flex: 0 0 44px;
}
.menu-toggle span {
  display: block;
  width: 18px;
  height: 2px;
  border-radius: 999px;
  background: currentColor;
}
.avatar {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--panel);
  display: grid;
  place-items: center;
  color: var(--accent);
  border: 1px solid rgba(255, 255, 255, 0.05);
}
.login { font-weight: 600; }
.logout { color: var(--muted); font-size: 13px; }
.page { display: grid; gap: 14px; min-width: 0; }

@media (max-width: 960px) {
  .side-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(3, 5, 8, 0.62);
    opacity: 0;
    pointer-events: none;
    transition: opacity 180ms ease;
    z-index: 19;
  }
  .side-backdrop.visible {
    opacity: 1;
    pointer-events: auto;
  }
  .side {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    z-index: 20;
    width: min(86vw, 320px);
    max-width: 320px;
    overflow-y: auto;
    flex-direction: column;
    align-items: stretch;
    gap: 14px;
    min-height: 100vh;
    border-right: 1px solid rgba(255, 255, 255, 0.06);
    border-bottom: none;
    padding: 18px 14px 20px;
    transform: translateX(calc(-100% - 16px));
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.45);
  }
  .side.mobile-open {
    transform: translateX(0);
  }
  .side.collapsed {
    width: min(86vw, 320px);
    padding: 18px 14px 20px;
  }
  .side.collapsed .nav-item span:last-child {
    display: inline;
  }
  .side.collapsed .brand .title,
  .side.collapsed .brand .subtitle {
    display: block;
  }
  nav {
    width: 100%;
  }
  .nav-item {
    justify-content: flex-start;
    width: 100%;
  }
  .brand { padding: 0; }
  .ghost { display: none; }
  .content {
    margin-left: 0;
    width: auto;
    padding: 18px 14px 26px;
  }
  .menu-toggle {
    display: inline-flex;
  }
}

@media (max-width: 640px) {
  .top { flex-direction: column; align-items: flex-start; gap: 8px; }
  .content { padding: 16px 12px 24px; }
  .user {
    width: 100%;
    justify-content: space-between;
  }
  .header-main {
    width: 100%;
  }
  .side {
    width: min(92vw, 320px);
  }
}
</style>
