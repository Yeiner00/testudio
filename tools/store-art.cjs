// Node.js + sharp. Render the same Android VectorDrawables used in the app.
const fs = require('node:fs')
const path = require('node:path')
const sharp = require('sharp')
const root = path.resolve(__dirname, '..')
const out = path.join(root, 'play-store')
fs.mkdirSync(out, {recursive:true})
function vector(name) {
  const xml = fs.readFileSync(path.join(root, 'app/src/main/res/drawable', name+'.xml'),'utf8')
  return [...xml.matchAll(/<path\s+([^>]+)\/>/g)].map(([,attrs])=>{
    const a = Object.fromEntries([...attrs.matchAll(/android:(\w+)="([^"]+)"/g)].map(([,k,v])=>[k,v]))
    const fill = a.fillColor === '#00000000' ? 'none' : a.fillColor
    const stroke = a.strokeColor ? ' stroke="'+a.strokeColor+'" stroke-width="'+a.strokeWidth+'" stroke-linecap="round" stroke-linejoin="round"' : ''
    return '<path d="'+a.pathData+'" fill="'+fill+'" fill-rule="'+(a.fillType === 'evenOdd' ? 'evenodd' : 'nonzero')+'"'+stroke+'/>'
  }).join('')
}
const mark = vector('testudio_book')
const word = vector('testudio_name')
const defs = '<defs><radialGradient id="light" cx=".48" cy=".47" r=".67"><stop stop-color="#10264b"/><stop offset="1" stop-color="#040811"/></radialGradient></defs>'
function render(name,w,h,body,alpha) {
  const svg = '<svg xmlns="http://www.w3.org/2000/svg" width="'+w+'" height="'+h+'">'+defs+'<rect width="100%" height="100%" fill="url(#light)"/>'+body+'</svg>'
  const png = sharp(Buffer.from(svg))
  return (alpha ? png.ensureAlpha() : png.removeAlpha()).png().toFile(path.join(out,name+'.png'))
}
const lines = Array.from({length:12},(_,i)=>{
  const y = 330 + i*12
  return '<path d="M-10 '+y+' Q 225 '+(y-4)+' 512 '+(y+200)+' Q 800 '+(y-4)+' 1034 '+y+'" stroke="#439aff" stroke-opacity="'+(0.09+i*0.011)+'" stroke-width="2" fill="none"/>'
}).join('')
Promise.all([
  render('icono-512',512,512,'<g transform="translate(70 95) scale(3.1)">'+mark+'</g>',true),
  render('banner-1024x500',1024,500,lines+'<g transform="translate(398 72) scale(1.9)">'+mark+'</g><g transform="translate(255 319) scale(.95)">'+word+'</g>',false)
]).catch(e=>{console.error(e); process.exitCode=1})
