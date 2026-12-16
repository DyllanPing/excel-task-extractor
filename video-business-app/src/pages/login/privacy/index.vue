<!--
 - @author likj36
 - @time 2024/8/27
 - @description 隐私政策
-->
<template>
  <LoginWeb
    :url="privacyUrl"
    title="隐私政策"
  />
</template>

<script>
import LoginWeb from "@/pages/login/components/login-web";
import { privacyUrl } from "@/config";
export default {
  name: "Privacy",
  components: {
    LoginWeb,
  },
  data() {
    return {
      privacyUrl: `${privacyUrl}?app=${new Date().getTime()}`,
    };
  },
};
</script>
