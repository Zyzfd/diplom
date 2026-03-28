<template>
  <div class="tree">
    <div class="tree-toolbar">
      <div class="meta">Групп: {{ groups.length }}</div>
      <div class="tree-actions">
        <button
          class="btn secondary tree-action-btn"
          type="button"
          :disabled="!groups.length"
          @click="expandAll"
        >
          Развернуть все
        </button>
        <button
          class="btn secondary tree-action-btn"
          type="button"
          :disabled="!groups.length"
          @click="collapseAll"
        >
          Свернуть все
        </button>
      </div>
    </div>
    <div v-for="group in groups" :key="group.id" class="group card">
      <header class="group-head">
        <button
          class="group-main"
          type="button"
          @click="toggleCollapse(group.id)"
        >
          <span class="collapse-indicator" :class="{ collapsed: isCollapsed(group.id) }">▾</span>
          <div class="group-copy">
            <div class="name">{{ group.name }}</div>
            <div class="meta">{{ group.pcs?.length || 0 }} устройств</div>
          </div>
        </button>
        <div class="head-actions">
          <div class="chips">
            <span class="chip">В сети: {{ aliveCount(group) }}</span>
            <span class="chip">Офлайн: {{ offlineCount(group) }}</span>
          </div>
          <button
            class="btn secondary tree-action-btn"
            type="button"
            @click.stop="toggleCollapse(group.id)"
          >
            {{ isCollapsed(group.id) ? 'Развернуть' : 'Свернуть' }}
          </button>
          <label
            class="checkbox"
            :class="{
              checked: isGroupAllSelected(group),
              indeterminate: isGroupIndeterminate(group)
            }"
          >
            <input
              type="checkbox"
              :checked="isGroupAllSelected(group)"
              @change="() => $emit('toggle-group', groupIds(group), isGroupAllSelected(group))"
            />
            <span></span>
          </label>
          <span class="meta select-label">Все</span>
          <button
            v-if="allowGroupDelete"
            class="btn secondary tree-action-btn danger-outline"
            type="button"
            :disabled="deletingGroupId === group.id"
            @click.stop="$emit('delete-group', group)"
          >
            {{ deletingGroupId === group.id ? 'Удаление...' : 'Удалить группу' }}
          </button>
        </div>
      </header>
      <div v-if="!isCollapsed(group.id)" class="pcs">
        <div
          v-for="pc in group.pcs"
          :key="pc.id"
          class="pc-row"
        >
          <label
            class="checkbox"
            :class="{ checked: isSelected(pc.id) }"
          >
            <input
              type="checkbox"
              :checked="isSelected(pc.id)"
              @change="$emit('toggle', pc.id)"
            />
            <span></span>
          </label>
          <div class="info">
            <div class="title-line">
              <RouterLink :to="`/computers/${pc.id}`" class="pc-name">
                {{ pc.name }}
              </RouterLink>
              <StatusPill :alive="pc.alive" />
            </div>
            <div class="sub">IP {{ pc.ip }} · MAC {{ pc.mac }} · {{ pc.os }}</div>
          </div>
        </div>
      </div>
      <div v-else class="collapsed-note">
        Список ПК скрыт. Разверните группу, чтобы увидеть устройства и выбрать их.
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue';
import StatusPill from './StatusPill.vue';

const props = defineProps({
  groups: { type: Array, default: () => [] },
  selected: { type: Array, default: () => [] },
  allowGroupDelete: { type: Boolean, default: false },
  deletingGroupId: { type: Number, default: null }
});

const groupIds = (group) => group.pcs?.map((pc) => pc.id) || [];
const isSelected = (id) => props.selected.includes(id);
const aliveCount = (group) => group.pcs?.filter((pc) => pc.alive).length || 0;
const offlineCount = (group) => group.pcs?.filter((pc) => !pc.alive).length || 0;
const collapsedGroupIds = ref([]);

watch(
  () => props.groups.map((group) => group.id),
  (groupIdsList) => {
    collapsedGroupIds.value = collapsedGroupIds.value.filter((id) => groupIdsList.includes(id));
  },
  { immediate: true }
);

const isCollapsed = (groupId) => collapsedGroupIds.value.includes(groupId);
const toggleCollapse = (groupId) => {
  if (isCollapsed(groupId)) {
    collapsedGroupIds.value = collapsedGroupIds.value.filter((id) => id !== groupId);
    return;
  }
  collapsedGroupIds.value = [...collapsedGroupIds.value, groupId];
};
const collapseAll = () => {
  collapsedGroupIds.value = props.groups.map((group) => group.id);
};
const expandAll = () => {
  collapsedGroupIds.value = [];
};

const isGroupAllSelected = (group) => {
  const ids = groupIds(group);
  return ids.length > 0 && ids.every((id) => isSelected(id));
};
const isGroupIndeterminate = (group) => {
  const ids = groupIds(group);
  return ids.some((id) => isSelected(id)) && !isGroupAllSelected(group);
};
</script>

<style scoped>
.tree { display: grid; gap: 12px; }
.tree-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.tree-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.tree-action-btn {
  padding: 8px 11px;
  font-size: 13px;
}
.group-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
}
.group-main {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
  padding: 0;
  color: inherit;
  border: none;
  background: transparent;
  cursor: pointer;
  text-align: left;
}
.collapse-indicator {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.05);
  transition: transform 140ms ease, background 140ms ease;
}
.collapse-indicator.collapsed {
  transform: rotate(-90deg);
}
.name { font-weight: 700; }
.meta { color: var(--muted); font-size: 12px; }
.chips { display: flex; gap: 8px; flex-wrap: wrap; justify-content: flex-end; }
.pcs { display: grid; gap: 10px; }
.collapsed-note {
  color: var(--muted);
  font-size: 13px;
  padding: 4px 2px 2px;
}
.pc-row {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 10px;
  align-items: center;
  padding: 10px 12px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.03);
  border: 1px solid rgba(255, 255, 255, 0.04);
}
.pc-name { font-weight: 600; }
.sub { color: var(--muted); font-size: 13px; }
.title-line { display: flex; gap: 10px; align-items: center; justify-content: space-between; }

.checkbox {
  position: relative;
  width: 20px;
  height: 20px;
  border-radius: 6px;
  border: 1.5px solid rgba(255, 255, 255, 0.35);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: border-color 140ms ease, box-shadow 140ms ease, background 140ms ease;
  background: rgba(255, 255, 255, 0.02);
}
.checkbox input {
  position: absolute;
  opacity: 0;
  inset: 0;
  cursor: pointer;
}
.checkbox span {
  width: 12px;
  height: 12px;
  border-radius: 4px;
  background: transparent;
  transition: background 140ms ease, transform 140ms ease;
}
.checkbox.checked {
  border-color: rgba(92, 240, 199, 0.8);
  box-shadow: 0 6px 18px rgba(92, 240, 199, 0.25);
}
.checkbox.checked span {
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
}
.checkbox.indeterminate span {
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
  transform: scale(0.6);
}
.head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}
.select-label { min-width: 32px; }
.danger-outline {
  border-color: rgba(255, 107, 107, 0.45);
  color: #ff9f9f;
}

@media (max-width: 900px) {
  .group-head,
  .tree-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .head-actions {
    justify-content: flex-start;
  }
}

@media (max-width: 640px) {
  .title-line,
  .head-actions,
  .tree-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .tree-action-btn {
    width: 100%;
  }

  .select-label {
    min-width: 0;
  }
}
</style>
