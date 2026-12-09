<template>
  <count-to
    :startVal="0"
    :endVal="parseInt(count)"
    :duration="2000"
  />
</template>
<script>
import CountTo from 'vue-count-to';
export default {
  name: "CompCountTo",
  components:{
    CountTo
  },
  props:{
    //数量
    count:{
      type: [Number, String],
      default: 0
    }
  }
}
</script>
