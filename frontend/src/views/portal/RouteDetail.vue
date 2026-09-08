<template>
  <div class="page-container" v-loading="loading">
    <el-breadcrumb style="margin-bottom: 14px">
      <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ path: '/routes' }">旅游路线</el-breadcrumb-item>
      <el-breadcrumb-item>{{ route.title }}</el-breadcrumb-item>
    </el-breadcrumb>

    <el-card shadow="never" v-if="route.routeId">
      <div class="head">
        <div>
          <h2 style="margin: 0 0 10px">{{ route.title }}</h2>
          <div class="tags">
            <el-tag :type="['', 'success', 'warning', 'danger'][route.difficulty]" effect="plain">{{ ['', '轻松', '适中', '挑战'][route.difficulty] }}</el-tag>
            <el-tag type="info" effect="plain">{{ route.days }} 天</el-tag>
            <el-tag v-for="t in tags" :key="t" effect="plain">{{ t }}</el-tag>
          </div>
        </div>
        <div class="head-right">
          <div class="cost">预估 ¥<span class="cost-num">{{ route.totalCost }}</span></div>
          <FavoriteButton item-type="route" :item-id="route.routeId" />
        </div>
      </div>
      <el-divider />
      <h3 class="card-title">路线介绍</h3>
      <p class="desc">{{ route.description || '暂无介绍' }}</p>

      <!-- 出行规划：当前位置 → 目的地 -->
      <el-divider />
      <h3 class="card-title">🧭 出行规划（从当前位置出发）</h3>
      <div v-if="!locationStore.lng" class="plan-empty">
        <el-alert type="info" :closable="false" show-icon
                  title="尚未获取到你的位置，请允许浏览器定位授权后刷新页面，即可规划到你目的地的路线" />
      </div>
      <template v-else>
        <div class="plan-bar">
          <el-radio-group v-model="mode" size="default" @change="loadPlan">
            <el-radio-button value="driving">🚗 驾车</el-radio-button>
            <el-radio-button value="walking">🚶 步行</el-radio-button>
          </el-radio-group>
          <span class="plan-from">出发地：{{ locationStore.city || '我的位置' }}（{{ locationStore.source === 'gps' ? 'GPS' : 'IP' }}定位）</span>
        </div>
        <div v-if="plan.success" class="plan-summary">
          <span class="plan-kpi">总里程 <b>{{ plan.distanceText }}</b></span>
          <span class="plan-kpi">预计 <b>{{ plan.durationText }}</b></span>
        </div>
        <el-row :gutter="16" v-if="plan.success">
          <el-col :xs="24" :md="12">
            <div ref="planMapRef" class="plan-map"></div>
          </el-col>
          <el-col :xs="24" :md="12">
            <div class="steps">
              <div v-for="(s, i) in plan.steps" :key="i" class="step">
                <span class="step-idx">{{ i + 1 }}</span>
                <div><b>{{ s.road }}</b><div class="step-ins">{{ s.instruction }}（{{ s.distance }} 米）</div></div>
              </div>
            </div>
          </el-col>
        </el-row>
        <el-alert v-else-if="plan.message" type="warning" :closable="false" :title="plan.message" />
      </template>

      <!-- 逐日旅程图 -->
      <el-divider />
      <h3 class="card-title">📋 逐日旅程图</h3>
      <div v-for="(group, day) in groupedItems" :key="day" class="day-group">
        <div class="day-label"><el-tag effect="dark" size="small">第 {{ day }} 天</el-tag></div>
        <el-timeline class="timeline">
          <el-timeline-item v-for="item in group" :key="item.attractionId + '-' + item.visitOrder"
                            :timestamp="`停留 ${item.duration} 小时`" placement="top">
            <span class="spot-link" @click="$router.push(`/attractions/${item.attractionId}`)">{{ item.attractionName }} →</span>
          </el-timeline-item>
        </el-timeline>
      </div>
      <el-empty v-if="items.length === 0" description="该路线暂无行程明细" :image-size="70" />

      <el-divider />
      <ReviewsSection item-type="route" :item-id="route.routeId" />
    </el-card>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as echarts from 'echarts'
import { getRoute, planRoute } from '@/api/travel'
import { parseTags } from '@/utils/format'
import { useLocationStore } from '@/stores/location'
import FavoriteButton from '@/components/FavoriteButton.vue'
import ReviewsSection from '@/components/ReviewsSection.vue'

const routeInfo = useRoute()
const locationStore = useLocationStore()
const loading = ref(false)
const route = ref({})
const items = ref([])
const plan = ref({})
const mode = ref('driving')
const planMapRef = ref()

const tags = computed(() => parseTags(route.value.tags))
const groupedItems = computed(() => {
  const g = {}
  for (const item of items.value) (g[item.dayNumber] = g[item.dayNumber] || []).push(item)
  return g
})

// 目的地坐标：取行程第一个有坐标的景点
const target = computed(() => items.value.find((i) => i.longitude && i.latitude) || null)

const loadPlan = async () => {
  if (!locationStore.lng || !target.value) return
  // china 地图为 echarts 全局单例注册：未访问过数据大屏时需先注册，否则 setOption 抛错
  try {
    await fetch('/map/china.json').then((r) => r.json()).then((geo) => echarts.registerMap('china', geo))
  } catch { /* 地图数据缺失时跳过绘制 */ }
  const res = await planRoute({
    fromLng: locationStore.lng, fromLat: locationStore.lat,
    toLng: target.value.longitude, toLat: target.value.latitude, mode: mode.value,
  })
  plan.value = res.data || {}
  await nextTick()
  if (plan.value.success && planMapRef.value) {
    const chart = echarts.init(planMapRef.value)
    chart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'map', map: 'china', roam: false, zoom: 1,
        itemStyle: { areaColor: '#e8f1ff', borderColor: '#b9d0f5' },
        emphasis: { disabled: true }, select: { disabled: true },
        label: { show: false },
      }, {
        type: 'lines', coordinateSystem: 'geo', zlevel: 2,
        effect: { show: true, period: 4, trailLength: 0.4, symbol: 'arrow', color: '#ff7d5a', symbolSize: 7 },
        lineStyle: { color: '#2f6fe4', width: 2.5, curveness: 0.25 },
        geoIndex: 0,
        data: [{ coords: [[Number(locationStore.lng), Number(locationStore.lat)], [Number(target.value.longitude), Number(target.value.latitude)]] }],
      }, {
        type: 'effectScatter', coordinateSystem: 'geo', geoIndex: 0, zlevel: 3,
        data: [
          { name: '我的位置', value: [Number(locationStore.lng), Number(locationStore.lat)] },
          { name: target.value.attractionName, value: [Number(target.value.longitude), Number(target.value.latitude)] },
        ],
        symbolSize: 11,
        itemStyle: { color: '#ff7d5a', shadowBlur: 10, shadowColor: 'rgba(255,125,90,0.8)' },
      }],
      geo: {
        map: 'china', roam: false, layoutCenter: ['50%', '50%'], layoutSize: '110%',
        itemStyle: { areaColor: '#e8f1ff', borderColor: '#b9d0f5' },
      },
    })
    instances.push(chart)
  }
}
const instances = []

const loadDetail = async (id) => {
  loading.value = true
  try {
    const res = await getRoute(id)
    route.value = res.data.route || {}
    items.value = res.data.items || []
    window.scrollTo({ top: 0 })
    loadPlan().catch(() => { /* 出行规划失败不影响详情展示 */ })
  } finally {
    loading.value = false
  }
}

watch(() => routeInfo.params.id, (id) => id && loadDetail(id))
onMounted(() => loadDetail(routeInfo.params.id))
onBeforeUnmount(() => instances.forEach((c) => c.dispose()))
import { watch, onBeforeUnmount } from 'vue'
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; }
.tags { display: flex; gap: 8px; flex-wrap: wrap; }
.head-right { text-align: right; display: flex; flex-direction: column; gap: 10px; align-items: flex-end; }
.cost { color: #f56c6c; font-size: 15px; }
.cost-num { font-size: 26px; font-weight: 700; }
.desc { color: #606266; line-height: 1.9; font-size: 14px; margin: 0; }
.plan-bar { display: flex; align-items: center; gap: 16px; margin-bottom: 12px; flex-wrap: wrap; }
.plan-from { color: var(--text-sub); font-size: 13px; }
.plan-summary { display: flex; gap: 20px; margin-bottom: 12px; }
.plan-kpi { background: rgba(47,111,228,0.06); border-radius: 10px; padding: 8px 18px; font-size: 13px; color: var(--text-sub); }
.plan-kpi b { color: #f56c6c; font-size: 16px; margin-left: 4px; }
.plan-map { height: 320px; border-radius: 12px; overflow: hidden; }
.steps { max-height: 320px; overflow-y: auto; padding-right: 6px; }
.step { display: flex; gap: 10px; padding: 8px 0; border-bottom: 1px dashed #eee; font-size: 13px; }
.step-idx { width: 22px; height: 22px; border-radius: 50%; background: #2f6fe4; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 12px; flex-shrink: 0; }
.step-ins { color: var(--text-sub); margin-top: 2px; }
.day-group { margin-bottom: 8px; }
.day-label { margin-bottom: 12px; }
.spot-link { color: #409eff; cursor: pointer; font-weight: 500; }
</style>
