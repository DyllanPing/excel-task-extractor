<!--
 - @author likj36
 - @time 2024/8/27
 - @description 用户协议
-->
<template>
  <LoginWeb
    :url="agreementUrl"
    title="用户协议"
  />
</template>

<script>
import LoginWeb from "@/pages/login/components/login-web";
import { agreementUrl } from "@/config";
export default {
  name: "Agreement",
  components: {
    LoginWeb,
  },
  data() {
    return {
      agreementUrl: `${agreementUrl}?app=${new Date().getTime()}`,
    };
  },
};
</script>
