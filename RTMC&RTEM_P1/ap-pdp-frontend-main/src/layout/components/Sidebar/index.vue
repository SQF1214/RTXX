<template>
	<div :class="{ 'has-logo': showLogo }">
		<logo v-if="showLogo" :collapse="isCollapse" />
		<el-scrollbar :class="{ collapseOpen: !isCollapse }" wrap-class="scrollbar-wrapper">
			<el-menu :default-active="activeMenu" :collapse="isCollapse" :background-color="variables.menuBg" :text-color="variables.menuText" :active-text-color="variables.menuActiveText" :collapse-transition="false" mode="vertical">
				<sidebar-item v-for="route in permission_routes" :key="route.path" :item="route" :base-path="route.path" />
			</el-menu>
		</el-scrollbar>
	</div>
</template>

<script>
import { mapGetters } from 'vuex'
import Logo from './Logo'
import SidebarItem from './SidebarItem'
import variables from '@/styles/variables.scss'
export default {
	components: { SidebarItem, Logo },
	data() {
		return {
			routes: [],
		}
	},
	computed: {
		...mapGetters([
			'permission_routes', // 根据用户权限生成的路由表
			'sidebar',
		]),
		activeMenu() {
			const route = this.$route
			const { meta, path } = route
			// 如果设置了路径，则侧边栏将突出显示您设置的路径
			if (meta.activeMenu) {
				return meta.activeMenu
			}
			return path
		},
		showLogo() {
			return this.$store.state.settings.sidebarLogo
		},
		variables() {
			return variables
		},
		isCollapse() {
			return !this.sidebar.opened
		},
	},
	// watch: {
	//   // 监控路由变化，刷新左侧菜单栏
	//   '$route.matched': {
	//     handler(matched) {
	//       const cur_path = this.$route.path // 获取当前路由
	//       let nav_name = ''
	//       for (let i = 0; i < matched.length; i++) {
	//         // 判断要进入的路由是否和路由表里的一致
	//         if (
	//           cur_path === matched[i].path ||
	//           cur_path.match(matched[i].regex)
	//         ) {
	//           nav_name = matched[0].name
	//           // 设置顶部当前导航tab
	//           this.$store.state.leftNavState = nav_name
	//           // 获取左侧菜单
	//           this.GetMenuAside()
	//         }
	//       }
	//     }
	//   },
	//   immediate: true
	// },
	// mounted() {
	//   // 获取左侧菜单
	//   this.GetMenuAside()
	// },
	// methods: {
	//   // 获取左侧菜单(根据用户权限生成的路由表以及顶部当前tab来确定当前的左侧的菜单路由)
	//   GetMenuAside() {
	//     // 根据用户权限生成的路由表
	//     const route = this.permission_routes
	//     // const arr = []
	//     for (let i = 0; i < route.length; i++) {
	//       if (route[i].name === this.$store.state.leftNavState) {
	//         // arr.push(route[i])
	//         this.routes = route[i].children
	//         break
	//       }
	//     }
	//   }
	// }
}
</script>

<style scoped lang="scss">
.collapseOpen {
	::v-deep .el-menu--inline .el-menu-item {
		margin: 0 10px !important;
		border-radius: 6px !important;
		font-weight: 500;
	}

	/deep/ .el-submenu__icon-arrow{
    margin-top: -4px !important;
  }
}
</style>
