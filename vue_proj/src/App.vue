<script>
  import Header from './components/Header.vue';
  import Footer from './components/Footer.vue';
  export default {
    components: {
      Header,
      Footer
    }
  }
</script>

<template>
  <Header></Header>
  <div class="container-fluid">
    <router-view></router-view>
  </div>
  <div class = "mock"></div>
  <Footer></Footer>
</template>

<style>
  body {
    background: fixed;
    background-color: lightblue !important;
    min-height: 100vh;
    position: relative;
  }
  .mock {
    width: 100%;
    height: 120px;
  }
</style>