<template>
    <div class="container mt-4">
        <div>
        <h1 class="text-danger mx-1 my-2">Профиль</h1>
        </div>
	   <form>
            <div class="mx-1 my-2">
                <h1>Логин</h1>
                <input type="text" size="20">
                    <!-- error message -->
                <!-- <div class="input-errors" v-for="(error, index) of v$.form.login.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div> -->
            </div>
            <div class="mx-1 my-2">
                <h1>Почта</h1>
                <input type="text" size="20">
                    <!-- error message -->
                <!-- <div class="input-errors" v-for="(error, index) of v$.form.email.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div> -->
            </div>
            <div class="mx-1 my-2">
                <h1>Пароль</h1>
                <input type="password" size="20">
                    <!-- error message -->
                <!-- <div class="input-errors" v-for="(error, index) of v$.form.password.$errors" :key="index">
                    <div class="error-msg text-danger">{{ error.$message }}</div>
                </div> -->
            </div>
            <div class="mx-1 my-2">
                <h1>Повторите пароль</h1>
                <input type="password" size="20">
                    <!-- error message -->
                <!-- <div class="input-errors" v-if="!passwordsMatch">
                    <div class="error-msg text-danger">Пароли не совпадают</div>
                </div> -->
            </div>
      </form>
    </div>
</template>