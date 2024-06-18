<script>
export default {
    data(){
        return{
            email: "mail@mail.ru",
        }
    },
    methods: {
        toRegistration(){
            this.$router.push("/registration");
        },
        sendEmail() {
            event.preventDefault();
            Email.send({
                Host: "smtp.gmail.com",
                Username: "labwork7turner@gmail.com",
                Password: "passlab_7",
                To: 'tyurner02@gmail.com',
                From: "labwork7turner@gmail.com",
                Subject: "Sending Email using javascript",
                Body: "Well that was easy!!",
            })
                .then(function (message) {
                    alert("mail sent successfully")
                });
        }
    }
}
</script>

<template>
    <div class="container mt-4">
        <div>
        <h1 class="text-danger mx-1 my-2">Вход</h1>
        </div>
	   <form>
            <div class="mx-1 my-2">
                <h1>Логин</h1>
                <input type="text" size="20">
            </div>
            <div class="mx-1 my-2">
                <h1>Пароль</h1>
                <input type="text" size="20">
            </div>
            <div class="d-flex justify-content-between mx-1 my-3">
                <button class="btn btn-secondary mx-1" @click="toRegistration()">Регистрация</button>
                <button class="btn btn-success mx-1" @click="sendEmail($event)">Получить код</button>
            </div>
      </form>
    </div>
</template>

<style scoped>
    input[type="text"] {
        font-size: 32px;
        padding: 0 10px;
    }
    .container {
            display: flex;
            flex-direction: column;
            justify-content: center;
            align-items: center;
    }
</style>