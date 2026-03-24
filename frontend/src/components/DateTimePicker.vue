<template>
  <div ref="root" class="date-time-picker" :class="{ open, disabled }">
    <button
      :id="inputId"
      class="picker-trigger"
      type="button"
      :disabled="disabled"
      @click="toggle"
    >
      <svg class="picker-icon" viewBox="0 0 24 24" aria-hidden="true">
        <path d="M8.25 3.75v3" />
        <path d="M15.75 3.75v3" />
        <path d="M3.75 9.75h16.5" />
        <path d="M5.25 6.75h13.5A1.5 1.5 0 0 1 20.25 8.25v10.5a1.5 1.5 0 0 1-1.5 1.5H5.25a1.5 1.5 0 0 1-1.5-1.5V8.25a1.5 1.5 0 0 1 1.5-1.5Z" />
        <path d="M12 13.5v3l2.25 1.5" />
      </svg>
      <span class="picker-value">{{ displayValue }}</span>
      <svg class="picker-caret" viewBox="0 0 24 24" aria-hidden="true">
        <path d="m6 9 6 6 6-6" />
      </svg>
    </button>

    <div v-if="open" class="picker-popover app-panel" :class="`align-${align}`">
      <div class="picker-header">
        <button class="icon-button" type="button" @click="shiftMonth(-1)" aria-label="Предыдущий месяц">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m15 6-6 6 6 6" />
          </svg>
        </button>
        <div class="picker-month">{{ monthLabel }}</div>
        <button class="icon-button" type="button" @click="shiftMonth(1)" aria-label="Следующий месяц">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="m9 6 6 6-6 6" />
          </svg>
        </button>
      </div>

      <div class="picker-content">
        <section class="calendar-panel">
          <div class="weekday-row">
            <span v-for="weekday in weekdays" :key="weekday">{{ weekday }}</span>
          </div>

          <div class="day-grid">
            <button
              v-for="cell in dayCells"
              :key="cell.key"
              class="day-button"
              type="button"
              :class="{
                outside: !cell.inMonth,
                selected: isSameDay(cell.date, selectedDate),
                today: isSameDay(cell.date, today)
              }"
              @click="selectDay(cell.date)"
            >
              {{ cell.label }}
            </button>
          </div>
        </section>

        <section class="time-panel">
          <div class="time-heading">Время</div>
          <div class="time-columns">
            <div class="time-column">
              <span class="time-label">Часы</span>
              <div class="time-list">
                <button
                  v-for="hour in hours"
                  :key="`hour-${hour}`"
                  class="time-button"
                  type="button"
                  :class="{ selected: hour === selectedHour }"
                  @click="setHour(hour)"
                >
                  {{ pad(hour) }}
                </button>
              </div>
            </div>

            <div class="time-column">
              <span class="time-label">Минуты</span>
              <div class="time-list">
                <button
                  v-for="minute in minutes"
                  :key="`minute-${minute}`"
                  class="time-button"
                  type="button"
                  :class="{ selected: minute === selectedMinute }"
                  @click="setMinute(minute)"
                >
                  {{ pad(minute) }}
                </button>
              </div>
            </div>
          </div>
        </section>
      </div>

      <div class="picker-footer">
        <button class="footer-link" type="button" @click="setToday">Сегодня</button>
        <button class="footer-link" type="button" @click="setCurrentTime">Сейчас</button>
        <button class="footer-link accent" type="button" @click="close">Готово</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';

const props = defineProps({
  modelValue: { type: String, default: '' },
  inputId: { type: String, default: undefined },
  align: { type: String, default: 'start' },
  disabled: { type: Boolean, default: false }
});

const emit = defineEmits(['update:modelValue']);

const weekdays = ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс'];
const hours = Array.from({ length: 24 }, (_, index) => index);
const minutes = Array.from({ length: 60 }, (_, index) => index);

const root = ref(null);
const open = ref(false);
const displayedMonth = ref(startOfMonth(parseModelValue(props.modelValue) || new Date()));
const today = normalizedMinuteDate(new Date());

const selectedDate = computed(() => parseModelValue(props.modelValue) || normalizedMinuteDate(new Date()));
const selectedHour = computed(() => selectedDate.value.getHours());
const selectedMinute = computed(() => selectedDate.value.getMinutes());

const displayValue = computed(() => {
  const date = parseModelValue(props.modelValue);
  if (!date) return 'Выберите дату и время';
  return date.toLocaleString('ru-RU', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  });
});

const monthLabel = computed(() => {
  const label = displayedMonth.value.toLocaleDateString('ru-RU', {
    month: 'long',
    year: 'numeric'
  });
  return label.charAt(0).toUpperCase() + label.slice(1);
});

const dayCells = computed(() => {
  const monthStart = startOfMonth(displayedMonth.value);
  const calendarStart = startOfCalendar(monthStart);
  return Array.from({ length: 42 }, (_, index) => {
    const date = addDays(calendarStart, index);
    return {
      key: toDateKey(date),
      date,
      label: date.getDate(),
      inMonth: date.getMonth() === monthStart.getMonth()
    };
  });
});

watch(
  () => props.modelValue,
  (value) => {
    const parsed = parseModelValue(value);
    if (parsed) {
      displayedMonth.value = startOfMonth(parsed);
    }
  },
  { immediate: true }
);

onMounted(() => {
  document.addEventListener('mousedown', handleDocumentClick);
  document.addEventListener('keydown', handleDocumentKeydown);
});

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', handleDocumentClick);
  document.removeEventListener('keydown', handleDocumentKeydown);
});

function handleDocumentClick(event) {
  if (!open.value) return;
  if (root.value?.contains(event.target)) return;
  close();
}

function handleDocumentKeydown(event) {
  if (event.key === 'Escape') {
    close();
  }
}

function toggle() {
  if (props.disabled) return;
  open.value = !open.value;
  if (open.value) {
    displayedMonth.value = startOfMonth(selectedDate.value);
  }
}

function close() {
  open.value = false;
}

function shiftMonth(offset) {
  const nextMonth = new Date(displayedMonth.value);
  nextMonth.setMonth(nextMonth.getMonth() + offset, 1);
  displayedMonth.value = startOfMonth(nextMonth);
}

function selectDay(date) {
  const nextDate = withTime(date, selectedHour.value, selectedMinute.value);
  updateValue(nextDate);
  displayedMonth.value = startOfMonth(date);
}

function setHour(hour) {
  updateValue(withTime(selectedDate.value, hour, selectedMinute.value));
}

function setMinute(minute) {
  updateValue(withTime(selectedDate.value, selectedHour.value, minute));
}

function setToday() {
  const base = normalizedMinuteDate(new Date());
  updateValue(withTime(base, selectedHour.value, selectedMinute.value));
  displayedMonth.value = startOfMonth(base);
}

function setCurrentTime() {
  const current = normalizedMinuteDate(new Date());
  updateValue(current);
  displayedMonth.value = startOfMonth(current);
}

function updateValue(date) {
  emit('update:modelValue', toDateTimeLocalValue(date));
}

function parseModelValue(value) {
  if (!value) return null;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? null : normalizedMinuteDate(date);
}

function normalizedMinuteDate(date) {
  const next = new Date(date);
  next.setSeconds(0, 0);
  return next;
}

function startOfMonth(date) {
  const next = normalizedMinuteDate(date);
  next.setDate(1);
  next.setHours(0, 0, 0, 0);
  return next;
}

function startOfCalendar(date) {
  const first = startOfMonth(date);
  const shift = (first.getDay() + 6) % 7;
  return addDays(first, -shift);
}

function addDays(date, days) {
  const next = new Date(date);
  next.setDate(next.getDate() + days);
  return next;
}

function withTime(date, hoursValue, minutesValue) {
  const next = new Date(date);
  next.setHours(hoursValue, minutesValue, 0, 0);
  return next;
}

function toDateTimeLocalValue(date) {
  const normalized = normalizedMinuteDate(date);
  const offset = normalized.getTimezoneOffset();
  const local = new Date(normalized.getTime() - offset * 60 * 1000);
  return local.toISOString().slice(0, 16);
}

function isSameDay(left, right) {
  return toDateKey(left) === toDateKey(right);
}

function toDateKey(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

function pad(value) {
  return String(value).padStart(2, '0');
}
</script>

<style scoped>
.date-time-picker {
  position: relative;
}

.picker-trigger {
  width: 100%;
  min-height: 48px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  border: 1px solid rgba(123, 215, 255, 0.18);
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.05), rgba(255, 255, 255, 0.025));
  color: var(--text);
  font: inherit;
  cursor: pointer;
  transition: border-color 140ms ease, box-shadow 140ms ease, transform 140ms ease;
}

.picker-trigger:hover:not(:disabled) {
  transform: translateY(-1px);
}

.date-time-picker.open .picker-trigger,
.picker-trigger:focus-visible {
  outline: none;
  border-color: rgba(92, 240, 199, 0.42);
  box-shadow: 0 0 0 4px rgba(92, 240, 199, 0.08);
}

.picker-trigger:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.picker-icon,
.picker-caret {
  width: 18px;
  height: 18px;
  color: var(--accent);
  stroke: currentColor;
  stroke-width: 1.9;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
  flex: 0 0 auto;
}

.picker-caret {
  margin-left: auto;
  color: var(--muted);
}

.picker-value {
  font-variant-numeric: tabular-nums;
}

.picker-popover {
  position: absolute;
  top: calc(100% + 12px);
  z-index: 30;
  width: min(100vw - 48px, 560px);
  padding: 16px;
  border-radius: 18px;
  background:
    linear-gradient(180deg, rgba(19, 24, 31, 0.98), rgba(15, 18, 24, 0.98));
  border: 1px solid rgba(123, 215, 255, 0.14);
}

.picker-popover.align-start {
  left: 0;
}

.picker-popover.align-end {
  right: 0;
}

.picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.picker-month {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.icon-button {
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.04);
  color: var(--text);
  cursor: pointer;
}

.icon-button svg {
  width: 16px;
  height: 16px;
  stroke: currentColor;
  stroke-width: 2;
  fill: none;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.picker-content {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(180px, 0.9fr);
  gap: 16px;
}

.calendar-panel {
  min-width: 0;
}

.weekday-row {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6px;
  margin-bottom: 8px;
  color: var(--muted);
  font-size: 12px;
  text-align: center;
}

.day-grid {
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: 6px;
}

.day-button {
  aspect-ratio: 1;
  min-height: 40px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.03);
  color: var(--text);
  font: inherit;
  cursor: pointer;
  transition: transform 140ms ease, border-color 140ms ease, background 140ms ease;
}

.day-button:hover,
.time-button:hover,
.footer-link:hover,
.icon-button:hover {
  border-color: rgba(123, 215, 255, 0.2);
  background: rgba(255, 255, 255, 0.07);
}

.day-button.outside {
  color: rgba(154, 163, 181, 0.5);
}

.day-button.today {
  border-color: rgba(123, 215, 255, 0.28);
}

.day-button.selected,
.time-button.selected {
  color: #07110f;
  background: linear-gradient(135deg, var(--accent), var(--accent-2));
  border-color: transparent;
  font-weight: 700;
}

.time-panel {
  display: grid;
  gap: 10px;
}

.time-heading {
  font-size: 13px;
  color: var(--muted);
}

.time-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.time-column {
  min-width: 0;
}

.time-label {
  display: block;
  margin-bottom: 8px;
  color: var(--muted);
  font-size: 12px;
}

.time-list {
  display: grid;
  gap: 6px;
  max-height: 244px;
  overflow-y: auto;
  padding-right: 4px;
}

.time-button {
  min-height: 38px;
  border: 1px solid transparent;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.03);
  color: var(--text);
  font: inherit;
  font-variant-numeric: tabular-nums;
  cursor: pointer;
}

.picker-footer {
  margin-top: 14px;
  display: flex;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
}

.footer-link {
  border: none;
  padding: 0;
  background: transparent;
  color: var(--muted);
  font: inherit;
  cursor: pointer;
}

.footer-link.accent {
  color: var(--accent);
}

.time-list::-webkit-scrollbar {
  width: 8px;
}

.time-list::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.14);
}

@media (max-width: 860px) {
  .picker-popover {
    width: min(100vw - 48px, 420px);
  }

  .picker-content {
    grid-template-columns: 1fr;
  }

  .time-list {
    max-height: 168px;
  }
}

@media (max-width: 520px) {
  .picker-popover.align-start,
  .picker-popover.align-end {
    left: 0;
    right: auto;
  }

  .picker-popover {
    width: min(100vw - 32px, 380px);
    padding: 14px;
  }

  .day-button {
    min-height: 36px;
    border-radius: 10px;
  }
}
</style>
