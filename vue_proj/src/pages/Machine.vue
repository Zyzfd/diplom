<script>
import 'axios';
import axios from "axios";
import Computer from "../models/Computer";

export default {
    created() {
        this.machineId = this.$route.params.id;
        this.getComputer();
    },
    data(){
        return{
            machineId: null,
            computer: new Computer(),
            URL: "https://api.remote-administration.zyzf.space"
        }
    },
    beforeCreate() {
        if (localStorage.getItem("userLogin") == null) {
            this.$router.push("/login");
        }
    },
    methods: {
        getComputer(){
            axios.get(this.URL + "/statistic/" + this.machineId)
                .then(response => {
                    this.computer = response.data;
                    this.computer.registrationDate = this.computer.registrationDate.split('-').reverse().join('-');
                })
                .catch(error => {
                    console.log(error);
                });
            console.log(this.computer);
        },
        onOffMetod(computer){
                computer.status = false;
                axios.put(this.URL + `/statistic/${computer.id}`, computer)
                    .then(() =>{
                        const index = this.computers.findIndex((s) => s.id === computer.id);
                        if (index !== -1) {
                            this.computers[index] = { ...computer };
                        }
                        this.getComputer();
                    })
                console.log("Выключен " + computer);
            },
    }
}
</script>

<template>
<div>
    <h1>ID: {{ machineId }}</h1>
    <h1>Имя: {{ computer.name }}</h1>
    <h1>ip-адрес: {{ computer.ip }}</h1>
    <div class="d-flex justify-content-left">
    <h1 v-if="computer.alive == true">Статус: {{ "Включен&nbsp;" }}</h1>
    <h1 v-else>Статус: {{ "Выключен&nbsp;" }}</h1>
    <button class="btn btn-danger mx-1" :disabled="!computer.alive" @click="offMetod(computer);">Выкл</button>
    </div>
    <h1>mac-адрес: {{ computer.mac }}</h1>
    <h1>ОС: {{ computer.os }}</h1>
    <h1>Дата регистрации: {{ computer.registrationDate }}</h1>
</div>
</template>