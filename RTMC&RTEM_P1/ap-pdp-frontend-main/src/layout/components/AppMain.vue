<template>
	<section class="app-main">
		<keep-alive>
			<router-view v-if="$route.name == 'currentAlert' || $route.name == 'historyAlert' || $route.name == 'FaultSnapshot'" :key="key" />
		</keep-alive>
		<router-view v-if="$route.name != 'currentAlert' && $route.name != 'historyAlert' && $route.name != 'FaultSnapshot'" :key="key" />
		<el-dialog :visible.sync="dialogVisible" title="修改密码" width="600px">
			<el-form ref="formData" :model="formData" :rules="rules" label-width="100px">
				<el-form-item label="设置新密码" prop="password">
					<el-input v-model.trim="formData.password" type="password" placeholder="请输入新密码" />
				</el-form-item>
				<el-form-item label="重复新密码" prop="checkPassword">
					<el-input v-model.trim="formData.checkPassword" type="password" placeholder="请重复新密码" />
				</el-form-item>
			</el-form>
			<span slot="footer" class="dialog-footer">
				<el-button @click="dialogVisible = false">取 消</el-button>
				<el-button v-repeatClick @click="confirmChange('formData')" type="primary">确 定</el-button>
			</span>
		</el-dialog>
	</section>
</template>

<script>
import { changePassword } from '@/api/system'
export default {
	name: 'AppMain',
	data() {
		const validatePass = (rule, value, callback) => {
			if (value === '') {
				callback(new Error('请输入确认密码'))
			} else if (value !== this.formData.password) {
				callback(new Error('两次输入密码不一致'))
			} else {
				callback()
			}
		}
		return {
			dialogVisible: false,
			formData: {
				password: '',
				checkPassword: '',
			},
			rules: {
				password: [
					{ required: true, message: '请输入新密码', trigger: 'blur' },
					{
						// 插入正则验证：大小写、数字、至少8位、不常用字符
						pattern:
							/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[$@#!%^*?&+-])[A-Za-z\d$@#!%^*?&+-]{8,}/,
						message: '密码应当至少8位且含有数字、大小写字母及特殊字符',
					},
				],
				checkPassword: [{ validator: validatePass, trigger: 'blur' }],
			},
		}
	},

	computed: {
		key() {
			return this.$route.path
		},
	},

	mounted() {
		this.$eventBus.$on('changePwd', () => {
			this.dialogVisible = true
		})
		console.log('appmain', this.$route.meta.title)
	},

	methods: {
		confirmChange(formName) {
			this.$refs[formName].validate(async (valid) => {
				if (valid) {
					const userId = this.$store.state.user.userId
					changePassword({
						userId: userId,
						password: this.$md5(this.formData.password),
					}).then((res) => {
						this.dialogVisible = false
						this.$message.success('密码修改成功')
						this.logout()
					})
				} else {
					return false
				}
			})
		},

		async logout() {
			await this.$store.dispatch('user/logout')
			this.$router.push(`/login`)
		},
	},
}
</script>

<style scoped>
.app-main {
	min-height: 100vh;
	min-width: 1096px;
	width: 100%;
	position: relative;
	overflow: auto;
	background: #f1f8ff;
	padding-left: 20px;
	padding-right: 20px;
}
.fixed-header + .app-main {
	padding-top: 70px;
}
</style>

<style lang="scss">
// fix css style bug in open el-dialog
.el-popup-parent--hidden {
	.fixed-header {
		padding-right: 15px;
	}
}
</style>
