<template>
  <div class="map-container">
    <el-card>
      <el-form ref="form" :model="form" :inline="true">
        <img :src="isFullscreen?disfull:full" @click="toggleFullScreen" alt="icon">
        <el-form-item label="设备">
          <el-select v-model="currentMix" placeholder="请选择">
            <el-option v-for="(item, index) in equipmentNameOptions" :key="index" :label="item.value" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <div class="autoRefresh" v-if="stopPermission" >
            <el-tooltip class="item" effect="dark" content="开启停机维护，将停用报警策略" placement="right">
              <div class="label">停机维护</div>
            </el-tooltip>
            <el-switch v-model="form.status" active-color="#004EA8" inactive-color="#999999" @change="changeRTEM">
          </el-switch>
          </div>
        </el-form-item>
      </el-form>
    </el-card>
    <div class="component-container">
      <EnergyView />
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
import EnergyView from './components/EnergyView.vue'
import { getCondition } from '@/api/alert/currentAlert'
import dictMap from '@/assets/lang/dict.js'
import { getAlarmControl, updateAlarmControl} from '@/api/equipment'
import { mapGetters } from 'vuex'

export default {
  components: {
    EnergyView,
  },
  data() {
    return {
      interval: null,
      workDialogVisible: false,
      form: {
        status: false,
        equipmentName: null,
        id: null
      },
      currentMix: null,
      equipmentNameOptions: [],
      stopPermission: false,
      isFullscreen: false,
      disfull: require('@/assets/imgs/disfull.png'),
      full: require('@/assets/imgs/full.png'),
    }
  },

  computed: {
    ...mapGetters(['lan', 'roleList'])
  },

  created(){
    this.getMix()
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

    changeRTEM(){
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

    getMix(val) {
			getCondition({
				sign: 'EQUIPMENT',
				area: 'MIX',
			}).then(async (res) => {
				this.equipmentNameOptions = res.data.map((item) => {
					return {
						id: item,
						value: dictMap[item][this.lan] || item,
					}
				})
        if(this.equipmentNameOptions.length > 0){
          this.currentMix = this.equipmentNameOptions[0].id
          this.getAlertControl()
        }
			})
		},

    getAlertControl(){
      getAlarmControl({
        equipmentName: this.currentMix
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
  },
}
</script>

<style lang="scss" scoped>
::v-deep .el-card{
  margin-bottom: 10px;
}
::v-deep .el-card__body {
  padding: 10px;
}
.map-container {
  height: calc(100vh - 90px);
  display: flex;
  flex-direction: column;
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

.right-align-buttons {
  float: right;
}
.autoRefresh {
  display: flex;
  align-items: center;
  .label {
    margin: 0 10px;
  }
}
img{
  width: 20px;
  height: 20px;
  margin: 6px;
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
