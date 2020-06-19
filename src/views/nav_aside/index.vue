<template>
  <div>
    <el-menu
      class="el-menu-vertical-demo"
      :collapse="this.is_collapse"
      :default-active="this.$route.path"
      unique-opened
      router
    >
      <div class="logo">
        <img src="../../assets/logo.png" width="40%" />
      </div>
      <template v-for="item in data_arr">
        <!-- 有子集 -->
        <el-submenu
          v-if="item.children && item.children.lengh != 0 && !item.hidde"
          :index="item.path"
          :key="item.path"
        >
          <!-- 一级菜单 -->
          <template slot="title">
            <i :class="item.meta.icon"></i>
            <span slot="title">{{ item.meta.label }}</span>
          </template>
          <!-- 二级菜单 -->
          <el-menu-item-group v-for="item_children in item.children" :key="item_children.path">
            <el-menu-item v-if="!item_children.hidde" :index="item_children.path">
              <i :class="item_children.meta.icon"></i>
              {{ item_children.meta.label }}
            </el-menu-item>
          </el-menu-item-group>
        </el-submenu>
        <!-- 无子集 -->
        <el-menu-item v-else-if="!item.hidde" :index="item.path" :key="item.path">
          <i :class="item.meta.icon"></i>
          <span slot="title">{{ item.meta.label }}</span>
        </el-menu-item>
      </template>
    </el-menu>
  </div>
</template>

<script>
export default {
  name: "Home",
  props: {
    is_collapse: {
      type: Boolean,
      default: false
    }
  },
  data() {
    return {
      data_arr: []
    };
  },
  methods: {},
  mounted() {
    this.data_arr = this.$router.options.routes[1].children;
  }
};
</script>
<style lang="scss" scoped>
.logo {
  text-align: center;
  padding-top: 20px;
}
</style>
