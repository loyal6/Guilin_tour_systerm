<template>
  <section class="live-map" aria-label="真实地理位置地图">
    <div ref="canvas" class="map-canvas" />
    <div class="map-toolbar"><span>{{ provider }} · {{ satellite ? '卫星影像' : '标准地图' }}</span><button v-if="hasKey" @click="switchTiles(!satellite)">{{ satellite ? '标准' : '卫星' }}</button><button @click="draw(true)">全览行程</button><button :class="{ tracking }" @click="toggleLocation">{{ tracking ? '停止定位' : '我的位置' }}</button></div>
    <div v-if="notice || missing" class="map-notice" role="status">{{ notice }} <span v-if="missing">{{ missing }} 个地点尚无有效坐标，暂不标注。</span><button v-if="tileError" @click="switchTiles(satellite)">重试底图</button><button v-if="tileError && hasKey" @click="useOsm">使用备用底图</button></div>
    <div class="map-caption">虚线仅表示游览顺序，非道路导航 · {{ locationText || '点击地图标记查看景点' }}</div>
  </section>
</template>
<script>
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { publicGet } from '../utils/tripPlaces'
export default {
  name: 'TripLiveMap',
  props: { wheelZoom: { type: Boolean, default: true }, stops: { type: Array, default: () => [] }, selectedId: String },
  data() { return { provider: 'OpenStreetMap', hasKey: false, satellite: false, notice: '', tileError: false, tracking: false, locationText: '' } },
  computed: { missing() { return this.stops.filter(s => !s.coordinates).length } },
  watch: { stops: { deep: true, handler() { const signature = JSON.stringify(this.stops.map(s => [s.id, s.coordinates])); if (signature !== this.routeSignature) { this.routeSignature = signature; this.draw(true) } } }, selectedId() { this.draw(false); const s = this.stops.find(s => s.id === this.selectedId); if (s && s.coordinates && this.map) this.map.panTo(s.coordinates) } },
  async mounted() {
    this.map = L.map(this.$refs.canvas, { zoomControl: false, scrollWheelZoom: this.wheelZoom }).setView([25.274, 110.296], 12)
    this.routeLayer = L.layerGroup().addTo(this.map)
    L.control.zoom({ position: 'bottomright' }).addTo(this.map)
    L.control.scale({ imperial: false, position: 'bottomleft' }).addTo(this.map)
    this.resizeObserver = new ResizeObserver(() => { if (this.map) this.map.invalidateSize({ pan: false }) })
    this.resizeObserver.observe(this.$el)
    this.key = process.env.VUE_APP_TIANDITU_KEY || ''
    if (!this.key) { try { const cfg = await publicGet('/map/config'); this.key = cfg.tiandituKey || '' } catch (e) { /* OSM remains available without backend. */ } }
    if (this.disposed) return
    this.hasKey = !!this.key
    this.switchTiles(false)
    this.draw(true)
  },
  beforeDestroy() { this.disposed = true; this.stopLocation(); if (this.resizeObserver) this.resizeObserver.disconnect(); if (this.map) { this.map.remove(); this.map = null } },
  methods: {
    useOsm() { this.forceOsm = true; this.switchTiles(false) },
    switchTiles(satellite) {
      if (!this.map) return
      this.satellite = satellite; this.tileError = false; this.notice = ''
      ;(this.tiles || []).forEach(layer => this.map.removeLayer(layer))
      const layers = []
      if (this.key && !this.forceOsm) {
        this.provider = '天地图'
        ;(satellite ? ['img', 'cia'] : ['vec', 'cva']).forEach(type => {
          const url = 'https://t{s}.tianditu.gov.cn/' + type + '_w/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=' + type + '&STYLE=default&TILEMATRIXSET=w&FORMAT=tiles&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}&tk=' + encodeURIComponent(this.key)
          layers.push(L.tileLayer(url, { subdomains: '01234567', maxZoom: 18, attribution: '<a href="https://www.tianditu.gov.cn/" target="_blank" rel="noopener">天地图</a>' }))
        })
      } else {
        this.provider = 'OpenStreetMap'; this.satellite = false
        layers.push(L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', { maxZoom: 19, attribution: '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener">OpenStreetMap</a> contributors' }))
      }
      this.tiles = layers
      layers.forEach(layer => { layer.on('tileerror', () => { this.tileError = true; this.notice = '部分地图未加载，请重试或检查地图服务配置。' }); layer.addTo(this.map) })
    },
    draw(fit) {
      if (!this.map || !this.routeLayer) return
      this.routeLayer.clearLayers()
      // Break the route at unknown coordinates rather than joining across missing stops.
      let segment = []
      const flush = () => { if (segment.length > 1) L.polyline(segment, { color: '#175448', weight: 3, dashArray: '7 8' }).addTo(this.routeLayer); segment = [] }
      this.stops.forEach((stop, index) => {
        if (!stop.coordinates) { flush(); return }
        segment.push(stop.coordinates)
        const icon = L.divIcon({ className: 'trip-real-pin' + (stop.id === this.selectedId ? ' is-selected' : ''), html: '<span>' + (index + 1) + '</span>', iconSize: [32, 32], iconAnchor: [16, 16] })
        const label = document.createElement('span'); label.textContent = stop.name
        L.marker(stop.coordinates, { icon, title: stop.name }).addTo(this.routeLayer).bindTooltip(label, { direction: 'right', offset: [15, 0] }).on('click', () => this.$emit('select', stop))
      })
      flush()
      const coords = this.stops.filter(s => s.coordinates).map(s => s.coordinates)
      if (fit && coords.length) this.map.fitBounds(L.latLngBounds(coords), { padding: [65, 90], maxZoom: 14 })
    },
    stopLocation() { if (this.watchId != null) navigator.geolocation.clearWatch(this.watchId); this.watchId = null; this.tracking = false },
    toggleLocation() {
      if (this.tracking) { this.stopLocation(); this.locationText = '已停止位置更新'; return }
      if (!navigator.geolocation) { this.notice = '此浏览器不支持定位'; return }
      this.tracking = true; this.locationText = '正在请求定位授权…'
      this.watchId = navigator.geolocation.watchPosition(position => {
        if (!this.map || !this.tracking) return
        const { latitude, longitude, accuracy } = position.coords
        if (this.locationMarker) this.map.removeLayer(this.locationMarker)
        this.locationMarker = L.circle([latitude, longitude], { radius: accuracy, color: '#3388ff', fillOpacity: .12 }).addTo(this.map)
        this.map.panTo([latitude, longitude]); this.locationText = '定位精度约 ' + Math.round(accuracy) + ' 米'
      }, error => { this.stopLocation(); this.locationText = error.code === 1 ? '定位未授权，可继续浏览地图' : '定位暂不可用，请稍后重试' }, { enableHighAccuracy: true, timeout: 15000, maximumAge: 10000 })
    }
  }
}
</script>
<style scoped>
.live-map{position:relative;height:100%;min-height:400px;background:#e9eee6;isolation:isolate}.map-canvas{position:absolute;inset:0;z-index:0}.map-toolbar{position:absolute;top:12px;left:12px;right:12px;display:flex;gap:7px;align-items:center;flex-wrap:wrap;z-index:2;font-size:11px}.map-toolbar span,.map-toolbar button{background:#fffffff2;padding:8px 10px;border:1px solid #dce4da;border-radius:5px;color:#315646}.map-toolbar button{cursor:pointer}.map-toolbar .tracking{background:#175448;color:white}.map-notice{position:absolute;top:62px;left:12px;right:12px;z-index:2;background:#fff7e4e8;color:#896b35;padding:9px 12px;font-size:11px;line-height:1.7;border-radius:4px}.map-notice button{margin-left:6px;border:0;background:transparent;text-decoration:underline;cursor:pointer;color:inherit}.map-caption{position:absolute;bottom:27px;left:12px;max-width:calc(100% - 65px);z-index:2;background:#ffffffeb;font-size:10px;color:#62776a;padding:7px 10px;border-radius:4px;pointer-events:none}
</style>
<style>
.trip-real-pin{background:#175448;border:3px solid white;border-radius:50%;color:white;box-shadow:0 3px 8px #153f4344;text-align:center;line-height:26px;font-size:14px;font-weight:700}.trip-real-pin.is-selected{background:#ad8840;box-shadow:0 0 0 7px #dec47e66}.live-map .leaflet-control-attribution{font-size:9px}.live-map .leaflet-control-zoom a{color:#175448}
</style>
