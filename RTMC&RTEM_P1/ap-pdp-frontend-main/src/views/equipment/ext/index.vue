<template>
  <div class="map-container">
    <el-card>
      <div class="top-card">
        <el-form ref="form" :inline="true">
         <img :src="isFullscreen?disfull:full" @click="toggleFullScreen" alt="icon">
          <el-form-item label="设备">
            <el-select v-model="currentExt" placeholder="请选择">
              <el-option v-for="(item, index) in equipmentNameOptions" :key="index" :label="item.value" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <div class="autoRefresh" v-if="stopPermission" >
              <el-tooltip class="item" effect="dark" content="开启停机维护，将停用报警策略" placement="right">
                <div class="label">停机维护</div>
              </el-tooltip>
              <el-switch v-model="form.status" active-color="#004EA8" inactive-color="#999999" @change="changeRtmc">
            </el-switch>
            </div>
          </el-form-item>
        </el-form>

        <div class="right-team">
          <span v-if="currentWorkTeam.teamName">{{ `${currentWorkTeam.teamName}(${currentAdmin?.userName ? currentAdmin.userName.split('@')[0] : '无班组长'}) ` }}</span>
          <el-button type="text"  size="mini"></el-button>
          <el-dropdown trigger="click" v-if="workTeamList.length > 0">
            <div class="avatar-wrapper" style="color: #ec920b;">
              切换班组
              <i class="el-icon-caret-bottom" />
            </div>
            <el-dropdown-menu slot="dropdown" class="team-dropdown">
              <el-dropdown-item v-for="(item, index) in workTeamList" :key="index" @click.native="changeTeam(item.id)">
                <span :class="{'active': item.id == currentWorkTeam.id}" style="display: block">{{ item.teamName }}</span>
              </el-dropdown-item>
            </el-dropdown-menu>
          </el-dropdown>
        </div>
      </div>
    </el-card>
    <!-- 动态组件容器 -->
    <div class="component-container">
      <DeviceView />
    </div>
    <el-dialog
      :visible.sync="workDialogVisible"
      width="500px"
      center
      :show-close="false"
      :close-on-click-modal="false"
      class="alert-dialog serious-dialog"
    >
      <div class="alert-dialog-content">
        设备停机维护中!!! 
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button type="primary" @click="workDialogVisible = false"
          >确 定</el-button>
      </span>
    </el-dialog>
  </div>
</template>
<script>
import DeviceView from './components/DeviceView.vue'
import { getCondition } from '@/api/alert/currentAlert'
import dictMap from '@/assets/lang/dict.js'
import { changeWorkTeam, getCurrentWorkTeam, getWorkTeamPage } from '@/api/system'
import { getAlarmControl, updateAlarmControl} from '@/api/equipment'
import { mapGetters } from 'vuex'
export default {
  components: {
    DeviceView
  },
  data() {
    return {
      interval: null,
      workDialogVisible: false,
      isFullscreen: false,
      disfull: require('@/assets/imgs/disfull.png'),
      full: require('@/assets/imgs/full.png'),
      currentWorkTeam: {
        userName: '',
        teamName: ''
      },
      currentAdmin: {
        userName: ''
      },
      currentExt: null,
      workTeamList: [],
      equipmentNameOptions: [],
      stopPermission: true,
      form: {
        equipmentName: null,
        status: false,
        id: null
      }
    }
  },

  computed: {
    ...mapGetters(['lan', 'roleList'])
  },

  created(){
    this.getExt()
    this.initWorkTeam()
  },

  mounted() {
    this.hasPermission()
  },

  beforeDestroy() {
    if (this.interval) {
      clearInterval(this.interval)
    }
  },

  methods: {

    // 全屏切换
     toggleFullScreen() {
      this.isFullscreen = !this.isFullscreen
      if (!document.fullscreenElement) {
        document.documentElement.requestFullscreen().catch(err => {
          this.$message.waring(`切换全屏失败: ${err.message}`);
        });
      } else {
        if (document.exitFullscreen) {
          document.exitFullscreen().catch(err => {
            this.$message.waring(`退出全屏失败: ${err.message}`);
          });
        }
      }
    },

    // 判断用户是否有停机权限
    hasPermission(){
      if (this.roleList && this.roleList.length > 0) {
        let per = false
        this.roleList.forEach(role => {
          if (!role.name.includes('sho')){
              per = true
          }
        });
        this.stopPermission = per
      }
    },

    changeRtmc(){
      const text = this.form.status ? '开启' : '关闭'
      const text1 = this.form.status ? '停用' : '启用'
      this.$confirm(`${text}停机维护，将${text1}报警策略，是否继续？`, '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => { 
        updateAlarmControl({
          id: this.form?.id,
          status: this.form?.status,
          equipmentName: this.currentExt
        })
          .then(res => {
            this.$message.success('操作成功')
          })
          .catch(err => {
            console.log(err)
        })
      }).catch(() => {
        this.form.status = !this.form.status
      });
    },

    getExt(val) {
			getCondition({
				sign: 'EQUIPMENT',
				area: 'EXT',
			}).then(async (res) => {
				this.equipmentNameOptions = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item,
					}
				})
        if(this.equipmentNameOptions.length > 0){
          this.currentExt = this.equipmentNameOptions[0].id
          this.getAlertControl()
        }
			})
		},

    getAlertControl(){
      getAlarmControl({
        equipmentName: this.currentExt
      })
        .then(res => {
          if(res.data){
            this.form = res.data
            if(this.form.status){
              this.workDialogVisible = true
              this.startInterval()
            }else{
              if(this.interval){
                clearInterval(this.interval)
              }
            }
          }
        })
        .catch(err => {
          console.log(err)
        })
    },

    startInterval(){
      this.interval = setInterval(()=>{
        this.getAlertControl()
      }, 60000)
    },

    changeTeam(id){

      const teamName = this.workTeamList.find(item=>item.id === id)?.teamName || ''
      changeWorkTeam({
        oldTeamName: this.currentWorkTeam.teamName
      },{
        id: id,
        teamName: teamName
      })
        .then(res => {
          this.$message.success('已切换班组')
          this.initWorkTeam()
        })
        .catch(err => {
          console.log(err)
        })
    },

      // 初始化班组信息
    initWorkTeam(){
      const datas = {
        current: this.currentPage,
        size: this.pageSize
      }
      this.loading = true
      Promise.all([getWorkTeamPage({current: 1, size: -1}), getCurrentWorkTeam()])
        .then(([one, two]) => {
          this.workTeamList = one.data.records
          if(two?.data?.team){
            this.currentWorkTeam = two.data.team
            this.currentAdmin = two.data.adminUser
          }
        })
        .catch(err => {
          console.log(err)
        })
    },
  },
}
</script>

<style lang="scss" scoped>
::v-deep .el-card__body {
  padding: 5px 20px;
}
.map-container {
  height: calc(100vh - 90px);
  display: flex;
  flex-direction: column;
  .top-card{
    display: flex;
    align-items: center;
    justify-content: space-between;
    img{
      width: 20px;
      height: 20px;
      margin: 6px;
    }
    .right-team{
      color: #004ea8;
      font-weight: 800;
      min-width: 150px;
    }
  }
}

.component-container {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.el-form-item--mini.el-form-item,
.el-form-item--small.el-form-item {
  margin-bottom: 0;
}

.team-dropdown{
  min-width: 100px;
  .active{
    color: #ec920b;
  }
}
.autoRefresh {
  display: flex;
  align-items: center;
  .label {
    margin: 0 10px;
  }
}

.alert-dialog-content {
  font-size: 22px;
  font-family: 'Barlow-Medium', Arial, Helvetica, sans-serif;
  line-height: 30px;
  color: #333333;
  text-align: center;
  margin-top: 30px;
}
 /deep/ .serious-dialog{
  .el-dialog {
    background: linear-gradient(to bottom, #e4e878,#FFE8E6);
  }
}
</style>
