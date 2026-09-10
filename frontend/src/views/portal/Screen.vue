<template>
  <div class="screen">
    <!-- 背景动态光晕 -->
    <div class="s-blob b1"></div>
    <div class="s-blob b2"></div>

    <!-- 顶部标题栏 -->
    <header class="s-header">
      <div class="s-header-side">
        <div class="s-kpi"><div class="s-kpi-num">{{ animated.totalAttractions }}</div><div class="s-kpi-label">收录景点</div></div>
        <div class="s-kpi"><div class="s-kpi-num">{{ animated.provinceCount }}</div><div class="s-kpi-label">覆盖省区</div></div>
        <div class="s-kpi"><div class="s-kpi-num">{{ animated.cityCount }}</div><div class="s-kpi-label">覆盖城市</div></div>
        <div class="s-kpi"><div class="s-kpi-num">{{ animated.totalViews }}</div><div class="s-kpi-label">总浏览热度</div></div>
      </div>
      <h1 class="s-title">智游天下 · 全国旅游景点数据大屏</h1>
      <div class="s-header-side right">
        <span class="s-time">{{ nowText }}</span>
        <el-button text class="s-exit" @click="$router.push('/')">返回首页 ✕</el-button>
      </div>
    </header>

    <div class="s-body" v-loading="loading" element-loading-background="rgba(4,14,40,0.85)">
      <!-- 左栏：热门景点排行榜 + 旅游趋势统计 -->
      <section class="s-col">
        <div class="s-panel">
          <h3 class="s-panel-title">🔥 热门景点排行榜 <span class="s-sub">TOP10 · 按浏览热度</span></h3>
          <div ref="rankRef" class="s-chart"></div>
        </div>
        <div class="s-panel">
          <h3 class="s-panel-title">📈 旅游趋势统计 <span class="s-sub">近 30 日用户行为</span></h3>
          <div ref="trendRef" class="s-chart"></div>
        </div>
      </section>

      <!-- 中央：地区景点分布图 -->
      <section class="s-center">
        <div class="s-panel map-panel">
          <div class="s-map-tip">🗺️ 各省份景点数量着色 · 鼠标悬浮查看详情 · 涟漪点为热门景区</div>
          <div ref="mapRef" class="s-map"></div>
          <div class="s-map-footer">
            <span>4 个直辖市</span><i>·</i><span>5 个自治区</span><i>·</i><span>2 个特别行政区</span><i>·</i><span>23 个省</span>
            <em>合计 34 个省级行政区全覆盖</em>
          </div>
        </div>
      </section>

      <!-- 右栏：用户偏好分析 -->
      <section class="s-col">
        <div class="s-panel">
          <h3 class="s-panel-title">🎯 用户兴趣偏好 <span class="s-sub">景点分类 × 浏览热度</span></h3>
          <div ref="prefRef" class="s-chart"></div>
        </div>
        <div class="s-panel">
          <h3 class="s-panel-title">👤 用户画像分析 <span class="s-sub">{{ stats.profile?.userCount || 0 }} 位用户偏好调研</span></h3>
          <div class="s-profile">
            <template v-if="profileGroups.length">
              <div v-for="g in profileGroups" :key="g.label" class="p-group">
                <div class="p-group-title">{{ g.label }}</div>
                <div v-for="item in g.items" :key="item.name" class="p-row">
                  <span class="p-name">{{ item.name }}</span>
                  <div class="p-bar"><div class="p-bar-fill" :style="{ width: item.pct + '%', background: g.color }"></div></div>
                  <span class="p-val">{{ item.count }}</span>
                </div>
              </div>
            </template>
            <div v-else class="p-empty">暂无用户偏好调研数据</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'

const loading = ref(true)
const data = ref({})
const stats = ref({})
const nowText = ref('')
const rankRef = ref()
const trendRef = ref()
const prefRef = ref()
const mapRef = ref()
const instances = []
let mapChart = null
let roamTimer = null
let dataIndex = 0

// 34 个省级行政区（4 直辖市 + 5 自治区 + 2 特别行政区 + 23 省）
const REGIONS_34 = ['北京', '天津', '上海', '重庆', '河北', '山西', '辽宁', '吉林', '黑龙江',
  '江苏', '浙江', '安徽', '福建', '江西', '山东', '河南', '湖北', '湖南', '广东', '海南',
  '四川', '贵州', '云南', '陕西', '甘肃', '青海', '台湾',
  '内蒙古', '广西', '西藏', '宁夏', '新疆', '香港', '澳门']

// GeoJSON 区域全称 -> 短名
const NAME_MAP = {
  北京市: '北京', 天津市: '天津', 河北省: '河北', 山西省: '山西', 内蒙古自治区: '内蒙古',
  辽宁省: '辽宁', 吉林省: '吉林', 黑龙江省: '黑龙江', 上海市: '上海', 江苏省: '江苏',
  浙江省: '浙江', 安徽省: '安徽', 福建省: '福建', 江西省: '江西', 山东省: '山东',
  河南省: '河南', 湖北省: '湖北', 湖南省: '湖南', 广东省: '广东', 广西壮族自治区: '广西',
  海南省: '海南', 重庆市: '重庆', 四川省: '四川', 贵州省: '贵州', 云南省: '云南',
  西藏自治区: '西藏', 陕西省: '陕西', 甘肃省: '甘肃', 青海省: '青海', 宁夏回族自治区: '宁夏',
  新疆维吾尔自治区: '新疆', 台湾省: '台湾', 香港特别行政区: '香港', 澳门特别行政区: '澳门',
}

const DARK_TEXT = '#9fc3f5'
const TOOLTIP_STYLE = {
  backgroundColor: 'rgba(6,22,54,0.92)',
  borderColor: '#2a6bd8',
  textStyle: { color: '#cfe6ff' },
}

// ==================== 数字滚动动画 ====================
const animated = ref({ totalAttractions: 0, provinceCount: 0, cityCount: 0, totalViews: 0 })
const animateNumber = (key, target) => {
  const start = performance.now()
  const duration = 1400
  const step = (t) => {
    const p = Math.min((t - start) / duration, 1)
    const eased = 1 - Math.pow(1 - p, 3)
    animated.value[key] = Math.round(target * eased).toLocaleString()
    if (p < 1) requestAnimationFrame(step)
  }
  requestAnimationFrame(step)
}

// ==================== 用户画像分组（出行方式 / 季节 / 消费水平） ====================
const toProfileItems = (map) => {
  const entries = Object.entries(map || {})
  const max = Math.max(...entries.map(([, v]) => v), 1)
  return entries.map(([name, count]) => ({ name, count, pct: Math.round((count / max) * 100) }))
}
const profileGroups = computed(() => {
  const p = stats.value.profile || {}
  const groups = []
  if (Object.keys(p.travelStyle || {}).length) {
    groups.push({ label: '🚗 出行方式', color: 'linear-gradient(90deg,#1a5cd8,#00e0ff)', items: toProfileItems(p.travelStyle) })
  }
  if (Object.keys(p.season || {}).length) {
    groups.push({ label: '🌸 偏好季节', color: 'linear-gradient(90deg,#7a3ba8,#ff7ca8)', items: toProfileItems(p.season) })
  }
  if (Object.keys(p.budget || {}).length) {
    groups.push({ label: '💰 消费水平', color: 'linear-gradient(90deg,#9a6e1e,#f5c542)', items: toProfileItems(p.budget) })
  }
  return groups
})

const render = (el, option) => {
  const chart = echarts.init(el)
  chart.setOption(option)
  instances.push(chart)
  return chart
}

// ==================== 渲染 ====================
const renderAll = () => {
  const d = data.value
  const provinces = d.provinces || []

  // 数字滚动
  animateNumber('totalAttractions', d.totalAttractions || 0)
  animateNumber('provinceCount', d.provinceCount || 0)
  animateNumber('cityCount', d.cityCount || 0)
  animateNumber('totalViews', provinces.reduce((s, p) => s + (p.totalViews || 0), 0))

  // ---- 热门景点排行榜（浏览热度差异，对数感知的渐变色条） ----
  const hot = (d.topViews || []).slice(0, 10)
  const hotMap = Object.fromEntries(hot.map((h) => [h.name, h]))
  const maxView = Math.max(...hot.map((h) => h.viewCount), 1)
  render(rankRef.value, {
    tooltip: {
      ...TOOLTIP_STYLE,
      formatter: (p) => {
        const h = hotMap[p.name] || {}
        const rating = h.rating ? `<br/>⭐ 评分：<b style="color:#f5c542">${h.rating}</b>` : ''
        const prov = h.province ? ` · ${h.province}` : ''
        return `<b>${p.name}</b><span style="color:#7fa8d9">${prov}</span><br/>浏览热度：<b style="color:#00e0ff">${Number(p.value).toLocaleString()}</b>${rating}`
      },
    },
    grid: { left: 8, right: 52, top: 8, bottom: 4, containLabel: true },
    xAxis: { type: 'value', show: false },
    yAxis: {
      type: 'category', data: hot.map((h) => h.name).reverse(),
      axisLine: { lineStyle: { color: 'rgba(90,140,220,0.4)' } },
      axisLabel: { color: DARK_TEXT, width: 96, overflow: 'truncate' },
    },
    series: [{
      type: 'bar',
      data: [...hot].reverse().map((h) => ({
        value: h.viewCount,
        itemStyle: {
          borderRadius: [0, 6, 6, 0],
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: h.viewCount / maxView > 0.6 ? '#f5a623' : '#7a3ba8' },
            { offset: 1, color: h.viewCount / maxView > 0.6 ? '#ff5e3a' : '#ff7ca8' },
          ]),
        },
      })),
      barWidth: 12,
      label: {
        show: true, position: 'right',
        formatter: (p) => Number(p.value).toLocaleString(),
        color: '#ffd28a', fontWeight: 600,
      },
    }],
  })

  // ---- 旅游趋势统计（近 30 日浏览 / 收藏 / 点赞 / 想去） ----
  const t = stats.value.trend || {}
  render(trendRef.value, {
    tooltip: { trigger: 'axis', ...TOOLTIP_STYLE },
    legend: {
      top: 0, right: 4, itemWidth: 14, itemHeight: 8, itemGap: 10,
      textStyle: { color: DARK_TEXT, fontSize: 11 },
    },
    grid: { left: 8, right: 14, top: 28, bottom: 4, containLabel: true },
    xAxis: {
      type: 'category', boundaryGap: false, data: t.dates || [],
      axisLine: { lineStyle: { color: 'rgba(90,140,220,0.4)' } },
      axisLabel: { color: DARK_TEXT, fontSize: 10, interval: 6 },
    },
    yAxis: {
      type: 'value', minInterval: 1,
      splitLine: { lineStyle: { color: 'rgba(90,140,220,0.15)' } },
      axisLabel: { color: DARK_TEXT, fontSize: 10 },
    },
    series: [
      {
        name: '浏览', type: 'line', smooth: true, symbol: 'none',
        data: t.views || [], lineStyle: { width: 2, color: '#00e0ff' }, itemStyle: { color: '#00e0ff' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(0,224,255,0.35)' },
            { offset: 1, color: 'rgba(0,224,255,0)' },
          ]),
        },
      },
      { name: '收藏', type: 'line', smooth: true, symbol: 'circle', symbolSize: 4, data: t.favorites || [], lineStyle: { width: 1.5, color: '#f5c542' }, itemStyle: { color: '#f5c542' } },
      { name: '点赞', type: 'line', smooth: true, symbol: 'circle', symbolSize: 4, data: t.likes || [], lineStyle: { width: 1.5, color: '#5ad8a6' }, itemStyle: { color: '#5ad8a6' } },
      { name: '想去', type: 'line', smooth: true, symbol: 'circle', symbolSize: 4, data: t.wants || [], lineStyle: { width: 1.5, color: '#ff7ca8' }, itemStyle: { color: '#ff7ca8' } },
    ],
  })

  // ---- 用户兴趣偏好（景点分类 × 浏览热度，玫瑰图） ----
  const pref = (stats.value.categoryPref || []).slice(0, 8).map((c) => ({ name: c.category, value: c.views }))
  const prefMap = Object.fromEntries((stats.value.categoryPref || []).map((c) => [c.category, c]))
  render(prefRef.value, {
    tooltip: {
      trigger: 'item', ...TOOLTIP_STYLE,
      formatter: (p) => {
        const c = prefMap[p.name] || {}
        return `<b>${p.name}</b><br/>浏览热度：<b style="color:#00e0ff">${Number(p.value).toLocaleString()}</b>（${p.percent}%）<br/>收录景点：${c.count || 0} 家`
      },
    },
    legend: {
      bottom: 0, itemWidth: 12, itemHeight: 8,
      textStyle: { color: DARK_TEXT, fontSize: 11 },
    },
    series: [{
      type: 'pie', radius: ['24%', '62%'], center: ['50%', '44%'],
      roseType: 'radius', data: pref,
      label: { color: DARK_TEXT, fontSize: 10 },
      itemStyle: { borderColor: '#071633', borderWidth: 2 },
    }],
    color: ['#00e0ff', '#3a7bfd', '#9a6fe0', '#f5c542', '#5ad8a6', '#ff7ca8', '#ff8a5c', '#6fe0c8'],
  })

  // ---- 中国地图（34 省级行政区全覆盖 + 涟漪点） ----
  const byName = Object.fromEntries(provinces.map((p) => [p.province, p]))
  // 34 个行政区全部生成数据（无数据的 count = 0，悬浮提示暂无收录）
  const mapData = REGIONS_34.map((name) => {
    const p = byName[name]
    return {
      name,
      value: p ? p.attractionCount : 0,
      cityCount: p ? p.cityCount : 0,
      totalViews: p ? p.totalViews : 0,
      top: p ? p.topAttractions : [],
      hasData: !!p,
    }
  })

  mapChart = render(mapRef.value, {
    tooltip: {
      backgroundColor: 'rgba(6,22,54,0.94)',
      borderColor: '#2a6bd8',
      textStyle: { color: '#cfe6ff' },
      formatter: (params) => {
        if (!params.data || !params.data.hasData) {
          return `<b style="font-size:14px">${params.name}</b><br/>暂无收录数据`
        }
        const top = (params.data.top || []).map((n, i) => `${i + 1}. ${n}`).join('<br/>')
        return `<b style="font-size:14px">${params.name}</b><br/>
                收录景点：<b style="color:#00e0ff">${params.value}</b> 家<br/>
                覆盖城市：${params.data.cityCount} 座<br/>
                总浏览热度：${Number(params.data.totalViews || 0).toLocaleString()}<br/>
                代表景区：<br/><span style="color:#9fc3f5">${top || '—'}</span>`
      },
    },
    visualMap: {
      min: 0,
      max: Math.max(...provinces.map((p) => p.attractionCount), 1),
      left: 16, bottom: 30,
      text: ['多', '少'],
      textStyle: { color: DARK_TEXT },
      inRange: { color: ['#0d2b5e', '#1a5cd8', '#00b2ff', '#5ad8a6', '#f5c542'] },
    },
    geo: {
      map: 'china',
      nameMap: NAME_MAP,
      roam: true,
      zoom: 1.16,
      top: 46,
      label: { show: true, color: '#7fa8d9', fontSize: 10 },
      itemStyle: { borderColor: '#0a1f45', borderWidth: 1, areaColor: '#0d2b5e',
                   shadowColor: 'rgba(0,60,160,0.5)', shadowBlur: 14 },
      emphasis: {
        label: { show: true, color: '#fff', fontSize: 13, fontWeight: 600 },
        itemStyle: { areaColor: '#00b2ff', shadowColor: 'rgba(0,178,255,0.7)', shadowBlur: 22 },
      },
    },
    series: [
      { name: '景点数量', type: 'map', geoIndex: 0, data: mapData },
      {
        // 热门景区涟漪散点（经纬度来自爬虫名录数据）
        type: 'effectScatter',
        coordinateSystem: 'geo',
        data: (d.topViews || []).map((v) => ({
          name: v.name,
          value: [Number(v.lng), Number(v.lat), v.viewCount],
        })),
        symbolSize: (val) => 5 + Math.sqrt(val[2]) / 8,
        rippleEffect: { brushType: 'stroke', scale: 3.2, period: 4 },
        itemStyle: { color: '#ffd28a', shadowColor: 'rgba(255,210,138,0.9)', shadowBlur: 8 },
        tooltip: {
          backgroundColor: 'rgba(6,22,54,0.94)', borderColor: '#2a6bd8',
          textStyle: { color: '#cfe6ff' },
          formatter: (p) => `🔥 <b>${p.name}</b><br/>浏览热度：<b style="color:#ffd28a">${Number(p.value[2]).toLocaleString()}</b>`,
        },
        zlevel: 2,
      },
    ],
  })

  // ---- 省份自动轮播高亮 ----
  clearInterval(roamTimer)
  const highlighted = mapData.filter((m) => m.hasData)
  dataIndex = 0
  roamTimer = setInterval(() => {
    if (!mapChart || !mapChart.isDisposed()) {
      mapChart?.dispatchAction({ type: 'downplay', seriesIndex: 0 })
      mapChart?.dispatchAction({ type: 'highlight', seriesIndex: 0, name: highlighted[dataIndex % highlighted.length].name })
      mapChart?.dispatchAction({ type: 'showTip', seriesIndex: 0, name: highlighted[dataIndex % highlighted.length].name })
      dataIndex++
    }
  }, 3500)
}

const load = async () => {
  loading.value = true
  try {
    const geo = await fetch('/map/china.json').then((r) => r.json())
    echarts.registerMap('china', geo)
    const [res, statRes] = await Promise.all([
      fetch('/api/screen/overview').then((r) => r.json()),
      fetch('/api/screen/stats').then((r) => r.json()),
    ])
    data.value = res.data || {}
    stats.value = statRes.data || {}
    renderAll()
  } finally {
    loading.value = false
  }
}

let clockTimer
const tick = () => {
  nowText.value = new Date().toLocaleString('zh-CN', { hour12: false })
}

const onResize = () => instances.forEach((c) => c.resize())

onMounted(() => {
  load()
  tick()
  clockTimer = setInterval(tick, 1000)
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  clearInterval(clockTimer)
  clearInterval(roamTimer)
  window.removeEventListener('resize', onResize)
  instances.forEach((c) => c.dispose())
})
</script>

<style scoped>
.screen {
  min-height: 100vh;
  position: relative;
  background: #04102e;
  color: #cfe6ff;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
/* 动态光晕背景 */
.s-blob {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  opacity: 0.35;
  pointer-events: none;
  animation: blobMove 16s ease-in-out infinite alternate;
}
.s-blob.b1 {
  width: 560px; height: 560px;
  background: #1a5cd8;
  top: -180px; left: -120px;
}
.s-blob.b2 {
  width: 620px; height: 620px;
  background: #7a3ba8;
  bottom: -240px; right: -140px;
  animation-delay: -8s;
}
@keyframes blobMove {
  from { transform: translate(0, 0) scale(1); }
  to { transform: translate(70px, 50px) scale(1.18); }
}

.s-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 28px 10px;
  border-bottom: 1px solid rgba(58, 123, 253, 0.25);
  position: relative;
  z-index: 3;
}
.s-title {
  margin: 0;
  font-size: 26px;
  letter-spacing: 6px;
  font-weight: 800;
  background: linear-gradient(90deg, #7fdcff, #ffffff, #7fdcff, #ffffff);
  background-size: 200% 100%;
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  animation: shine 6s linear infinite;
}
@keyframes shine {
  to { background-position: -200% 0; }
}
.s-header-side {
  display: flex;
  gap: 16px;
  width: 430px;
}
.s-header-side.right {
  justify-content: flex-end;
  align-items: center;
}
.s-kpi {
  text-align: center;
  min-width: 76px;
  padding: 6px 8px;
  border-radius: 10px;
  background: rgba(26, 92, 216, 0.12);
  border: 1px solid rgba(0, 224, 255, 0.18);
}
.s-kpi-num {
  color: #00e0ff;
  font-size: 18px;
  font-weight: 800;
  text-shadow: 0 0 12px rgba(0, 224, 255, 0.6);
}
.s-kpi-label {
  font-size: 11px;
  color: #7fa8d9;
}
.s-time {
  color: #7fa8d9;
  font-size: 13px;
}
.s-exit {
  color: #7fa8d9;
}
.s-body {
  flex: 1;
  display: grid;
  grid-template-columns: 29% 1fr 29%;
  gap: 14px;
  padding: 14px 20px 18px;
  min-height: 0;
  position: relative;
  z-index: 2;
}
.s-col {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 0;
}
.s-panel {
  background: rgba(10, 30, 70, 0.55);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(58, 123, 253, 0.25);
  border-radius: 12px;
  padding: 12px 14px;
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  box-shadow: inset 0 0 30px rgba(26, 92, 216, 0.12);
}
.s-panel-title {
  margin: 0 0 8px;
  font-size: 14px;
  color: #7fdcff;
  letter-spacing: 2px;
  border-left: 3px solid #00e0ff;
  padding-left: 8px;
}
.s-sub {
  font-size: 11px;
  color: #5f7fb0;
  letter-spacing: 0;
  margin-left: 6px;
}
.s-chart {
  flex: 1;
  min-height: 225px;
}
.map-panel {
  position: relative;
}
.s-map {
  flex: 1;
  min-height: 520px;
}
.s-map-tip {
  position: absolute;
  top: 14px;
  left: 16px;
  font-size: 12px;
  color: #7fa8d9;
  z-index: 5;
}
.s-map-footer {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #7fa8d9;
  padding-top: 6px;
  border-top: 1px dashed rgba(58, 123, 253, 0.25);
}
.s-map-footer i {
  color: #2a4a80;
  font-style: normal;
}
.s-map-footer em {
  font-style: normal;
  color: #00e0ff;
  margin-left: 8px;
}
/* 用户画像分析 */
.s-profile {
  flex: 1;
  min-height: 200px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-right: 4px;
}
.s-profile::-webkit-scrollbar {
  width: 4px;
}
.s-profile::-webkit-scrollbar-thumb {
  background: rgba(0, 224, 255, 0.25);
  border-radius: 2px;
}
.p-group-title {
  font-size: 12px;
  color: #7fdcff;
  letter-spacing: 1px;
  margin-bottom: 6px;
}
.p-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  margin-bottom: 5px;
}
.p-name {
  width: 72px;
  flex-shrink: 0;
  color: #cfe6ff;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.p-bar {
  flex: 1;
  height: 10px;
  border-radius: 5px;
  background: rgba(26, 92, 216, 0.15);
  overflow: hidden;
}
.p-bar-fill {
  height: 100%;
  border-radius: 5px;
  transition: width 0.9s cubic-bezier(0.22, 1, 0.36, 1);
  box-shadow: 0 0 8px rgba(0, 224, 255, 0.35);
}
.p-val {
  width: 24px;
  text-align: right;
  color: #7fa8d9;
  flex-shrink: 0;
}
.p-empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #5f7fb0;
  font-size: 13px;
}
@media (max-width: 992px) {
  .s-body {
    grid-template-columns: 1fr;
  }
  .s-map {
    min-height: 360px;
  }
  .s-header {
    flex-direction: column;
    gap: 8px;
  }
  .s-header-side {
    width: auto;
  }
}
</style>
