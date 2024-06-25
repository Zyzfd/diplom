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
            isOpen: false,
            isUpdate: false,
            machineId: null,
            computer: new Computer(),
            commandSend: '',
            textResponse: '',
            URL: "https://api.remote-administration.zyzf.space"
        }
    },
    beforeCreate() {
        if (localStorage.getItem("code") == null) {
            this.$router.push("/login");
        }
    },
    methods: {
        getComputer(){
            axios.get(this.URL + "/statistic/" + this.machineId)
                .then(response => {
                    this.computer = response.data;
                    this.computer.registrationDate = this.computer.registrationDate.split('-').reverse().join('-');
                    this.isUpdate = this.computer.isUpdate;
                })
                .catch(error => {
                    console.log(error);
                });
            console.log(this.computer);
        },
        async offMetod(id){
            try {
                    const response = await axios.get(this.URL + '/command/', {
                        params: {
                            command: "poweroff",
                            pcId: id,
                        }
                    });
                    this.getComputer();
                    console.log('Выключение машины прошло успешно', response);
                    alert('Машина ' + this.computer.name + ' успешно отключена');
                } catch (error) {
                    console.error('Ошибка при выключении', error);
                    alert('Не удалось выключить машину ' + this.computer.name);
                }           
        },
        async getAppMetod(id){
            try {
                    const response = await axios.get(this.URL + '/command/', {
                        params: {
                            command: "getApplications",
                            pcId: id,
                        }
                    });
                    this.getComputer();
                    console.log('Список ПО получен успешно', response);
                    this.textResponse = "Список ПО: \n" + response.data.result;
                    this.isOpen = true;
                } catch (error) {
                    console.error('Ошибка при получении списка ПО', error);
                    alert('Не удалось получить список ПО на машине ' + this.computer.name);
                }           
        },
        async updateMetod(id){
            alert('Было запущено обновление ПО на машине ' + this.computer.name);
            try {
                    const response = await axios.get(this.URL + '/command/', {
                        params: {
                            command: "update",
                            pcId: id,
                        }
                    });
                    this.getComputer();
                    console.log('Обновление ПО прошло успешно', response);
                    alert('ПО на машине ' + this.computer.name + ' было успешно обновлено');
                } catch (error) {
                    console.error('Ошибка при обновлении ПО', error);
                    alert('Не удалось обновить ПО на машине ' + this.computer.name);
                }           
        },
        async commandMetod(id){
            try {
                    const response = await axios.get(this.URL + '/command/custom', {
                        params: {
                            command: this.commandSend,
                            pcId: id,
                            userId: localStorage.getItem("userId")
                        }
                    });
                    this.getComputer();
                    console.log('Команда выполнена успешно', response);
                    this.textResponse = "Результат выполнения команды: \n" + response.data.result;
                    this.isOpen = true;
                } catch (error) {
                    console.error('Ошибка при выполнении команды', error);
                    alert('Не удалось выполнить команду на машине ' + this.computer.name);
                }           
        },
    }
}
</script>

<template>
<div v-if="!isUpdate" class="d-flex flex-row mx-1 my-2">
    <div>
        <h1>ID: {{ machineId }}</h1>
        <h1>Имя: {{ computer.name }}</h1>
        <h1>ip-адрес: {{ computer.ip }}</h1>
        <div class="d-flex justify-content-left">
        <h1 v-if="computer.alive == true">Статус: {{ "Включен&nbsp;" }}</h1>
        <h1 v-else>Статус: {{ "Выключен&nbsp;" }}</h1>
        <button class="btn btn-danger mx-1" :disabled="!computer.alive" @click="offMetod(machineId);">Выкл</button>
        </div>
        <h1>mac-адрес: {{ computer.mac }}</h1>
        <h1>ОС: {{ computer.os }}</h1>
        <h1>Дата регистрации: {{ computer.registrationDate }}</h1>
    </div>
    <div>
        <div class="d-flex flex-row mb-2">
            <h1>Команды</h1>
        </div>
        <div class="d-flex flex-row mb-2">
            <h1>Получить список ПО:&nbsp;</h1>
            <button class="btn btn-success mx-1" :disabled="!computer.alive" @click="getAppMetod(machineId);">Получить</button>
        </div>
        <div class="d-flex flex-row mb-2">
            <h1>Обновить ПО:&nbsp;</h1>
            <button class="btn btn-success mx-1" :disabled="!computer.alive" @click="updateMetod(machineId);">Запуск обновления</button>
        </div>
        <div class="d-flex flex-row">
            <h1>Ввести свою команду:&nbsp;</h1>
            <input type="text" size="30" v-model="commandSend">
            <h1>&nbsp;</h1>
            <button class="btn btn-success mx-1" :disabled="!computer.alive" @click="commandMetod(machineId);">Отправить</button>
        </div>
    </div>
</div>
<div v-else class="loading-container d-flex flex-column">
    <h1 class="text-danger text-center mx-1 my-2">Идет обновление ПО</h1>
    <img src="/src/images/loading.gif" alt="Loading..." />
</div>
<div v-if="isOpen" class="modal">
        <div class="modal-content">
            <span class="close fs-1" @click="isOpen = false">&times;</span>
            <pre class="fs-4">{{ this.textResponse }}</pre>
        </div>
        </div>
</template>

<style scoped>
.loading-container {
  align-items: center;
}
.modal {
  display: flex;
  justify-content: center;
  align-items: center;
  position: fixed;
  z-index: 1;
  left: 0;
  top: 0;
  width: 100%;
  height: 100%;
  overflow: auto;
  background-color: rgba(0, 0, 0, 0.4);
}

.modal-content {
  background-color: #fefefe;
  margin: auto;
  padding: 20px;
  border: 1px solid #888;
  width: 80%;
}

.close {
  color: #aaa;
  float: right;
  font-size: 28px;
  font-weight: bold;
}

.close:hover,
.close:focus {
  color: black;
  text-decoration: none;
  cursor: pointer;
}
</style>