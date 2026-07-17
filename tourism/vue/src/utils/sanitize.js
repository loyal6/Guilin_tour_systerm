export function sanitizeHtml(html) {
  const parser = new DOMParser()
  const documentNode = parser.parseFromString(html || '', 'text/html')
  documentNode.querySelectorAll('script,iframe,object,embed,style,link,meta').forEach(node => node.remove())
  documentNode.querySelectorAll('*').forEach(node => {
    Array.from(node.attributes).forEach(attribute => {
      const name = attribute.name.toLowerCase()
      const value = attribute.value.trim().toLowerCase()
      if (name.startsWith('on') || (['href', 'src', 'xlink:href'].includes(name) && value.startsWith('javascript:'))) {
        node.removeAttribute(attribute.name)
      }
    })
  })
  return documentNode.body.innerHTML
}
