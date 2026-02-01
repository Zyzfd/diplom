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
  display: grid;
  place-items: center;
  padding: 32px 14px;
}
.panel {
  width: min(520px, 100%);
  max-height: calc(100vh - 64px);
  overflow: auto;
  padding: 32px;
  border-radius: 18px;
  box-shadow: 0 18px 44px rgba(0, 0, 0, 0.4);
  margin: 0 auto;
}
@media (max-width: 540px) {
  .panel { padding: 22px; border-radius: 14px; }
}
</style>
