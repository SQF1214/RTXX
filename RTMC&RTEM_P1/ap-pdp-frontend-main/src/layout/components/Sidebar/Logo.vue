<template>
	<div :class="{ collapse: collapse }" class="sidebar-logo-container">
		<transition name="sidebarLogoFade">
			<router-link key="collapse" v-if="collapse" class="sidebar-logo-link" to="/">
				<img v-if="miniLogo" :src="miniLogo" class="sidebar-min-logo" alt="logo">
			</router-link>
			<router-link key="expand" v-else class="sidebar-logo-link" to="/">
				<img v-if="logo" :src="logo" class="sidebar-logo" alt="logo">
			</router-link>
		</transition>
	</div>
</template>

<script>
export default {
	name: 'SidebarLogo',
	props: {
		collapse: {
			type: Boolean,
			required: true,
		},
	},
	data() {
		return {
			title: '普兰店数智工厂',
			logo: require('@/assets/imgs/logo.png'),
			miniLogo: require('@/assets/imgs/goodyear.png')
		}
	},
}
</script>

<style lang="scss" scoped>
.sidebarLogoFade-enter-active {
	transition: opacity 1.5s;
}

.sidebarLogoFade-enter,
.sidebarLogoFade-leave-to {
	opacity: 0;
}

.sidebar-logo-container {
	position: relative;
	width: 100%;
	height: 50px;
	line-height: 50px;
	background: #fff;
	text-align: center;
	overflow: hidden;

	& .sidebar-logo-link {
		height: 100%;
		width: 100%;

		& .sidebar-logo {
			height: 20px;
			vertical-align: middle;
			margin-right: 6px;
		}

		& .sidebar-min-logo {
			height: 30px;
			vertical-align: middle;
			margin-right: 6px;
		}

		& .sidebar-title {
			display: inline-block;
			margin: 0;
			color: #fff;
			font-weight: 600;
			line-height: 50px;
			font-size: 14px;
			font-family: Avenir, Helvetica Neue, Arial, Helvetica, sans-serif;
			vertical-align: middle;
		}
	}

	&.collapse {
		.sidebar-logo {
			margin-right: 0px;
		}
	}
}
</style>
