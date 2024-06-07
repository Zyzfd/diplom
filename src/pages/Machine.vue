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
                })
                .catch(error => {
                    console.log(error);
                });
        },
        onOffMetod(computer){
                computer.status = !computer.status;
                axios.put(this.URL + `computers/${computer.id}`, computer)
                    .then(() =>{
                        const index = this.computers.findIndex((s) => s.id === computer.id);
                        if (index !== -1) {
                            this.computers[index] = { ...computer };
                        }
                        this.getComputer();
                    })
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
    <button class="btn btn-success mx-1" @click="onOffMetod(computer);">вкл/выкл</button>
    </div>
    <h1>mac-адрес: {{ computer.mac }}</h1>
    <h1>ОС: {{ computer.os }}</h1>
    <h1>Дата регистрации: {{ computer.date }}</h1>
</div>
</template>