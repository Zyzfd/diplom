<template>
    <header>
        <nav class="navbar navbar-dark navbar-expand-lg bg-black">
        <div class="container-fluid">
            <router-link to="/index" class="navbar-brand"><img src="/src/images/logotype.png" alt="name"></router-link>
            <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#navbarNav" aria-controls="navbarNav" aria-expanded="false" aria-label="Переключатель навигации">
            <span class="navbar-toggler-icon"></span>
            </button>
            <div class="collapse navbar-collapse" id="navbarNav">
            <ul class="navbar-nav">
                <li class="nav-item">
                    <router-link to="/index" class="nav-link">Главная</router-link>
                </li>
                <li class="nav-item">
                    <router-link to="/machines" class="nav-link">Компьютеры</router-link>
                </li>
                <li class="nav-item">
                    <router-link to="/stats-time" class="nav-link">Статистика по времени</router-link>
                </li>
                <li class="nav-item">
                    <router-link to="/stats-reg" class="nav-link">Статистика по регистрации</router-link>
                </li>
                <li class="nav-item">
                    <router-link to="/profile" class="nav-link">Профиль</router-link>
                </li>
                <li class="nav-item">
                    <router-link to="/login" class="nav-link">Выход</router-link>
                </li>
            </ul>
            </div>
        </div>
        </nav>
    </header>
</template>

<style scoped>
    header{
      font-size: 28px;  
    }
</style>