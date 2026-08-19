<!-- 设备分析 -->
<template>
  <div class="rtmc">
    <!-- <div class="zhezhao" v-if="url"></div> -->
      <div class="search">
        <!-- <el-form
          :inline="true"
          class="demo-form-inline"
        >
          <el-form-item label="">
              <el-button icon="el-icon-zoom-in" @click="changeTime('in')"></el-button>
              <el-date-picker
                @change="chooseTime"
                v-model="timeRange"
                type="datetimerange"
                format="yyyy-MM-dd HH:mm:ss" 
                value-format="yyyy-MM-dd HH:mm:ss"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期">
              </el-date-picker>
              <el-button icon="el-icon-zoom-out" @click="changeTime('out')"></el-button>
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              icon="el-icon-refresh-right"
              @click="initTime()"
              >重置</el-button
            >
          </el-form-item>
        </el-form> -->
        <el-button icon="el-icon-back" @click="back">返回</el-button>
        <h3>{{ name }}</h3>
    </div>
     <iframe title="rtem-iframe" class="rtem-iframe" v-if="url" :src="url" frameborder="0"></iframe>
     <el-empty class="empty" v-else :image-size="200"></el-empty>
  </div>

</template>
<script>
import { mapGetters } from 'vuex'
export default {
  name: 'index',
  components: {},
  data() {
    return {
      timeRange: [new Date(new Date().getTime() - 1000 * 60 * 60), new Date()],
      baseUrl: null,
      urls: {},
      url: null,
      favoriteNo: null,
      name: null
    }
  },

  computed: {
		...mapGetters(['lan']),
	},

  watch: {
    lan: {
      handler: function (newVal, oldVal) {
        this.$forceUpdate()
        this.url = this.baseUrl + this.urls[lan]
      }
    },
  },

  mounted() {

    this.favoriteNo = this.$route.query.favoriteNo
    this.baseUrl = this.$route.query.baseUrl
    this.method = this.$route.query.method
    this.name = this.$route.query.name
    if(this.method === 'memery'){
      this.urls = JSON.parse(localStorage.getItem('urls'))
      this.url = this.baseUrl + this.urls[this.lan]
    }else{
      this.urls = JSON.parse(this.$route.query.url)
      this.url = this.baseUrl + this.urls[this.lan]
    }
    if(!this.url){
      this.$router.push('/analyse/RTEM')  
    }
  },

  methods: {

    // initTime(){
    //   this.chooseTime()
    // },

    // chooseTime(){
    //   if((typeof this.timeRange[1]) === 'string'){
    //     this.timeRange[1] = this.timeRange[1].replace('00:00:00', '23:59:59')
    //   }
    //   const from = new Date(this.timeRange[0]).getTime()
    //   const to = new Date(this.timeRange[1]).getTime()
    //   this.url = this.defaultUrl + `&from=${from}&to=${to}`
    // },

    // changeTime(type){
    //   let from = this.timeRange[0]
    //   let to = this.timeRange[1]
    //   if(type === 'in'){
    //     if((to.getTime() - from.getTime()) <= 1000 * 60 * 5){
    //       return
    //     }
    //     this.timeRange = [new Date(from.getTime() + 1000 * 60 * 5), new Date(to.getTime() - 1000 * 60 * 5)]
    //   }else{
    //     this.timeRange = [new Date(from.getTime() - 1000 * 60 * 5), new Date(to.getTime() + 1000 * 60 * 5)]
    //   }
    //   this.$forceUpdate()
    //   this.chooseTime()
    // },

    back(){
      this.$router.push('/analyse/RTEM')
    }
  },
}
</script>
<style lang="scss" scoped>
.rtmc {
  width: 100%;
  height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
  position: relative;
  .zhezhao{
    position: absolute;
    top: 55px;
    right: 5px;
    width: 80%;
    height: 50px;
    background: rgb(244, 245, 245);
  }

  .search{
    display: flex;
    align-items: between;
    justify-content: left;
    margin-bottom: 10px;
    h3{
      margin: 5px 10px;
      color: #666666;
    }
  }

  .rtem-iframe{
    flex: 1;
    // margin-top: -20px;
    // height: calc(100vh - 200px);
  }
}

/* 隐藏时间选择器区域 */
::v-deep iframe[src*="grafana"] .controls {
  display: none;
}
/* 隐藏时间选择器区域 */
iframe[src*="grafana"] .dashboard {
  display: none;
}
/* 隐藏时间范围文本（如"Last 6 hours"） */
iframe[src*="grafana"] .time-range-text {
  display: none;
}
</style>
