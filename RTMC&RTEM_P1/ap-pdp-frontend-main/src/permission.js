import router from './router'
import store from './store'
import { Message } from 'element-ui'
import NProgress from 'nprogress' // 进度条
import 'nprogress/nprogress.css' // 进度条样式
import { getToken } from '@/utils/auth' //  从cookie获取token
import getPageTitle from '@/utils/get-page-title'
import { addPanelLog } from '@/api/system'
import nameMap from './utils/moduleDict'

NProgress.configure({ showSpinner: false }) // NProgress 配置

const getPanel = (to) => {
  if (!to?.path) return false;
  
  if(to.path.includes('/system')){
    return 'system'
  }
  // 映射表，支持扩展
  const found = nameMap.find(item => to.path === item.key);
  return found ? found.name : '';
}

let hasMenu = false

const whiteList = ['/login'] // 没有重定向白名单
router.beforeEach(async (to, from, next) => {
  let panel = getPanel(to)
  if(panel){
    addPanelLog({
      userId: store.getters.userId,
      userName: store.getters.name,
      panel: panel
    })
  }

  if(hasMenu && to.matched[0].path == '*' && to.path == '/equipment/ext'){
    next(`/equipment/mix`);
    return
  }
  
  NProgress.start();
  document.title = getPageTitle(to.meta.title);

  const url = location.href;
  const hasToken = getToken();
  const params = new URLSearchParams(url.split('?')[1] || '');
  const token = params.get('token');
  const refreshToken = params.get('refreshToken');
  const isLoginPage = to.path === '/login';
  const hasRoles = store.getters.roles && store.getters.roles.length > 0;

  // SSO登录拦截
  if (token) {
    if (token === 'empty') {
      Message.error('无此应用权限，请联系管理员！');
      location.href = '/login';
      return;
    }
    try {
      await store.dispatch('user/loginBySSO', token, refreshToken);
    } finally {
      location.href = '/';
    }
    return;
  }

  // 已有token
  if (hasToken) {
    if (isLoginPage) {
      next({ path: '/' });
      NProgress.done();
      return;
    }
    if (hasRoles) {
      next();
      return;
    }
    try {
      const data = await store.dispatch('user/getInfo');
      const accessRoutes = await store.dispatch('permission/generateRoutes', data);
      router.addRoutes(accessRoutes);
      hasMenu = true
      next({ ...to, replace: true });
      return;
    } catch (error) {
      await store.dispatch('user/removeToken');
      Message.error(error || 'Has Error');
      next(`/login?redirect=${to.path}`);
      NProgress.done();
      return;
    }
  }

  // 无token
  if (whiteList.includes(to.path)) {
    next();
    return;
  }

  next(`/login?redirect=${to.path}`);
  NProgress.done();
});

router.afterEach(() => {
  // 结束 进度条
  NProgress.done()
})
