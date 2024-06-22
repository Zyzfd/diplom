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
        beforeCreate() {
            if (localStorage.getItem("code") == null) {
                this.$router.push("/login");
            }
        },
        watch: {
            itog(newVal) {
                this.chartDataArray = Object.keys(newVal).map(keyDiag => {
                    return { keyDiag: newVal[keyDiag].name + " " + newVal[keyDiag].ip, count: newVal[keyDiag].aliveTime }
                });
                }
        },
        components: {
            DatePicker,
            Chart
        },
        methods: {
            async formStat(){
                const TYPE_TIME = "time";
                const statistic = new Statistic(TYPE_TIME);
                this.itog = await statistic.formStatistic(this.date1, this.date2);
                console.log(this.itog);
            },
            updateDate1(value) {
                this.date1 = value;
                this.formStat();
            },
            updateDate2(value) {
                this.date2 = value;
                this.formStat();
            },
            printChart() {
            this.$nextTick(() => {
                const chartComponent = this.$refs.chartComponent;
                if (chartComponent && chartComponent.$el && chartComponent.$el.getContext) {
                    const canvas = chartComponent.$el;
                    const image = canvas.toDataURL('image/png');
                    const windowPrint = window.open('', '_blank');
                    windowPrint.document.write('<img src="' + image + '" onload="window.print();window.close()" />');
                    windowPrint.focus();
                    console.log('Диаграмма получена');
                } else {
                    console.log('Не удалось получить элемент canvas');
                }
            });
        }
        }
    }
</script>
<template>
    <div class="container mt-4">
        <h1 class="text-danger text-center mx-1 my-2">Статистика по времени жизни</h1>
        <div class="d-flex justify-content-center my-2">
            <h1>Выберите дату начала сбора статистики&nbsp;</h1>
            <DatePicker class="mx-1 mt-3" v-model="date1" @update:modelValue="updateDate1"></DatePicker>
        </div>
        <div class="d-flex justify-content-center my-2">
            <h1>Выберите дату окончания сбора статистики&nbsp;</h1>
            <DatePicker class="mx-1 mt-3" v-model="date2" @update:modelValue="updateDate2"></DatePicker>
        </div>
        <div class="d-flex justify-content-center my-2">
            <button class="btn btn-primary mx-1" v-print="{id: 'statTable'}">Печатать таблицу</button>
            <button class="btn btn-danger mx-1"  @click="printChart">Печатать диаграмму</button>
        </div>
        <table id="statTable" class="table">
            <thead>
            <tr>
                <th>Компьютеры</th>
                <th>Минут активности</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in chartDataArray" :key="item.keyDiag">
                <td>{{item.keyDiag}}</td>
                <td>{{item.count}}</td>
            </tr>
            </tbody>
        </table>
        <div class="d-flex justify-content-center my-2">
                <Chart ref="chartComponent" v-if="chartDataArray.length > 0" :chart-data-array="chartDataArray" />
        </div>
    </div>
</template>