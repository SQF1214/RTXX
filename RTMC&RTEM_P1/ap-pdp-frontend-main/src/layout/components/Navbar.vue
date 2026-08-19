<template>
	<div class="navbar">
		<div class="alarm-scroll" v-if="warn">
			<div class="alarm-content">
				<div class="alarm-marquee">
					<span>我们目前正在经历一个意外的数据延迟。我们的团队正在积极研究解决方案。谢谢您的耐心等待。</span>
				</div>
			</div>
		</div>

		<hamburger :is-active="sidebar.opened" @toggleClick="toggleSideBar" class="hamburger-container" />
		<breadcrumb id="breadcrumb-container" class="breadcrumb-container" />
		<div class="right-menu">
			<LangChange />
			<el-dropdown class="avatar-container" trigger="click">
				<div class="avatar-wrapper">
					{{ name }}
					<i class="el-icon-caret-bottom" />
				</div>
				<el-dropdown-menu slot="dropdown" class="user-dropdown">
					<el-dropdown-item @click.native="changePwd">
						<span style="display: block">修改密码</span>
					</el-dropdown-item>
					<el-dropdown-item @click.native="logout">
						<span style="display: block">{{ $t('navbar.logout') }}</span>
					</el-dropdown-item>
				</el-dropdown-menu>
			</el-dropdown>
		</div>
	</div>
</template>

<script>
import { mapGetters } from 'vuex'
import Hamburger from '@/components/Hamburger'
import Breadcrumb from '@/components/Breadcrumb'
import LangChange from '@/components/Language'
import { isInterrupted } from '@/api/alert/currentAlert'

export default {
	components: {
		Hamburger,
		Breadcrumb,
		LangChange,
	},
	data() {
		return {
			warnIcon: require('@/assets/imgs/warn.png'),
			loading: false,
			navData: [],
			companyName: '',
			nickname: '',
			defaultActiveIndex: '/',
			homeMenu: false,
			messageCount: 5,
			warn: false,
		}
	},
	computed: {
		...mapGetters([
			'addRoutes', // 根据用户权限生成的路由表
			'leftNavState',
			'sidebar',
			'avatar',
			'name',
		]),
	},

	mounted() {
		this.hasWarn()
		this.timer = setInterval(() => {
		  this.hasWarn()
		}, 10000)
	},

	beforeDestroy() {
		clearInterval(this.timer)
	},

	methods: {

		hasWarn(){
			isInterrupted().then(res => {
			  this.warn = res.data
			})
		},

		toggleSideBar() {
			this.$store.dispatch('app/toggleSideBar')
		},

		handleSelect(index) {
			this.defaultActiveIndex = index
		},

		changePwd() {
			this.$eventBus.$emit('changePwd')
		},

		async logout() {
			await this.$store.dispatch('user/logout')
			this.$router.push(`/login`)
		},
	},
}
</script>

<style lang="scss" scoped>
.user-dropdown {
	top: 42px !important;
}
.navbar {
	height: 50px;
	min-width: 1024px;
	overflow: hidden;
	position: relative;
	background: #fff;
	box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
	.alarm-scroll{
		position: absolute;
		left:25vw;
		top: 0;
		width: 30vw;
		font-weight: 800;
		font-size: 16px;
		line-height: 50px;
		color: #c6060d;
		font-family: "Barlow-Medium", Arial, Helvetica, sans-serif;
	
		.alarm-content{
			z-index: 1;
			.alarm-marquee {
				width: 100%;
				overflow: hidden;
				white-space: nowrap;
				box-sizing: border-box;
				span {
					display: inline-block;
					position: relative;
					padding-left: 22px;
					animation: marquee 12s linear infinite;
					&::before{
						content: " ";
						position: absolute;
						background-image: url('~@/assets/imgs/warn.png');
						background-size: 100% 100%;
						left: 0;
						top: 16px;
						width: 18px;
						height: 18px;
					}
				}
			}

			@keyframes marquee {
				0% {
					transform: translateX(100%);
				}
				100% {
					transform: translateX(-100%);
				}
			}
		}
	}
	.file_font {
		margin-right: 10px;
		color: #c6060d;
		span {
			color: #909399;
			font-size: 14px;
			margin-right: 5px;
		}
	}
	.el-menu-header {
		display: inline-block;
		position: static;
		.el-menu-item {
			height: 50px;
			line-height: 50px;
			margin: 0 10px;
			border-radius: 6px;
		}
	}

	.hamburger-container {
		line-height: 46px;
		height: 100%;
		float: left;
		cursor: pointer;
		transition: background 0.3s;
		-webkit-tap-highlight-color: transparent;

		&:hover {
			background: rgba(0, 0, 0, 0.025);
		}
	}

	.breadcrumb-container {
		float: left;
	}

	.right-menu {
		float: right;
		height: 100%;
		line-height: 50px;

		&:focus {
			outline: none;
		}

		.right-menu-item {
			display: inline-block;
			padding: 0 8px;
			height: 100%;
			font-size: 18px;
			color: #5a5e66;
			vertical-align: text-bottom;

			&.hover-effect {
				cursor: pointer;
				transition: background 0.3s;

				&:hover {
					background: rgba(0, 0, 0, 0.025);
				}
			}
		}

		.avatar-container {
			margin-right: 30px;

			.avatar-wrapper {
				position: relative;

				.user-avatar {
					cursor: pointer;
					width: 40px;
					height: 40px;
					border-radius: 10px;
				}

				.el-icon-caret-bottom {
					cursor: pointer;
					position: absolute;
					right: -20px;
					top: 20px;
					font-size: 12px;
				}
			}
		}
	}
}
</style>
