<script setup>
import { ref, onMounted } from 'vue'
import router from '../router'
import axios from 'axios'
import Chart from 'primevue/chart'

const userId = ref(localStorage.getItem('userId'))

onMounted(() => {
  if (localStorage.getItem('userId') == null) {
    router.push('/login')
  }
  updateData()
})

function updateData() {
  chartOptions.value = setChartOptions()
  axios.get('/dashboard/allupsanddowns?userId=' + userId.value).then((response) => {
    allUpsAndDowns.value = response.data
    allUpsAndDownsChartData.value = setAllUpsAndDownsChartData()
  })
  axios.get('/dashboard/resourcesavaliblenow?userId=' + userId.value).then((response) => {
    avalibleNow.value = response.data
    avalibleNowChartData.value = setAvalibleNowChartData()
  })
}

const chartOptions = ref(null)

const allUpsAndDownsChartData = ref()
const allUpsAndDowns = ref()

const avalibleNowChartData = ref()
const avalibleNow = ref()

const setAllUpsAndDownsChartData = () => {
  const documentStyle = getComputedStyle(document.body)

  return {
    labels: ['UP', 'DOWN'],
    datasets: [
      {
        data: [allUpsAndDowns.value.first, allUpsAndDowns.value.second],
      },
    ],
  }
}

const setAvalibleNowChartData = () => {
  const documentStyle = getComputedStyle(document.body)

  return {
    labels: ['UP', 'DOWN'],
    datasets: [
      {
        data: [avalibleNow.value.first, avalibleNow.value.second],
      },
    ],
  }
}

const setChartOptions = () => {
  const documentStyle = getComputedStyle(document.documentElement)
  const textColor = documentStyle.getPropertyValue('--p-text-color')

  return {
    plugins: {
      legend: {
        labels: {
          cutout: '60%',
          color: textColor,
        },
      },
    },
  }
}
</script>

<template>
  <div class="main-content">
    <div class="main-content-header">
      <h1 class="main-content-title">Dashboard</h1>
    </div>
    <div class="main-content-body">
      <div class="chart-container">
        <h3>
          Соотношение всех
          <RouterLink style="text-decoration: none" to="/monitoring-data"
            >данных мониторинга</RouterLink
          >
          по статусу
        </h3>
        <Chart
          class="chart"
          type="doughnut"
          :data="allUpsAndDownsChartData"
          :options="chartOptions"
        />
      </div>
      <div class="chart-container">
        <h3>
          Соотношение доступных
          <RouterLink style="text-decoration: none" to="/web-resources">ресурсов</RouterLink> на
          данный момент
        </h3>
        <Chart class="chart" type="doughnut" :data="avalibleNowChartData" :options="chartOptions" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.main-content {
  margin: 5rem;
}

.main-content-title {
  font-size: 2.5rem;
}

.main-content-body {
  margin: 2.5rem;
  display: flex;
  flex-flow: row wrap;
  justify-content: center;
}

.chart-container {
  height: 40vh;
  width: 40vh;
}

.chart {
  height: 35vh;
}
</style>
