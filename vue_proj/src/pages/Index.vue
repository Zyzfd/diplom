<script>
export default {
    beforeCreate() {
        if (localStorage.getItem("code") == null) {
            this.$router.push("/login");
        }
    },
}
</script>
<template>
    <section class="first_page">
        <div class = "row">
            <div class="col-8">
                <p>Данное приложение разработано для удаленного администрирования компьютеров под операционной системой Linux.</p>
                <p>Оно содержит следующие разделы:</p>
                <ul>
                    <li>Компьютеры - предоставляет список устройств с которыми вы можете работать</li>
                    <li>Разделы статистики:
                        <ul>
                            <li>Статистика по времени жизни</li>
                            <li>Статистика по регистрации</li>
                        </ul>
                    </li>
                    <li>Профиль - для управления своими данными</li>
                </ul>
                <p>Нашими приоритетами являются удобство работы и безопасность пользователей.</p>
            </div>
            <div class="col-4">
                <img src="/src/images/SA.png" alt="SA" width="100%">
            </div>
        </div>
    </section>
</template>
<style scoped>
  .first_page {
    font-size: 36px;
  }
</style>
