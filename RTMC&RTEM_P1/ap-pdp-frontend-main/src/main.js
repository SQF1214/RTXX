import '../lang/index'
import Vue from 'vue'
import Cookies from 'js-cookie'
import 'normalize.css/normalize.css'
import ElementUI from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
import directive from './utils/plugins'
import { formatDate } from '@/utils'

import '@/styles/index.scss' 
import '@/styles/fonts.scss'
import App from './App'
import store from './store'
import router from './router'
import * as echarts from 'echarts'
import md5 from 'js-md5'
import axios from 'axios'
import $eventbus from './utils/eventBus'
import permission from './directive/permission'
Vue.use(permission)

Vue.prototype.$eventBus = $eventbus
Vue.prototype.$md5 = md5
Vue.prototype.$formatDate = formatDate
import '@/icons' // icon
import '@/permission' // 权限控制

// 国际化
import enLocale from 'element-ui/lib/locale/lang/en'
import zhLocale from 'element-ui/lib/locale/lang/zh-CN'
import ElementLocale from 'element-ui/lib/locale'
const diyZh = require('./VueI18n/lan_zh.json')
const diyEn = require('./VueI18n/lan_en.json')
const messages = {
  en: {
    ...diyEn,
    ...enLocale
  },
  zh: {
    ...diyZh,
    ...zhLocale
  }
}

import VueI18n from 'vue-i18n'
Vue.use(VueI18n) // 通过插件的形式挂载，通过全局方法 Vue.use() 使用插件
const i18n = new VueI18n({
  locale: Cookies.get('language') || 'zh', // 语言标识 //this.$i18n.locale // 通过切换locale的值来实现语言切换
  messages
})
ElementLocale.i18n((key, value) => i18n.t(key, value))
store.dispatch('language/changeLanguage', Cookies.get('language') || 'zh')
window.localStorage.setItem('lang', Cookies.get('language') === 'en' ? 'en' : 'zh-en')

// 设置 ElementUI lang to EN
// Vue.use(ElementUI, { locale })
// 如果想要中文版 element-ui，按如下方式声明
Vue.use(ElementUI, { size: 'small' })
Vue.use(directive)

Vue.config.productionTip = false
Vue.prototype.$echarts = echarts
Vue.prototype.axios = axios
new Vue({
  el: '#app',
  router,
  store,
  render: h => h(App),
  i18n
})
