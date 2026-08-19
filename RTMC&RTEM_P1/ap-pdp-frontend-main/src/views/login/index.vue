<template>
  <div class="login-container" :style="{ background: 'url(' + bg + ')' }">
    <div class="lang-change">
      <langChange />
    </div>
    <el-form
      ref="loginForm"
      :model="loginForm"
      :rules="rules"
      class="login-form"
      auto-complete="on"
      label-position="left"
    >
      <div class="title-container">
        <h3 class="title">{{ $t('login.title') }}</h3>
      </div>

      <el-form-item prop="username" v-if="currentType === 'account'">
        <span class="svg-container">
          <svg-icon icon-class="user" />
        </span>
        <el-input
          ref="username"
          v-model="loginForm.username"
          :placeholder="$t('login.username')"
          name="username"
          type="text"
          auto-complete="on"
        />
      </el-form-item>

      <el-form-item prop="password" v-if="currentType === 'account'">
        <span class="svg-container">
          <svg-icon icon-class="password" />
        </span>
        <el-input
          :key="pdType"
          ref="password"
          v-model="loginForm.password"
          :type="pdType=='pd'?'password':'text'"
          :placeholder="$t('login.pwd')"
          name="password"
          auto-complete="on"
          @keyup.enter.native="handleLogin"
        />
        <span class="show-pwd" @click="showPwd">
          <svg-icon
            :icon-class="pdType === 'pd' ? 'eye' : 'eye-open'"
          />
        </span>
      </el-form-item>
      <el-button
        :loading="loading"
        type="primary"
        style="width:100%;margin-top:20px"
        @click.native.prevent="handleLogin"
      >{{ currentType === 'goodyear' ? '企业账号登录' : '登录'}}</el-button>
      <el-button
        class="sign-in"
        type="text"
        style="color: #FFFFFF;"
        @click.native.prevent="handleChange"
      >{{currentType === 'goodyear' ? '账号密码登录' : '企业账号登录'}}</el-button>
    </el-form>
  </div>
</template>

<script>
import langChange from '@/components/Language'
export default {
  name: 'Login',
  components: { langChange },
  data() {
    return {
      loginForm: {
        username: '',
        password: ''
      },

      loading: false,
      pdType: 'pd',
      redirect: undefined,
      bg: require('@/assets/imgs/bg.png'),
      checked: true,
      currentType: 'goodyear'
    }
  },

  computed: {
    // js中不会实时刷新，需要放在computed中
    rules() {
      const rules = {
        username: [
          { required: true, trigger: 'blur', message: this.$t('login.nouser') }
        ],
        password: [{ required: true, trigger: 'blur', message: this.$t('login.nopwd') }]
      }
      this.$nextTick(() => {
        this.$refs['loginForm'].resetFields()
      })

      return rules
    }
  },

  watch: {
    $route: {
      handler: function(route) {
        this.redirect = route.query && route.query.redirect
      },
      immediate: true
    }
  },

  methods: {
    showPwd() {
      if (this.pdType === 'pd') {
        this.pdType = ''
      } else {
        this.pdType = 'pd'
      }
      this.$nextTick(() => {
        this.$refs.password.focus()
      })
    },
    handleLogin() {
      if(this.currentType === 'goodyear'){
        this.loading = true
        const path = window.location.href
        const url = path.split('#')[0]
        window.location.href = url + 'iot-api/api/saml/ssoLogin'
      }else{
        this.$refs.loginForm.validate(valid => {
          if (valid) {
            this.loading = true
            const params = {
              username: this.loginForm.username,
              password: this.$md5(this.loginForm.password)
            }
            this.$store
              .dispatch('user/login', params)
              .then(() => {
                this.$router.push({ path: this.redirect || '/' })
                this.loading = false
              })
              .catch(() => {
                this.loading = false
              })
          } else {
            return false
          }
        })
      }
    },

    handleChange(){
      this.currentType === 'goodyear'? this.currentType='account' : this.currentType='goodyear'
    }
  }
}
</script>

<style lang="scss">
/* 修复input 背景不协调 和光标变色 */
$bg: #374351;
$light_gray: #fff;
$cursor: #fff;

@supports (-webkit-mask: none) and (not (cater-color: $cursor)) {
  .login-container .el-input input {
    color: $cursor;
  }
}

/* reset element-ui css */
.login-container {
  height: 100%;
  width: 100%;
  min-width: 1200px;
  min-height: 600px !important;
  background-repeat: no-repeat !important;
  background-size: 100% 100% !important;
  overflow: hidden;
  .lang-change{
    position: absolute;
    right: 20px;
    top:20px;
  }
  .el-form-item__content {
    line-height: normal;
  }
  .el-input {
    display: inline-block;
    height: 40px;
    width: 85%;

    input {
      background: transparent;
      border: 0px;
      -webkit-appearance: none;
      border-radius: 0px;
      padding: 12px 5px 12px 15px;
      color: $light_gray;
      height: 40px;
      caret-color: $cursor;

      &:-webkit-autofill {
        box-shadow: 0 0 0px 1000px $bg inset !important;
        -webkit-text-fill-color: $cursor !important;
      }
    }
  }

  .el-form-item {
    border: 1px solid rgba(255, 255, 255, 0.1);
    background: rgba(0, 0, 0, 0.1);
    border-radius: 5px;
    color: #454545;
  }
}
</style>

<style lang="scss" scoped>
$bg: #2d3a4b;
$dark_gray: #889aa4;
$light_gray: #eee;

.login-container {
  .login-form {
    width: 480px;
    max-width: 100%;
    padding: 35px 50px;
    position: relative;
    margin: 0 auto;
    top: 50%;
    margin-top: -165px;
    overflow: hidden;
    background: rgba(217, 220, 223, 0.1);
    border-radius: 8px;
  }

  .svg-container {
    padding: 0 5px 0 15px;
    color: $dark_gray;
    vertical-align: middle;
    width: 30px;
    display: inline-block;
  }

  .title-container {
    position: relative;

    .title {
      font-size: 26px;
      color: $light_gray;
      margin: 0px auto 40px auto;
      text-align: center;
      font-weight: bold;
    }
  }

  .show-pwd {
    position: absolute;
    right: 10px;
    top: 12px;
    font-size: 16px;
    color: $dark_gray;
    cursor: pointer;
    user-select: none;
  }
  .tips {
    display: flex;
    justify-content: space-between;
    margin: 0px;
    padding: 0px;
    color: #ffffff;
    font-size: 14px;
    line-height: 19px;
    margin-bottom: 15px;
  }
  .sign-in{
    font-size: 12px;
    margin: 0;
  }
}
</style>
