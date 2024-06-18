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
            URL: "http://localhost:8079/"
        }
    },
    methods: {
        getComputer(){
            axios.get(this.URL + "computers/" + this.machineId)
                .then(response => {
                    this.computer = response.data;
                    this.computer.date = this.computer.date.split('-').reverse().join('-');
                })
                .catch(error => {
                    console.log(error);
                });
            console.log(this.computer);
        },
        onOffMetod(computer){
                computer.status = false;
                axios.put(this.URL + `computers/${computer.id}`, computer)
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
    <h1 v-if="computer.status == true">Статус: {{ "Включен&nbsp;" }}</h1>
    <h1 v-else>Статус: {{ "Выключен&nbsp;" }}</h1>
    <button class="btn btn-danger mx-1" :disabled="!computer.status" @click="offMetod(computer);">Выкл</button>
    </div>
    <h1>mac-адрес: {{ computer.mac }}</h1>
    <h1>ОС: {{ computer.os }}</h1>
    <h1>Дата регистрации: {{ computer.date }}</h1>
</div>
</template>