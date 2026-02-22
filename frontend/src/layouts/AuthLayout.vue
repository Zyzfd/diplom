<template>
  <div class="auth-shell">
    <div class="panel app-panel">
      <slot />
    </div>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px 12px;
}
.panel {
  width: min(520px, calc(100vw - 24px));
  max-width: 520px;
  padding: 28px;
  border-radius: 18px;
  box-shadow: 0 18px 44px rgba(0, 0, 0, 0.4);
  margin: 0 auto;
}
@media (max-width: 540px) {
  .panel { padding: 22px; border-radius: 14px; }
}
</style>
