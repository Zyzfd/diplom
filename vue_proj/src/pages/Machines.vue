<script>
import 'axios';
import axios from "axios";
import Computer from "../models/Computer";
import DatePicker from 'vue3-datepicker';

    export default {
        created() {
            this.getComputers();
        },
        data() {
            return{
                computers: [],
                currentComputers: [],
                computer: new Computer(),
                URL: "https://api.remote-administration.zyzf.space",
                filtr: "не применен",
                sortMode: "имени",
                searchText: "",
                date1: new Date(),
                date2: new Date()
            }
        },
        beforeCreate() {
            if (localStorage.getItem("code") == null) {
                this.$router.push("/login");
            }
        },
        components: {
            DatePicker
        },
        methods: {
            getComputers(){
                axios.get(this.URL + "/statistic/")
                    .then(response => {
                        this.computers = response.data;
                        this.currentComputers = this.computers;
                        this.searchText = "";
                        this.filtrs();
                        this.search();
                    })
                    .catch(error => {
                        console.log(error);
                    });
                for(var computer of this.computers){
                    computer.registrationDate = computer.registrationDate.split('-').reverse().join('-');
                }
                console.log(this.computers);
                console.log(this.currentComputers);
            },
            async offMetod(id){
                try {
                    const response = await axios.get(this.URL + '/command/', {
                        params: {
                            command: "poweroff",
                            pcId: id,
                        }
                    });
                    this.getComputers();
                    console.log('Выключение машины прошло успешно', response);
                } catch (error) {
                    console.error('Ошибка при выключении', error);
                }
            },
            filtrs(){
                if(this.filtr == "включенные"){
                    this.currentComputers = [];
                    for(var computer of this.computers){
                        if(computer.alive == true){
                            this.currentComputers.push(computer);
                        }
                    }
                }
                else if(this.filtr == "выключенные"){
                    this.currentComputers = [];
                    for(var computer of this.computers){
                        if(computer.alive == false){
                            this.currentComputers.push(computer);
                        }
                    }
                }
                else{
                    this.currentComputers = this.computers;
                }
            },
            filtrsDate(){
                this.currentComputers = [];
                for(var computer of this.computers){
                    let date = new Date(computer.registrationDate.split('-').reverse().join('-'));
                    if((date >= this.date1) && (date <= this.date2)){
                        this.currentComputers.push(computer);
                    }
                }
            },
            sorting(){
                if(this.sortMode == "имени"){
                    this.currentComputers.sort((a, b) => a.name.localeCompare(b.name))
                }
                else{
                    this.currentComputers.sort(function(a, b) {
                    var c = new Date(a.registrationDate.split('-').reverse().join('-'));
                    var d = new Date(b.registrationDate.split('-').reverse().join('-'));
                    return c-d;
                });
                }
            },
            search(){
                this.currentComputers = [];
                for(var computer of this.computers){
                    if(computer.name.toLowerCase().includes(this.searchText.toLowerCase())){
                        this.currentComputers.push(computer);
                    }
                }
            },
            goToComputerPage(computerId) {
                router.push({ name: 'ComputerDetail', params: { id: computerId } });
            }
        }
    }
</script>
<template>
    <div class="container mt-4">
        <h1 class="text-center text-danger mb-4">Компьютеры</h1>
        <div class="d-flex justify-content-center my-2">
            <h2>Фильтр по статусу:&nbsp;</h2>
            <select class="mx-1" v-model="filtr">
                <option>не применен</option>
                <option>включенные</option>
                <option>выключенные</option>
            </select>
            <button class="btn btn-success mx-1" @click="filtrs();">Фильтровать</button>
        </div>
        <div class="d-flex justify-content-center my-2">
            <h2>Фильтр по дате: от&nbsp;</h2>
            <DatePicker class="mx-1 mt-2" v-model="date1"></DatePicker>
            <h2>&nbspдо&nbsp;</h2>
            <DatePicker class="mx-1 mt-2" v-model="date2"></DatePicker>
            <button class="btn btn-success mx-1" @click="filtrsDate();">Фильтровать</button>
            <button class="btn btn-secondary mx-1" @click="getComputers();">Сброс фильтров</button>
        </div>
        <div class="d-flex justify-content-center my-2">
            <h2>Сортировка по:&nbsp;</h2>
            <select class="mx-1" v-model="sortMode">
                <option>имени</option>
                <option>дате</option>
            </select>
            <button class="btn btn-success mx-1" @click="sorting();">Сортировать</button>
            <button class="btn btn-secondary mx-1" @click="getComputers();">Сброс сортировки</button>
        </div>
        <div class="d-flex justify-content-center my-2">
            <h2>Поиск по имени:&nbsp;</h2>
            <input class="mx-1" v-model="searchText">
            <button class="btn btn-success mx-1" @click="search()">Найти</button>
            <button class="btn btn-secondary mx-1" @click="getComputers();">Очистить</button>
        </div>
        <div class="d-flex justify-content-center my-2">
            <button class="btn btn-success mx-1" v-print="{id: 'compTable'}">Вывести на печать</button>
        </div>
        <table id="compTable" class="table">
            <thead>
            <tr>
                <th>ID</th>
                <th>Название</th>
                <th>Статус</th>
                <th>История регистрации</th>
                <th></th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="cmp in currentComputers" :key="cmp.id">
                <td>{{ cmp.id }}</td>
                <td>{{ cmp.name }}</td>
                <td v-if="cmp.alive == true">{{ "Включен" }}</td>
                <td v-else>{{ "Выключен" }}</td>
                <td>{{ cmp.registrationDate }}</td>
                <td class="d-flex justify-content-evenly">
                    <button class="btn btn-danger" :disabled="(!cmp.alive || cmp.isUpdate)" @click="offMetod(cmp.id);">Выкл</button>
                    <router-link :to="`/machine/${cmp.id}`" class="nav-link"><button class="btn btn-info">инфо</button></router-link>
                </td>
            </tr>
            </tbody>
        </table>
    </div>
</template>