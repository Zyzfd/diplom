import { createRouter, createWebHistory } from 'vue-router';
import { useAuthStore } from '@/stores/auth';

const ComputersView = () => import('@/views/ComputersView.vue');
const ComputerDetailView = () => import('@/views/ComputerDetailView.vue');
const LoginView = () => import('@/views/LoginView.vue');
const RegisterView = () => import('@/views/RegisterView.vue');
const UsersView = () => import('@/views/UsersView.vue');
const SoftwareDiffReportView = () => import('@/views/SoftwareDiffReportView.vue');
const PcUptimeReportView = () => import('@/views/PcUptimeReportView.vue');
const SoftwareInstallView = () => import('@/views/SoftwareInstallView.vue');
const ProvisioningView = () => import('@/views/ProvisioningView.vue');
const RemoteDesktopView = () => import('@/views/RemoteDesktopView.vue');

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', redirect: '/computers' },
    {
      path: '/computers',
      name: 'computers',
      component: ComputersView,
      meta: { requiresAuth: true, title: 'Группы компьютеров' }
    },
    {
      path: '/computers/:id',
      name: 'computer',
      component: ComputerDetailView,
      meta: { requiresAuth: true, title: 'Карточка ПК' }
    },
    {
      path: '/computers/:id/remote-desktop',
      name: 'computer-remote-desktop',
      component: RemoteDesktopView,
      meta: {
        requiresAuth: true,
        title: 'Удаленный доступ',
        subtitle: 'VNC, RDP и SSH через браузер'
      }
    },
    {
      path: '/users',
      name: 'users',
      component: UsersView,
      meta: { requiresAuth: true, title: 'Пользователи' }
    },
    {
      path: '/reports/software-diff',
      name: 'software-diff-report',
      component: SoftwareDiffReportView,
      meta: { requiresAuth: true, title: 'Отчет по ПО', subtitle: 'Различия ПО в группе ПК' }
    },
    {
      path: '/reports/uptime',
      name: 'pc-uptime-report',
      component: PcUptimeReportView,
      meta: {
        requiresAuth: true,
        title: 'Время работы ПК',
        subtitle: 'Онлайн-интервалы и суммарное время по группе'
      }
    },
    {
      path: '/software-install',
      name: 'software-install',
      component: SoftwareInstallView,
      meta: {
        requiresAuth: true,
        title: 'Установка ПО',
        subtitle: 'Пакеты, архивы MSI и install job'
      }
    },
    {
      path: '/provisioning',
      name: 'provisioning',
      component: ProvisioningView,
      meta: {
        requiresAuth: true,
        title: 'Автоматическое развертывание',
        subtitle: 'SSH-доступ и задания развертывания агента для ПК'
      }
    },
    {
      path: '/login',
      name: 'login',
      component: LoginView,
      meta: { layout: 'auth', title: 'Вход' }
    },
    {
      path: '/register',
      name: 'register',
      component: RegisterView,
      meta: { layout: 'auth', title: 'Регистрация' }
    }
  ]
});

router.beforeEach((to, from, next) => {
  const auth = useAuthStore();
  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    next({ name: 'login', query: { redirect: to.fullPath } });
    return;
  }
  if ((to.name === 'login' || to.name === 'register') && auth.isAuthenticated) {
    next({ name: 'computers' });
    return;
  }
  next();
});

export default router;
