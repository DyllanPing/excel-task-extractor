/**
 * 注册全局组件和方法
 */
import Vue from 'vue'

import VbwIconSvg from "@/components/vbw-icon-svg/index.vue"
import '@/components/vbw-icon-svg/index'
Vue.component('vbw-icon-svg', VbwIconSvg)

import VbwScaleBox from "@/components/vbw-scale-box/index.vue"
Vue.component('vbw-scale-box', VbwScaleBox)

import VbwDialog from "@/components/vbw-dialog/index.vue"
Vue.component('vbw-dialog', VbwDialog)

import VbwEmpty from "@/components/vbw-empty/index.vue"
Vue.component('vbw-empty', VbwEmpty)

import VbwTag from "@/components/vbw-tag/index.vue"
Vue.component('vbw-tag', VbwTag)

import VbwPagination from "@/components/vbw-pagination/index.vue"
Vue.component('vbw-pagination', VbwPagination)

import VbwBox from "@/components/vbw-box/index.vue"
Vue.component('vbw-box', VbwBox)

import VbwTitle from "@/components/vbw-title/index.vue";
Vue.component('vbw-title', VbwTitle)

import VbwLogo from "@/components/vbw-logo";
Vue.component('vbw-logo', VbwLogo)

import VbwPlayer from "@/components/vbw-player";
Vue.component('vbw-player', VbwPlayer)

import VbwAnnouncementDialog from "@/components/vbw-announcement-dialog";
Vue.component('vbw-announcement-dialog', VbwAnnouncementDialog)

import VbwAnnouncementBar from "@/components/vbw-announcement-bar";
Vue.component('vbw-announcement-bar', VbwAnnouncementBar)

import VbwAnnouncementDetail from "@/components/vbw-announcement-detail";
Vue.component('vbw-announcement-detail', VbwAnnouncementDetail)





