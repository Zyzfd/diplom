<script>
import { Bar } from 'vue-chartjs'
import { Chart as ChartJS, Title, Tooltip, BarElement, CategoryScale, LinearScale } from 'chart.js'

ChartJS.register(Title, Tooltip, BarElement, CategoryScale, LinearScale)

export default {
  name: 'BarChart',
  components: {
    Bar
  },
  props: {
    chartDataArray: Array
  },
  computed: {
    chartData() {
      return {
        labels: this.chartDataArray.map(item => item.dateReg),
        datasets: [{
          label: 'Количество зарегистрированных машин',
          data: this.chartDataArray.map(item => item.count),
          backgroundColor: this.chartDataArray.map(() => this.getRandomColor()),
          borderWidth: 1
        }]
      }
    },
    chartOptions() {
      return {
        responsive: true
      }
    }
  },
  methods: {
    getRandomColor() {
      var letters = '0123456789ABCDEF';
      var color = '#';
      for (var i = 0; i < 6; i++) {
        color += letters[Math.floor(Math.random() * 16)];
      }
      return color;
    }
  }
}
</script>

<template>
  <Bar :data="chartData" :options="chartOptions" />
</template>