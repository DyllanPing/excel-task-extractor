<template>
  <!--WiFi选择-->
  <uni-popup
    ref="popup"
    type="bottom"
  >
    <!--弹框内容-->
    <view class="popup-container">
      <!--标题和刷新按钮-->
      <view class="header">
        <view class="title">
          <text>选择WiFi</text>
          <text class="title-text">没有扫描到的支持手动输入</text>
        </view>
        <view class="refresh-btn" @click="onRefresh">
          <text class="refresh-icon">🔄</text>
          <text class="refresh-text">刷新</text>
        </view>
      </view>
      
      <!--WiFi列表-->
      <scroll-view  
        :scroll-y="true"
        class="wifi-list"
        @scrolltoupper="onScrollTop"
        >
          <!--加载状态-->
        <view v-if="wifiLoading" class="wifiLoading-state">
          <text class="wifiLoading-text">正在扫描WiFi...</text>
        </view>
        <template v-else>
          <view 
            class="wifi-item"
            v-for="(item, index) in wifiList"
            :key="item.BSSID"
            @click="onSelectWifi(item)"
            :class="{ 'selected': selectedWifi && selectedWifi.ssid === item.ssid }"
          >
            <view class="wifi-info">
              <u-icon name="wifi"></u-icon>
              <text class="wifi-name">{{ item.ssid }}</text>
            </view>
          </view>
          
          <!--空状态-->
          <view v-if="wifiList.length === 0 && !wifiLoading" class="empty-state">
          <text class="empty-text">未发现WiFi网络</text>
          <text class="empty-tip">请确保WiFi功能已开启</text>
        </view>
        </template>
      
      </scroll-view>
      
      <!--确认按钮-->
      <view class="confirm">
        <vba-button
          text="确认"
          :disabled="!selectedWifi"
          @click="onConfirm"
        />
      </view>
    </view>
  </uni-popup>
</template>

<script>
import { toast } from '@/plugins/message';

export default {
  name: "WifiSelect",
  data() {
    return {
      //WiFi列表
      wifiList: [],
      //选中的WiFi
      selectedWifi: null,
      //加载状态
      wifiLoading: false,
    };
  },
  mounted() {
    //初始化时扫描WiFi
    this.scanWifi();
  },
  methods: {
    getWifiList() {
      return new Promise((resolve, reject) => {
        try {
          const MainActivity = plus.android.runtimeMainActivity();
          const Context = plus.android.importClass("android.content.Context");
          const Manifest = plus.android.importClass("android.Manifest");
          const ActivityCompat = plus.android.importClass("androidx.core.app.ActivityCompat");
          const WifiManager = plus.android.importClass("android.net.wifi.WifiManager");
          const LocationManager = plus.android.importClass("android.location.LocationManager");
          const Settings = plus.android.importClass("android.provider.Settings");
          const Intent = plus.android.importClass("android.content.Intent");

          // 获取 WiFi 管理器
          const wifiManager = MainActivity.getSystemService(Context.WIFI_SERVICE);

          // 申请定位权限
          let permissions = [
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
          ];
          ActivityCompat.requestPermissions(MainActivity, permissions, 1);

          // 检查 GPS 是否开启
          let locationManager = MainActivity.getSystemService(Context.LOCATION_SERVICE);
          if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            console.log("GPS 未开启，跳转设置页");
            let intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
            MainActivity.startActivity(intent);
            return reject("GPS 未开启");
          }

          // 开始扫描
          wifiManager.startScan();

          setTimeout(() => {
            let list = wifiManager.getScanResults();
            if (!list) return reject("扫描结果为空");
            plus.android.importClass(list);

            let size = list.size();
            let result = [];
            let set = new Set();
            for (let i = 0; i < size; i++) {
              let scanResult = list.get(i);
              plus.android.importClass(scanResult);
              // 取字段并转成 JS 对象
              let item = {
                ssid: scanResult.plusGetAttribute("SSID"),
                bssid: scanResult.plusGetAttribute("BSSID"),
                level: scanResult.plusGetAttribute("level")
              };
              if(item.ssid === "" || set.has(item.ssid)){
                continue;
              }
              set.add(item.ssid);
              result.push(item);
            }
            result.sort((a, b) => {
              return  b.level - a.level;
            });
            resolve(result);
          }, 2000);
        } catch (e) {
          reject(e);
        }
      });
    },

    /**
     * 扫描WiFi
     */
    async scanWifi() {
      this.wifiLoading = true;
      // 状态重置
      this.wifiList = [];
      this.selectedWifi = null;
      
      // #ifdef APP-PLUS
      try{
        const wifiList = await this.getWifiList()
        if(wifiList.length){
          this.wifiList = wifiList
        }
        this.wifiLoading = false;
      }catch(e){
        console.log("扫描WiFi失败", e);
        this.wifiLoading = false;
        toast('请打开系统wifi后扫描')
      }
      // #endif

      // #ifdef MP-WEIXIN
      console.log("暂不考虑微信小程序")
      // #endif
      
      // #ifdef H5
      setTimeout(() => {
        // 模拟数据
        this.wifiList = [
          {
            ssid: "Home-WiFi-5G",
            encrypted: true,
            bssid: "00:11:22:33:44:55"
          },
          {
            ssid: "Office-Network",
            encrypted: true,
            bssid: "00:11:22:33:44:66"
          },
        ];
        this.wifiLoading = false;
      }, 1500);
      // #endif
    },
    
    /**
     * 打开弹窗
     */
    open() {
      this.$refs.popup.open();
      // 打开时重新扫描
      this.scanWifi();
    },

    /**
     * 手动刷新
     */
    onRefresh() {
      if(this.wifiLoading){
        return;
      };
      console.log("onRefresh");
      this.scanWifi();
    },
    
    /**
     * 选择WiFi
     * @param {Object} wifi WiFi信息
     */
    onSelectWifi(wifi) {
      this.selectedWifi = wifi;
    },
    
    /**
     * 确认选择
     */
    onConfirm() {
      if (this.selectedWifi) {
        this.$emit("confirm", this.selectedWifi);
        this.$refs.popup.close();
      }
    },

    /**
     * 滚动到顶部
     */
    onScrollTop() {
    },
  },
};
</script>

<style scoped lang="scss">
.popup-container {
  width: 100%;
  height: 800rpx;
  background-color: #ffffff;
  border-radius: 16rpx 16rpx 0 0;
  padding-top: 32rpx;
  box-sizing: border-box;
  
  .header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
    height: 44rpx;
    padding: 0 40rpx;
    margin-bottom: 32rpx;
    box-sizing: border-box;
    
    .title {
      display: flex;
      align-items: center;
      gap:8rpx;
      font-weight: 500;
      font-size: 32rpx;
      color: #222222;
      .title-text {
        font-size: 24rpx;
        color: lightcoral;
      }
    }
    
    .refresh-btn {
      display: flex;
      align-items: center;
      padding: 8rpx 16rpx;
      background-color: #f5f5f5;
      border-radius: 20rpx;
      
      .refresh-icon {
        font-size: 24rpx;
        margin-right: 8rpx;
      }
      
      .refresh-text {
        font-size: 24rpx;
        color: #666666;
      }
    }
  }
  
  .wifi-list {
    width: 100%;
    height: calc(100% - 172rpx);
    padding: 0 40rpx;
    box-sizing: border-box;
    overflow-y: auto;
    
    .wifi-item {
      display: flex;
      justify-content: space-between;
      align-items: center;
      height: 90rpx;
      padding: 0 20rpx;
      border-bottom: 1rpx solid #f0f0f0;
      
      &.selected {
        background-color: #e8f4ff;
        border-radius: 8rpx;
      }
      
      .wifi-info {
        display: flex;
        gap: 4rpx;
        flex: 1;
        
        .wifi-name {
          display: block;
          font-size: 28rpx;
          color: #222222;
          margin-bottom: 4rpx;
        }
        
        .wifi-signal {
          font-size: 22rpx;
          color: #999999;
        }
      }
      
      .wifi-status {
        display: flex;
        align-items: center;
        
        .lock-icon {
          font-size: 24rpx;
          margin-right: 8rpx;
        }
        
        .check-icon {
          font-size: 28rpx;
          color: #007aff;
          font-weight: bold;
        }
      }
    }
    
    .empty-state {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      height: 200rpx;
      
      .empty-text {
        font-size: 28rpx;
        color: #999999;
        margin-bottom: 16rpx;
      }
      
      .empty-tip {
        font-size: 24rpx;
        color: #cccccc;
      }
    }
    
    .wifiLoading-state {
      display: flex;
      align-items: center;
      justify-content: center;
      height: 200rpx;
      
      .wifiLoading-text {
        font-size: 28rpx;
        color: #999999;
      }
    }
  }
  
  .confirm {
    width: 100%;
    height: 128rpx;
    background: #ffffff;
    box-shadow: 0 0 10rpx 0 rgba(0, 0, 0, 0.04);
    padding: 16rpx 40rpx;
    box-sizing: border-box;
  }
}
</style>
