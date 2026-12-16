<template>
    <div class="monitor-videolist-select">
        <div :class="['select-option', storageType === 'cloud' ? 'select' : '']" @click="changeType('cloud')">
            <span class="iconfont icon-cloud"></span>
            云端录像
        </div>
        <div :class="['select-option', storageType === 'local' ? 'select' : '']" @click="changeType('local')" >
            <span class="iconfont icon-baocun"></span>
            本地录像
        </div>
        <div :class="['select-bar', storageType]" >
        </div>
    </div>
</template>
<script>
export default {
    name: "MonitorVideolistSelect",
    props: {
        storageType: {    // 云存  ‘cloud’ 本地 ‘local’
            type: String,
            default: "cloud",
        },
    },
    methods:{
        changeType(type){
            this.$emit('changeType', type);
        }

    }
}
</script>
<style scoped lang="scss">
.monitor-videolist-select {
    position: relative;
    display: flex;
    height: 40px;
    width: 240px;
    margin: 10px 0;
    border-radius: 20px;
    background-color: #00000011;
    .select-option{
        position: relative;
        z-index: 2;
        width: 120px;
        height: 100%;
        display: flex;
        align-items: center;
        justify-content: center;
        gap: 4px;
        font-size: 18px;
        color: #000000a6;
        transition: color 0.3s ease-in-out;
        &.select{
            color: #fff;
        }

    }
    .select-bar{
        position: absolute;
        top: 0;
        width: 120px;
        height: 100%;
        border-radius: 20px;
        background-color: #2D68F6;
        z-index: 1;
        transition: left 0.3s ease-in-out;
        &.cloud{
            left: 0;
        }
        &.local{
            left: 120px;
        }
    }
    
}
</style>
