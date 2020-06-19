<template>
  <div class="home">
    <el-container>
      <!-- nav -->
      <el-aside width="auto">
        <NavAside :is_collapse="is_collapse"></NavAside>
      </el-aside>
      <el-container>
        <!-- top -->
        <el-header height="50px">
          <HeaderContainer>
            <template v-slot:fold>
              <i @click="is_collapse = !is_collapse" class="el-icon-s-operation"></i>
            </template>
          </HeaderContainer>
        </el-header>
        <!-- main -->
        <el-main>
          <MainContainer></MainContainer>
        </el-main>
        <!-- footer -->
        <el-footer></el-footer>
      </el-container>
    </el-container>
  </div>
</template>

<script>
import NavAside from "@/views/nav_aside/index.vue";
import MainContainer from "@/views/main_container/index.vue";
import HeaderContainer from "@/views/header_container/index.vue";
export default {
  components: { NavAside, MainContainer, HeaderContainer },
  name: "Home",
  data() {
    return {
      is_collapse: false
    };
  },
  methods: {}
};
</script>
<style lang="scss">
.home {
  height: 100%;
  font-size: 14px;
}
.el-aside,
.el-main,
.el-header {
  height: 100vh;
  padding: 0;
}
</style>
