import axios from 'axios'

// Existing map_place data uses GCJ-02, matching the original route page.
export function gcjToWgs(lat, lon) {
      const pi = Math.PI,
        a = 6378245,
        ee = 0.006693421622965943;
      if (lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271)
        return [lat, lon];
      const x = lon - 105,
        y = lat - 35;
      let dLat =
        -100 +
        2 * x +
        3 * y +
        0.2 * y * y +
        0.1 * x * y +
        0.2 * Math.sqrt(Math.abs(x));
      dLat +=
        ((20 * Math.sin(6 * x * pi) + 20 * Math.sin(2 * x * pi)) * 2) / 3 +
        ((20 * Math.sin(y * pi) + 40 * Math.sin((y / 3) * pi)) * 2) / 3 +
        ((160 * Math.sin((y / 12) * pi) + 320 * Math.sin((y * pi) / 30)) * 2) /
          3;
      let dLon =
        300 +
        x +
        2 * y +
        0.1 * x * x +
        0.1 * x * y +
        0.1 * Math.sqrt(Math.abs(x));
      dLon +=
        ((20 * Math.sin(6 * x * pi) + 20 * Math.sin(2 * x * pi)) * 2) / 3 +
        ((20 * Math.sin(x * pi) + 40 * Math.sin((x / 3) * pi)) * 2) / 3 +
        ((150 * Math.sin((x / 12) * pi) + 300 * Math.sin((x / 30) * pi)) * 2) /
          3;
      const rad = (lat / 180) * pi,
        magic = 1 - ee * Math.sin(rad) * Math.sin(rad),
        sqrt = Math.sqrt(magic);
      dLat = (dLat * 180) / (((a * (1 - ee)) / (magic * sqrt)) * pi);
      dLon = (dLon * 180) / ((a / sqrt) * Math.cos(rad) * pi);
      return [lat - dLat, lon - dLon];
    }

export async function publicGet(path, params = {}) {
  const response = await axios.get('/api' + path, { params, timeout: 10000 })
  if (response.data.code !== 200) throw new Error('数据暂不可用')
  return response.data.data
}
export function usableImage(url) {
  return typeof url === 'string' && (/^https?:\/\//.test(url) || /^\/(?!\/)/.test(url)) ? url : ''
}
const names = {
  elephant: ['象鼻山'], lakes: ['两江四湖景区', '两江四湖'], river: ['漓江阳朔段', '漓江'],
  yulong: ['遇龙河景区', '遇龙河'], terrace: ['龙脊梯田'], noodles: ['正阳步行街'],
  west: ['阳朔西街'], station: ['桂林站'], reed: ['芦笛岩'], seven: ['七星公园'], moon: ['月亮山']
}
export async function loadTripPlaces() {
  const results = await Promise.allSettled([publicGet('/map/places'), publicGet('/scenic/list', {page: 1, size: 100})])
  const places = results[0].status === 'fulfilled' ? results[0].value : []
  const scenic = results[1].status === 'fulfilled' ? results[1].value.records || [] : []
  if (!places.length && !scenic.length) throw new Error('景点数据暂未连接')
  const result = {}
  Object.keys(names).forEach(id => {
    const aliases = names[id]
    const p = places.find(p => aliases.includes(p.name))
    const s = (p && p.category === 'scenic' ? scenic.find(s => Number(p.sourceId) === Number(s.id)) : null) || scenic.find(s => aliases.includes(s.name))
    if (!p && !s) return
    const source = p || s
    const lat = Number(source.latitude), lng = Number(source.longitude)
    const coordinates = source.latitude != null && source.longitude != null && Number.isFinite(lat) && Number.isFinite(lng) && Math.abs(lat) <= 90 && Math.abs(lng) <= 180 && (lat !== 0 || lng !== 0) ? gcjToWgs(lat, lng) : null
    result[id] = { name: source.name, coordinates, address: source.address || (s && s.address) || '', description: (s && s.description) || source.description || '', image: ({ elephant: '/img/xiangbi.jpg', yulong: '/img/yulong.jpg' })[id] || usableImage(source.cover) || usableImage(s && s.cover), scenicId: s ? s.id : (p.category === 'scenic' ? p.sourceId : null), openTime: s ? s.openTime : '', level: s ? s.level : '', price: s ? s.price : null }
  })
  return result
}
