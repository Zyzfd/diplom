<script>
import {Statistic} from "../statistic/Statistic";
import Chart from "./Chart.vue";
import DatePicker from 'vue3-datepicker';
export default {
    created() {
        this.formStat();
    },
    data() {
        return{
            itog: {},
            chartDataArray: [],
            date1: new Date(),
            date2: new Date()
        }
    },
    watch: {
        itog(newVal) {
            this.chartDataArray = Object.keys(newVal).map(dateReg => {
                return { dateReg: dateReg, count: newVal[dateReg] }
            });
            }
    },
    components: {
      DatePicker,
      Chart
    },
    methods: {
        async formStat(){
            const TYPE_REGIST = "regist";
            const statistic = new Statistic(TYPE_REGIST);
            this.itog = await statistic.formStatistic(this.date1, this.date2);
        },
        updateDate1(value) {
            this.date1 = value;
            this.formStat();
        },
        updateDate2(value) {
            this.date2 = value;
            this.formStat();
        }
    },
    
}
</script>
<template>
    <div class="container mt-4">
        <div class="d-flex justify-content-center my-2">
            <h1>Выберите дату начала сбора статистики&nbsp;</h1>
            <DatePicker class="mx-1 mt-3" v-model="date1" @update:modelValue="updateDate1"></DatePicker>
        </div>
        <div class="d-flex justify-content-center my-2">
            <h1>Выберите дату окончания сбора статистики&nbsp;</h1>
            <DatePicker class="mx-1 mt-3" v-model="date2" @update:modelValue="updateDate2"></DatePicker>
        </div>
        <table class="table">
            <thead>
            <tr>
                <th>Даты</th>
                <th>Кол-во зарегистрированных машин</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in chartDataArray" :key="item.dateReg">
                <td>{{item.dateReg}}</td>
                <td>{{item.count}}</td>
            </tr>
            </tbody>
        </table>
        <div class="d-flex justify-content-center my-2">
            <Chart v-if="chartDataArray.length > 0" :chart-data-array="chartDataArray" />
        </div>
    </div>
</template>