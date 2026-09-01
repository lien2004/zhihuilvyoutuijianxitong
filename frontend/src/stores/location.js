import { defineStore } from 'pinia'

/**
 * 用户当前位置（IP 定位 / 浏览器 GPS），供出行路线规划使用
 */
export const useLocationStore = defineStore('location', {
  state: () => ({
    lng: null,
    lat: null,
    city: '',
    province: '',
    source: '', // ip / gps
  }),
  actions: {
    setLocation({ lng, lat, city, province, source }) {
      if (lng && lat) { this.lng = lng; this.lat = lat }
      if (city) this.city = city
      if (province) this.province = province
      if (source) this.source = source
    },
  },
})
