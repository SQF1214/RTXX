<template>
	<el-dropdown @command="setLanguage">
		<span class="el-dropdown-link">
			{{ $t('lanChange') }}<i class="el-icon-arrow-down el-icon--right" />
		</span>
		<el-dropdown-menu slot="dropdown">
			<el-dropdown-item :disabled="lan=='zh'" command="zh">中文(CN)</el-dropdown-item>
			<el-dropdown-item :disabled="lan=='en'" command="en">English(EN)</el-dropdown-item>
		</el-dropdown-menu>
	</el-dropdown>
</template>

<script>
import ElementLocale from 'element-ui/lib/locale'
export default {
	name: 'LangChange',
	props: {
		height: {
			type: String,
			default: '100px',
		},
	},
	data() {
		return {}
	},
	computed: {
		lan() {
			return this.$store.getters.lan
		},
	},
	methods: {
		setLanguage(lang) {
			this.$i18n.locale = lang
			ElementLocale.i18n((key, value) => this.$i18n.t(key, value))
			this.$store.dispatch('language/changeLanguage', lang)
			if (lang === 'zh') {
				window.localStorage.setItem('lang', 'zh-cn')
			} else {
				window.localStorage.setItem('lang', lang)
			}
			window.location.reload()
		},
	},
}
</script>

<style lang="scss" scoped>
.el-dropdown-link {
	cursor: pointer;
	color: #409eff;
	margin-right: 10px;
}
.el-icon-arrow-down {
	font-size: 12px;
}
</style>
